package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Handle to the cache segment of one class loader, usually that of an optional provider plugin.
 * Entries go into the segment regardless of the member's declaring class, which keeps caching
 * possible for classes that would never be routed there by {@link ReflectionCache}. The segment
 * itself is held weakly by the owning {@link ReflectionCache}: when the provider is disabled or
 * reloaded and its loader becomes unreachable, the whole segment vanishes even without an
 * explicit close. Call {@link #close()} (or {@link #invalidate()}) on plugin disable for prompt
 * cleanup.
 */
public final class ScopedReflectionCache implements AutoCloseable {
   private final ReflectionCache owner;
   private final ClassLoader ownerLoader;
   private final ReflectionCache.CacheSegment segment;

   ScopedReflectionCache(ReflectionCache owner, ClassLoader ownerLoader, ReflectionCache.CacheSegment segment) {
      this.owner = owner;
      this.ownerLoader = ownerLoader;
      this.segment = segment;
   }

   /** The loader this scoped cache belongs to. */
   public ClassLoader getOwnerLoader() {
      return this.ownerLoader;
   }

   /** Resolves and caches a field accessor in this segment. */
   public ResolutionResult<FieldAccessor> fieldAccessor(Field field, AccessorFactory factory) {
      Objects.requireNonNull(field, "field");
      return this.segment.fieldAccessors.computeIfAbsent(field, key -> factory.fieldAccessor(key));
   }

   /** Resolves and caches a method accessor in this segment. */
   public ResolutionResult<MethodAccessor> methodAccessor(Method method, AccessorFactory factory) {
      Objects.requireNonNull(method, "method");
      return this.segment.methodAccessors.computeIfAbsent(method, key -> factory.methodAccessor(key));
   }

   /** Resolves and caches a constructor accessor in this segment. */
   public ResolutionResult<ConstructorAccessor> constructorAccessor(Constructor<?> constructor, AccessorFactory factory) {
      Objects.requireNonNull(constructor, "constructor");
      return this.segment.constructorAccessors.computeIfAbsent(constructor, key -> factory.constructorAccessor(key));
   }

   /** Resolves and caches a structure inspector in this segment. */
   public ResolutionResult<StructInspector> structInspector(Class<?> type, AccessorFactory factory) {
      Objects.requireNonNull(type, "type");
      return this.segment.structInspectors.computeIfAbsent(type, key ->
            ResolutionResult.resolved(StructInspector.of(key, null, factory)));
   }

   /** Resolves and caches a class lookup in this segment. */
   public ResolutionResult<Class<?>> locateClass(String binaryName, ClassLocator locator) {
      Objects.requireNonNull(binaryName, "binaryName");
      Objects.requireNonNull(locator, "locator");
      return this.segment.classes.computeIfAbsent(binaryName, key -> {
         try {
            Class<?> located = locator.locate(key);
            return located == null ? ResolutionResult.<Class<?>>notFound("class " + key + " not found")
                  : ResolutionResult.<Class<?>>resolved(located);
         } catch (LinkageError broken) {
            return ResolutionResult.<Class<?>>linkageFailure("class " + key + " failed to load", broken);
         }
      });
   }

   /** Clears this segment; the weak entry stays until the loader is collected. */
   public void invalidate() {
      this.segment.clear();
   }

   /** Drops this segment from the owning {@link ReflectionCache} entirely. */
   @Override
   public void close() {
      this.owner.invalidateLoader(this.ownerLoader);
   }
}
