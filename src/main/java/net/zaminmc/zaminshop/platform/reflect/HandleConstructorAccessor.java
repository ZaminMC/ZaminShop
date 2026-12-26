package net.zaminmc.zaminshop.platform.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Constructor;

/**
 * MethodHandle-backed constructor accessor. The handle keeps its natural signature and arguments
 * are converted through {@link MethodHandle#invokeWithArguments}.
 */
final class HandleConstructorAccessor implements ConstructorAccessor {
   private final Constructor<?> constructor;
   private final MethodHandle handle;

   HandleConstructorAccessor(Constructor<?> constructor, MethodHandle handle) {
      this.constructor = constructor;
      this.handle = handle;
   }

   @Override
   public Object newInstance(Object... args) {
      Object[] arguments = args == null ? new Object[0] : args;
      try {
         return this.handle.invokeWithArguments(arguments);
      } catch (Throwable failure) {
         throw new ReflectionAccessException("constructor " + Describe.member(this.constructor) + " failed", failure);
      }
   }

   @Override
   public Constructor<?> getConstructor() {
      return this.constructor;
   }
}
