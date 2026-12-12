package net.zaminmc.zaminshop.util;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;
import net.zaminmc.zaminshop.platform.reflect.AccessorFactory;
import net.zaminmc.zaminshop.platform.reflect.ClassLocator;
import net.zaminmc.zaminshop.platform.reflect.MethodAccessor;
import net.zaminmc.zaminshop.platform.reflect.ReflectionCache;
import net.zaminmc.zaminshop.platform.reflect.ResolutionResult;
import net.zaminmc.zaminshop.platform.reflect.ResolutionStatus;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Reflection facade for optional provider plugins (economy, items, language), backed by the
 * ownership-split {@link ReflectionCache} of the {@code platform.reflect} subsystem.
 * <p>
 * Class-loader hygiene: every resolution is cached inside the <b>scoped cache segment of the
 * class loader that owns the class</b> — the plugin's own loader for shaded/server classes,
 * the provider's loader for third-party API classes. The earlier static
 * {@code CLASS_CACHE}/{@code METHOD_CACHE} maps keyed by foreign classes kept a disabled or
 * reloaded provider's class loader alive forever; scoped segments die with the loader (weakly
 * held) and can be dropped promptly via {@link #invalidateLoader(ClassLoader)},
 * {@link #invalidateProviders()} or {@link ScopedReflectionCache#close()}.
 * <p>
 * Lifecycle: the plugin invalidates provider caches when a hooked provider enables late or is
 * reloaded (see {@code ZaminShopPlugin#refreshHooksForLatePlugin}), on every ZaminShop reload
 * ({@code beginLifecycleReload}) and on shutdown ({@code onDisable}).
 * <p>
 * Behavior contract (unchanged for callers): every method returns {@code null}/{@code false}
 * on any expected failure (missing class or method, invocation failure, access refusal,
 * linkage error) and never throws; {@link #unwrapOptional(Object)} flattens provider APIs
 * that return {@code Optional}.
 */
public final class HookReflection {
   private static final ReflectionCache CACHE = ReflectionCache.shared();

   private HookReflection() {
   }

   public static boolean isClassAvailable(String className) {
      try {
         loadClass(className);
         return true;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return false;
      }
   }

   public static Object invokeStatic(String className, String methodName, Class<?>[] parameterTypes, Object... args) {
      try {
         Method method = findMethod(loadClass(className), methodName, parameterTypes);
         return accessorFor(method).invoke(null, args);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   public static Object invoke(Object target, String methodName, Class<?>[] parameterTypes, Object... args) {
      if (target == null) {
         return null;
      }

      try {
         Method method = findMethod(target.getClass(), methodName, parameterTypes);
         return accessorFor(method).invoke(target, args);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   public static Object invoke(Object target, String methodName) {
      return invoke(target, methodName, new Class[0]);
   }

   public static Object unwrapOptional(Object value) {
      return value instanceof Optional ? ((Optional<?>)value).orElse(null) : value;
   }

   /**
    * Drops every cached class/method resolution owned by the given class loader. Call this when
    * a provider plugin is re-enabled or reloaded so stale segments cannot shadow the fresh ones.
    */
   public static void invalidateLoader(ClassLoader loader) {
      CACHE.invalidateLoader(loader);
   }

   /**
    * Drops the cache segment of the named plugin's class loader (convenience for lifecycle
    * wiring). No-op when the plugin is absent.
    */
   public static void invalidatePlugin(String pluginName) {
      if (pluginName == null || pluginName.isEmpty()) {
         return;
      }
      try {
         Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
         if (plugin != null) {
            CACHE.invalidateLoader(plugin.getClass().getClassLoader());
         }
      } catch (RuntimeException | LinkageError unavailableBukkit) {
         // no plugin manager: nothing to invalidate
      }
   }

   /**
    * Clears every cached resolution (provider segments and trusted entries). Called on ZaminShop
    * reload and shutdown; everything re-resolves lazily on the next use.
    */
   public static void invalidateProviders() {
      CACHE.invalidate();
   }

   /**
    * Resolves a method by exact public lookup with an assignable-parameters fallback. The
    * resolution itself stays uncached (a JVM-level {@code getMethod} lookup plus a bounded
    * scan); the expensive artifact — the typed accessor with its {@code MethodHandle} and
    * access widening — is cached per {@link Method} in the owner loader's scoped segment.
    */
   static Method findMethod(Class<?> owner, String methodName, Class<?>[] parameterTypes) throws NoSuchMethodException {
      Class<?>[] requestedTypes = parameterTypes == null ? new Class[0] : parameterTypes;
      try {
         return owner.getMethod(methodName, requestedTypes);
      } catch (NoSuchMethodException exception) {
         return findCompatibleMethod(owner, methodName, requestedTypes);
      }
   }

   private static MethodAccessor accessorFor(Method method) {
      ResolutionResult<MethodAccessor> accessor = CACHE.methodAccessor(method, AccessorFactory.defaultFactory());
      if (!accessor.isResolved()) {
         // access was refused by the JVM; surface as the same null-on-failure contract
         throw new IllegalStateException(accessor.getDiagnostic());
      }
      return accessor.getValue();
   }

   private static Method findCompatibleMethod(Class<?> owner, String methodName, Class<?>[] requestedTypes) throws NoSuchMethodException {
      for(Method method : owner.getMethods()) {
         if (!method.getName().equals(methodName)) {
            continue;
         }

         Class<?>[] declaredTypes = method.getParameterTypes();
         if (declaredTypes.length != requestedTypes.length) {
            continue;
         }

         boolean compatible = true;
         for(int index = 0; index < declaredTypes.length; index++) {
            if (!isCompatible(declaredTypes[index], requestedTypes[index])) {
               compatible = false;
               break;
            }
         }
         if (compatible) {
            return method;
         }
      }
      throw new NoSuchMethodException(owner.getName() + "#" + methodName + Arrays.toString(requestedTypes));
   }

   private static boolean isCompatible(Class<?> declaredType, Class<?> requestedType) {
      if (requestedType == null) {
         return !declaredType.isPrimitive();
      }
      Class<?> boxedDeclared = box(declaredType);
      Class<?> boxedRequested = box(requestedType);
      return boxedDeclared.isAssignableFrom(boxedRequested);
   }

   private static Class<?> box(Class<?> type) {
      if (!type.isPrimitive()) {
         return type;
      }
      if (type == Boolean.TYPE) {
         return Boolean.class;
      }
      if (type == Byte.TYPE) {
         return Byte.class;
      }
      if (type == Character.TYPE) {
         return Character.class;
      }
      if (type == Short.TYPE) {
         return Short.class;
      }
      if (type == Integer.TYPE) {
         return Integer.class;
      }
      if (type == Long.TYPE) {
         return Long.class;
      }
      if (type == Float.TYPE) {
         return Float.class;
      }
      if (type == Double.TYPE) {
         return Double.class;
      }
      return type;
   }

   /**
    * Loads a class through the scoped cache: first the plugin's own loader (shaded classes and
    * everything reachable from its parent chain, which includes the server), then the loaders of
    * every enabled provider plugin (Paper can isolate optional plugin classloaders even when the
    * plugin is present). A class found under a provider's loader is cached in that loader's weak
    * segment; the plugin-own loader's segment dies only with ZaminShop itself, which is fine
    * because those classes live as long as the plugin.
    *
    * @throws ClassNotFoundException when neither the plugin nor any enabled provider exposes the
    *                                class (this outcome is deliberately never cached, so a
    *                                provider enabling later is still discovered)
    * @throws LinkageError           when the class exists but fails to load (matching the old
    *                                behavior for the plugin-own loader; provider-loader linkage
    *                                failures are skipped during the scan)
    */
   private static Class<?> loadClass(String className) throws ClassNotFoundException {
      ClassLoader ownLoader = HookReflection.class.getClassLoader();
      ResolutionResult<Class<?>> ownResult = resolveIn(ownLoader, className);
      if (ownResult.isResolved()) {
         return ownResult.getValue();
      }
      if (ownResult.getStatus() == ResolutionStatus.LINKAGE_FAILURE) {
         // the plugin-own loader found the class but it is broken; propagating matches the
         // previous Class.forName behavior (no provider scan on broken own-loader classes)
         throw new LinkageError(ownResult.getDiagnostic());
      }

      Plugin[] plugins;
      try {
         plugins = Bukkit.getPluginManager().getPlugins();
      } catch (RuntimeException | LinkageError unavailableBukkit) {
         throw new ClassNotFoundException(className);
      }

      for(Plugin plugin : plugins) {
         if (plugin == null || !plugin.isEnabled()) {
            continue;
         }
         ClassLoader providerLoader = plugin.getClass().getClassLoader();
         if (providerLoader == ownLoader) {
            continue;
         }
         ResolutionResult<Class<?>> providerResult = resolveIn(providerLoader, className);
         if (providerResult.isResolved()) {
            return providerResult.getValue();
         }
         // NOT_FOUND and LINKAGE_FAILURE of a provider loader: keep scanning, like before
      }
      throw new ClassNotFoundException(className);
   }

   private static ResolutionResult<Class<?>> resolveIn(ClassLoader loader, String className) {
      if (loader == null || className == null) {
         return ResolutionResult.notFound("no loader or no name for " + className);
      }
      // initialize=true keeps the previous Class.forName side effects (static initializers run
      // on first availability, exactly like the old cache-miss path)
      return CACHE.scoped(loader).locateClass(className, binaryName -> {
         try {
            return Class.forName(binaryName, true, loader);
         } catch (ClassNotFoundException absent) {
            return null;
         }
      });
   }
}
