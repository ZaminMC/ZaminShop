package net.zaminmc.zaminshop.util;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public final class HookReflection {
   private static final Map<String, Class<?>> CLASS_CACHE = new ConcurrentHashMap<String, Class<?>>();
   private static final Map<MethodKey, Method> METHOD_CACHE = new ConcurrentHashMap<MethodKey, Method>();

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
         return method.invoke(null, args);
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
         return method.invoke(target, args);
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

   static Method findMethod(Class<?> owner, String methodName, Class<?>[] parameterTypes) throws NoSuchMethodException {
      Class<?>[] requestedTypes = parameterTypes == null ? new Class[0] : parameterTypes;
      MethodKey key = new MethodKey(owner, methodName, requestedTypes);
      Method cached = METHOD_CACHE.get(key);
      if (cached != null) {
         return cached;
      }

      Method resolved;
      try {
         resolved = owner.getMethod(methodName, requestedTypes);
      } catch (NoSuchMethodException exception) {
         resolved = findCompatibleMethod(owner, methodName, requestedTypes);
      }
      METHOD_CACHE.put(key, resolved);
      return resolved;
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

   private static Class<?> loadClass(String className) throws ClassNotFoundException {
      Class<?> cached = CLASS_CACHE.get(className);
      if (cached != null) {
         return cached;
      }

      try {
         return cacheClass(className, Class.forName(className));
      } catch (ClassNotFoundException exception) {
         // Paper can isolate optional plugin classloaders even when the plugin is present.
         Plugin[] plugins;
         try {
            plugins = Bukkit.getPluginManager().getPlugins();
         } catch (RuntimeException | LinkageError unavailableBukkit) {
            throw exception;
         }

         for(Plugin plugin : plugins) {
            if (plugin == null || !plugin.isEnabled()) {
               continue;
            }
            try {
               return cacheClass(className, Class.forName(className, true, plugin.getClass().getClassLoader()));
            } catch (ClassNotFoundException | LinkageError ignored) {
            }
         }
         throw exception;
      }
   }

   private static Class<?> cacheClass(String className, Class<?> type) {
      CLASS_CACHE.put(className, type);
      return type;
   }

   private static final class MethodKey {
      private final Class<?> owner;
      private final String name;
      private final Class<?>[] parameterTypes;
      private final int hashCode;

      private MethodKey(Class<?> owner, String name, Class<?>[] parameterTypes) {
         this.owner = owner;
         this.name = name;
         this.parameterTypes = parameterTypes.clone();
         this.hashCode = 31 * (31 * owner.hashCode() + name.hashCode()) + Arrays.hashCode(this.parameterTypes);
      }

      @Override
      public boolean equals(Object other) {
         if (this == other) {
            return true;
         }
         if (!(other instanceof MethodKey)) {
            return false;
         }
         MethodKey key = (MethodKey)other;
         return this.owner.equals(key.owner)
               && this.name.equals(key.name)
               && Arrays.equals(this.parameterTypes, key.parameterTypes);
      }

      @Override
      public int hashCode() {
         return this.hashCode;
      }
   }
}
