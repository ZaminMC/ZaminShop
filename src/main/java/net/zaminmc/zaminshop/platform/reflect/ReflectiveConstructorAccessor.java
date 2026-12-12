package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Constructor;

/**
 * Plain reflective constructor accessor used when MethodHandles are unavailable or refused for the
 * member (see {@link AccessorFactory}). The {@link InvocationTargetException} wrapper is unwrapped
 * so callers observe the exception the constructor actually threw.
 */
final class ReflectiveConstructorAccessor implements ConstructorAccessor {
   private final Constructor<?> constructor;

   ReflectiveConstructorAccessor(Constructor<?> constructor) {
      this.constructor = constructor;
   }

   @Override
   public Object newInstance(Object... args) {
      Object[] arguments = args == null ? new Object[0] : args;
      try {
         return this.constructor.newInstance(arguments);
      } catch (InvocationTargetException failure) {
         throw new ReflectionAccessException("constructor " + Describe.member(this.constructor) + " threw", failure.getCause());
      } catch (IllegalAccessException failure) {
         throw ReflectionAccessException.accessDenied("cannot use constructor " + Describe.member(this.constructor), failure);
      } catch (IllegalArgumentException failure) {
         throw new ReflectionAccessException("invalid arguments for constructor " + Describe.member(this.constructor), failure);
      } catch (InstantiationException failure) {
         throw new ReflectionAccessException("cannot instantiate abstract class of constructor " + Describe.member(this.constructor), failure);
      }
   }

   @Override
   public Constructor<?> getConstructor() {
      return this.constructor;
   }
}
