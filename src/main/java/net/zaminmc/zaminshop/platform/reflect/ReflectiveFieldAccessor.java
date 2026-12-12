package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;

/**
 * Plain reflective field accessor used when MethodHandles are unavailable or refused for the
 * member (see {@link AccessorFactory}). Writability follows JVM rules: {@code static final}
 * fields are never writable, instance final fields are reported writable and the write attempt
 * reports {@link ResolutionStatus#ACCESS_DENIED} when the running JVM forbids it.
 */
final class ReflectiveFieldAccessor implements FieldAccessor {
   private final Field field;
   private final boolean writable;

   ReflectiveFieldAccessor(Field field, boolean writable) {
      this.field = field;
      this.writable = writable;
   }

   @Override
   public Object get(Object target) {
      try {
         return this.field.get(target);
      } catch (IllegalAccessException failure) {
         throw ReflectionAccessException.accessDenied("cannot read field " + Describe.member(this.field), failure);
      } catch (IllegalArgumentException failure) {
         throw new ReflectionAccessException("invalid target for field " + Describe.member(this.field), failure);
      } catch (NullPointerException failure) {
         throw new ReflectionAccessException("null target for instance field " + Describe.member(this.field), failure);
      }
   }

   @Override
   public void set(Object target, Object value) {
      try {
         this.field.set(target, value);
      } catch (IllegalAccessException failure) {
         throw ReflectionAccessException.accessDenied("cannot write field " + Describe.member(this.field), failure);
      } catch (IllegalArgumentException failure) {
         throw new ReflectionAccessException("invalid value or target for field " + Describe.member(this.field), failure);
      } catch (NullPointerException failure) {
         throw new ReflectionAccessException("null target for instance field " + Describe.member(this.field), failure);
      }
   }

   @Override
   public boolean isWritable() {
      return this.writable;
   }

   @Override
   public Field getField() {
      return this.field;
   }
}
