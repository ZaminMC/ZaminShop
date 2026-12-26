package net.zaminmc.zaminshop.platform.reflect;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;

/**
 * MethodHandle-backed field accessor. The getter and setter handles keep their natural types;
 * arguments are converted through {@link MethodHandle#invokeWithArguments}, which performs the
 * boxing and reference conversions for us and keeps this class free of polymorphic signature
 * calls. Static fields are invoked without a receiver; when no setter handle could be built (for
 * example for a {@code static final} constant) the accessor stays read-only and {@link #set}
 * reports an explicit access denial.
 */
final class HandleFieldAccessor implements FieldAccessor {
   private final Field field;
   private final boolean staticField;
   private final MethodHandle getter;
   private final MethodHandle setter;

   HandleFieldAccessor(Field field, boolean staticField, MethodHandle getter, MethodHandle setter) {
      this.field = field;
      this.staticField = staticField;
      this.getter = getter;
      this.setter = setter;
   }

   @Override
   public Object get(Object target) {
      try {
         return this.staticField ? this.getter.invokeWithArguments() : this.getter.invokeWithArguments(target);
      } catch (Throwable failure) {
         throw ReflectionAccessException.accessDenied("cannot read field " + Describe.member(field), failure);
      }
   }

   @Override
   public void set(Object target, Object value) {
      if (this.setter == null) {
         throw ReflectionAccessException.accessDenied("field " + Describe.member(field) + " has no write access (final or JVM-refused)", null);
      }
      try {
         if (this.staticField) {
            this.setter.invokeWithArguments(value);
         } else {
            this.setter.invokeWithArguments(target, value);
         }
      } catch (Throwable failure) {
         throw ReflectionAccessException.accessDenied("cannot write field " + Describe.member(field), failure);
      }
   }

   @Override
   public boolean isWritable() {
      return this.setter != null;
   }

   @Override
   public Field getField() {
      return this.field;
   }
}
