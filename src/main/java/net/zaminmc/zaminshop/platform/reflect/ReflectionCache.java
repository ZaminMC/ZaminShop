package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.WeakHashMap;

/**
 * Lifecycle-aware cache for everything this subsystem resolves: typed accessors, structure
 * inspectors and class lookups. Resolution happens once per runtime member or class and is then
 * reused — never per player interaction.
 * <p>
 * The cache is deliberately split by class-loader ownership, which is the lesson of the static
 * {@code ConcurrentHashMap<Class<?>, Method>} in {@code HookReflection}: a static cache keyed by
 * foreign classes keeps their plugin class loader alive forever after a reload.
 * <ul>
 *   <li>Members of <b>trusted</b> classes — the plugin itself and every ancestor of its class
 *       loader, which includes the server — are cached in a strong segment. Their loaders live as
 *       long as the server, so strong references cannot leak anything.</li>
 *   <li>Members of <b>foreign</b> classes — above all optional provider plugins — are cached in a
 *       {@link WeakHashMap} segment keyed by the owning class loader. When a provider is disabled
 *       or reloaded and its loader becomes unreachable, the whole segment (every {@code Class},
 *       {@code Method} and accessor) becomes unreachable with it, even if nobody called
 *       {@link ScopedReflectionCache#close()}. Explicit invalidation
 *       ({@link #invalidateLoader(ClassLoader)}, {@link ScopedReflectionCache#close()}) remains
 *       available for prompt cleanup.</li>
 *   <li>Negative outcomes ({@code NOT_FOUND}, {@code ACCESS_DENIED}, {@code LINKAGE_FAILURE}) are
 *       cached as well, so repeated probes stay cheap; failed results carry diagnostics and names
 *       only, never {@link Class} references, so even a cached failure cannot pin a loader.</li>
 * </ul>
 * <p>
 * All operations are thread-safe ({@link ConcurrentHashMap} with {@code computeIfAbsent}
 * discipline). When two threads race with different {@link AccessorFactory} configurations, the
 * first result wins; accessors are behaviorally equivalent across factories, so this is safe.
 */
public final class ReflectionCache {
   private static final ReflectionCache SHARED = new ReflectionCache();

   private final ClassLoader trustedLoader;
   private final CacheSegment globalSegment = new CacheSegment();
   private final Object scopedLock = new Object();
   private final WeakHashMap<ClassLoader, CacheSegment> scopedSegments = new WeakHashMap<ClassLoader, CacheSegment>();

   /** Shared plugin-wide instance; use {@link #shared()} instead of creating another one. */
   private ReflectionCache() {
      this(ReflectionCache.class.getClassLoader());
   }

   /** Creates an isolated cache; the given loader and its ancestors are treated as trusted. */
   public ReflectionCache(ClassLoader trustedLoader) {
      this.trustedLoader = Objects.requireNonNull(trustedLoader, "trustedLoader");
   }

   /** The plugin-wide shared cache. */
   public static ReflectionCache shared() {
      return SHARED;
   }

   /**
    * Resolves and caches a field accessor for the field's declaring class.
    *
    * @param field   the field, never {@code null}
    * @param factory builder for the accessor when not cached yet
    * @return the cached resolution result
    */
   public ResolutionResult<FieldAccessor> fieldAccessor(Field field, AccessorFactory factory) {
      Objects.requireNonNull(field, "field");
      CacheSegment segment = this.segmentFor(field.getDeclaringClass());
      return segment.fieldAccessors.computeIfAbsent(field, key -> factory.fieldAccessor(key));
   }

   /**
    * Resolves and caches a method accessor for the method's declaring class.
    *
    * @param method  the method, never {@code null}
    * @param factory builder for the accessor when not cached yet
    * @return the cached resolution result
    */
   public ResolutionResult<MethodAccessor> methodAccessor(Method method, AccessorFactory factory) {
      Objects.requireNonNull(method, "method");
      CacheSegment segment = this.segmentFor(method.getDeclaringClass());
      return segment.methodAccessors.computeIfAbsent(method, key -> factory.methodAccessor(key));
   }

   /**
    * Resolves and caches a constructor accessor.
    *
    * @param constructor the constructor, never {@code null}
    * @param factory     builder for the accessor when not cached yet
    * @return the cached resolution result
    */
   public ResolutionResult<ConstructorAccessor> constructorAccessor(Constructor<?> constructor, AccessorFactory factory) {
      Objects.requireNonNull(constructor, "constructor");
      CacheSegment segment = this.segmentFor(constructor.getDeclaringClass());
      return segment.constructorAccessors.computeIfAbsent(constructor, key -> factory.constructorAccessor(key));
   }

   /**
    * Resolves and caches a structure inspector for the class, so field metadata and accessors are
    * built exactly once per runtime class.
    *
    * @param type    the structure class, never {@code null}
    * @param factory builder for the field accessors when not cached yet
    * @return the cached resolution result
    */
   public ResolutionResult<StructInspector> structInspector(Class<?> type, AccessorFactory factory) {
      Objects.requireNonNull(type, "type");
      CacheSegment segment = this.segmentFor(type);
      return segment.structInspectors.computeIfAbsent(type, key ->
            ResolutionResult.resolved(StructInspector.of(key, null, factory)));
   }

   /**
    * Resolves and caches a class lookup. Positive results for trusted classes are cached
    * strongly; positive results for foreign classes are routed into the weak segment of their
    * loader; negative results are cached globally (they carry no class references).
    *
    * @param binaryName the class binary name, never {@code null}
    * @param locator    lookup used when the name is not cached yet
    * @return the cached resolution result
    */
   public ResolutionResult<Class<?>> locateClass(String binaryName, ClassLocator locator) {
      Objects.requireNonNull(binaryName, "binaryName");
      Objects.requireNonNull(locator, "locator");
      ResolutionResult<Class<?>> global = this.globalSegment.classes.get(binaryName);
      if (global != null) {
         return global;
      }
      synchronized (this.scopedLock) {
         for (CacheSegment segment : this.scopedSegments.values()) {
            ResolutionResult<Class<?>> scoped = segment.classes.get(binaryName);
            if (scoped != null) {
               return scoped;
            }
         }
      }

      ResolutionResult<Class<?>> result;
      try {
         Class<?> located = locator.locate(binaryName);
         result = located == null ? ResolutionResult.<Class<?>>notFound("class " + binaryName + " not found")
               : ResolutionResult.<Class<?>>resolved(located);
      } catch (LinkageError broken) {
         result = ResolutionResult.<Class<?>>linkageFailure("class " + binaryName + " failed to load", broken);
      }

      if (result.isResolved() && !this.isTrusted(result.getValue())) {
         this.segmentForLoader(result.getValue().getClassLoader()).classes.putIfAbsent(binaryName, result);
      } else {
         // trusted positives and every negative outcome: names only, no foreign loader pinned
         this.globalSegment.classes.putIfAbsent(binaryName, result);
      }
      return result;
   }

   /**
    * Returns (or lazily creates) the weakly held cache segment of a foreign class loader.
    * The returned handle shares the segment; {@link ScopedReflectionCache#close()} drops it
    * eagerly, otherwise it disappears with the loader on garbage collection.
    *
    * @param ownerLoader loader owning the classes that will be cached, never {@code null}
    * @return a scoped cache handle
    */
   public ScopedReflectionCache scoped(ClassLoader ownerLoader) {
      Objects.requireNonNull(ownerLoader, "ownerLoader");
      synchronized (this.scopedLock) {
         CacheSegment segment = this.scopedSegments.get(ownerLoader);
         if (segment == null) {
            segment = new CacheSegment();
            this.scopedSegments.put(ownerLoader, segment);
         }
         return new ScopedReflectionCache(this, ownerLoader, segment);
      }
   }

   /** Drops the cache segment of the given loader and clears it from every weak segment. */
   public void invalidateLoader(ClassLoader loader) {
      Objects.requireNonNull(loader, "loader");
      synchronized (this.scopedLock) {
         CacheSegment segment = this.scopedSegments.remove(loader);
         if (segment != null) {
            segment.clear();
         }
      }
      if (loader == this.trustedLoader) {
         this.globalSegment.clear();
      }
   }

   /** Clears every cached entry, strong and weak. */
   public void invalidate() {
      this.globalSegment.clear();
      synchronized (this.scopedLock) {
         for (CacheSegment segment : this.scopedSegments.values()) {
            segment.clear();
         }
         this.scopedSegments.clear();
      }
   }

   /** Number of weakly held segments; diagnostic for tests and lifecycle monitoring. */
   int scopedCacheCount() {
      synchronized (this.scopedLock) {
         return this.scopedSegments.size();
      }
   }

   private CacheSegment segmentFor(Class<?> declaringClass) {
      if (this.isTrusted(declaringClass)) {
         return this.globalSegment;
      }
      return this.segmentForLoader(declaringClass.getClassLoader());
   }

   private CacheSegment segmentForLoader(ClassLoader loader) {
      synchronized (this.scopedLock) {
         CacheSegment segment = this.scopedSegments.get(loader);
         if (segment == null) {
            segment = new CacheSegment();
            this.scopedSegments.put(loader, segment);
         }
         return segment;
      }
   }

   private boolean isTrusted(Class<?> type) {
      ClassLoader loader = type.getClassLoader();
      if (loader == null || loader == this.trustedLoader) {
         return true;
      }
      for (ClassLoader parent = this.trustedLoader.getParent(); parent != null; parent = parent.getParent()) {
         if (parent == loader) {
            return true;
         }
      }
      return false;
   }

   /** The five cached namespaces of one ownership segment; shared with ScopedReflectionCache. */
   static final class CacheSegment {
      final ConcurrentHashMap<Field, ResolutionResult<FieldAccessor>> fieldAccessors = new ConcurrentHashMap<Field, ResolutionResult<FieldAccessor>>();
      final ConcurrentHashMap<Method, ResolutionResult<MethodAccessor>> methodAccessors = new ConcurrentHashMap<Method, ResolutionResult<MethodAccessor>>();
      final ConcurrentHashMap<Constructor<?>, ResolutionResult<ConstructorAccessor>> constructorAccessors = new ConcurrentHashMap<Constructor<?>, ResolutionResult<ConstructorAccessor>>();
      final ConcurrentHashMap<Class<?>, ResolutionResult<StructInspector>> structInspectors = new ConcurrentHashMap<Class<?>, ResolutionResult<StructInspector>>();
      final ConcurrentHashMap<String, ResolutionResult<Class<?>>> classes = new ConcurrentHashMap<String, ResolutionResult<Class<?>>>();

      void clear() {
         this.fieldAccessors.clear();
         this.methodAccessors.clear();
         this.constructorAccessors.clear();
         this.structInspectors.clear();
         this.classes.clear();
      }
   }
}
