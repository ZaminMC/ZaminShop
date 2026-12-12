package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Plain reflective method accessor used when MethodHandles are unavailable or refused for the
 * member (see {@link AccessorFactory}). The {@link InvocationTargetException} wrapper is unwrapped
 * so callers observe the exception the method actually threw.
 */
final class ReflectiveMethodAccessor implements MethodAccessor {
   private final Method method;

   ReflectiveMethodAccessor(Method method) {
      this.method = method;
   }

   @Override
   public Object invoke(Object target, Object... args) {
      Object[] arguments = args == null ? new Object[0] : args;
      try {
         return this.method.invoke(target, arguments);
      } catch (InvocationTargetException failure) {
         throw new ReflectionAccessException("invocation of " + Describe.member(this.method) + " threw", failure.getCause());
      } catch (IllegalAccessException failure) {
         throw ReflectionAccessException.accessDenied("cannot invoke " + Describe.member(this.method), failure);
      } catch (IllegalArgumentException failure) {
         throw new ReflectionAccessException("invalid arguments for " + Describe.member(this.method), failure);
      } catch (NullPointerException failure) {
         throw new ReflectionAccessException("null target for instance method " + Describe.member(this.method), failure);
      }
   }

   @Override
   public Method getMethod() {
      return this.method;
   }
}
