package net.zaminmc.zaminshop.platform.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;

/**
 * MethodHandle-backed method accessor. The handle keeps its natural signature and arguments are
 * converted through {@link MethodHandle#invokeWithArguments}; this avoids polymorphic signature
 * call sites and gives consistent boxing behavior for primitive parameters.
 */
final class HandleMethodAccessor implements MethodAccessor {
   private final Method method;
   private final MethodHandle handle;
   private final boolean staticMethod;

   HandleMethodAccessor(Method method, MethodHandle handle, boolean staticMethod) {
      this.method = method;
      this.handle = handle;
      this.staticMethod = staticMethod;
   }

   @Override
   public Object invoke(Object target, Object... args) {
      Object[] arguments = this.prepareArguments(target, args);
      try {
         return this.handle.invokeWithArguments(arguments);
      } catch (Throwable failure) {
         throw new ReflectionAccessException("invocation of " + Describe.member(this.method) + " failed", failure);
      }
   }

   private Object[] prepareArguments(Object target, Object[] args) {
      int argumentCount = args == null ? 0 : args.length;
      if (this.staticMethod) {
         return args == null ? new Object[0] : args;
      }
      Object[] arguments = new Object[argumentCount + 1];
      arguments[0] = target;
      if (argumentCount > 0) {
         System.arraycopy(args, 0, arguments, 1, argumentCount);
      }
      return arguments;
   }

   @Override
   public Method getMethod() {
      return this.method;
   }
}
