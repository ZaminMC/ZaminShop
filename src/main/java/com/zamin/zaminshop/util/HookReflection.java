package com.zamin.zaminshop.util;

import java.lang.reflect.Method;
import java.util.Optional;

public final class HookReflection {
   private HookReflection() {
   }

   public static boolean isClassAvailable(String className) {
      try {
         Class.forName(className);
         return true;
      } catch (ClassNotFoundException | LinkageError exception) {
         return false;
      }
   }

   public static Object invokeStatic(String className, String methodName, Class<?>[] parameterTypes, Object... args) {
      try {
         Method method = Class.forName(className).getMethod(methodName, parameterTypes);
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
         Method method = target.getClass().getMethod(methodName, parameterTypes);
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
}
