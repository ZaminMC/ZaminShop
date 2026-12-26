package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;
import java.util.Objects;

/**
 * Immutable metadata for one field of a structure, carrying its resolved accessor. Metadata is
 * created once per field by a {@link StructInspector} and is safely reusable across every bound
 * instance of that structure; accessors are immutable and thread-safe.
 * <p>
 * A field whose accessor could not be created is still represented (so callers can enumerate the
 * structure honestly); reads and writes on it throw {@link ReflectionAccessException} with
 * {@link ResolutionStatus#ACCESS_DENIED}.
 */
public final class StructField {
   private final Field field;
   private final boolean staticField;
   private final ResolutionResult<FieldAccessor> accessor;

   StructField(Field field, ResolutionResult<FieldAccessor> accessor) {
      this.field = Objects.requireNonNull(field, "field");
      this.staticField = java.lang.reflect.Modifier.isStatic(field.getModifiers());
      this.accessor = Objects.requireNonNull(accessor, "accessor");
   }

   public String getName() {
      return this.field.getName();
   }

   public Class<?> getType() {
      return this.field.getType();
   }

   public Class<?> getDeclaringClass() {
      return this.field.getDeclaringClass();
   }

   public boolean isStatic() {
      return this.staticField;
   }

   /** The reflected field behind this metadata. */
   public Field getField() {
      return this.field;
   }

   /** {@code true} when reads are permitted by the JVM. */
   public boolean isReadable() {
      return this.accessor.isResolved();
   }

   /** {@code false} when the field is known to be unwritable (for example {@code static final}). */
   public boolean isWritable() {
      return this.accessor.isResolved() && this.accessor.getValue().isWritable();
   }

   /**
    * Reads the field from the given instance.
    *
    * @param target the owning instance, or {@code null} for a static field
    * @return the field value
    * @throws ReflectionAccessException when access is refused
    */
   public Object read(Object target) {
      return this.requireAccessor("read").get(target);
   }

   /**
    * Writes the field on the given instance.
    *
    * @param target the owning instance, or {@code null} for a static field
    * @param value  the new value
    * @throws ReflectionAccessException when the field is unwritable or access is refused
    */
   public void write(Object target, Object value) {
      this.requireAccessor("write").set(target, value);
   }

   private FieldAccessor requireAccessor(String operation) {
      if (!this.accessor.isResolved()) {
         throw ReflectionAccessException.accessDenied(
               "cannot " + operation + " field " + this.field.getName() + " of " + this.field.getDeclaringClass().getName()
                     + ": " + this.accessor.getDiagnostic(), null);
      }
      return this.accessor.getValue();
   }

   /** Diagnostic name of the field: type + declaring class + name. */
   public String describe() {
      return this.field.getType().getName() + " " + this.field.getDeclaringClass().getName() + "#" + this.field.getName();
   }

   @Override
   public String toString() {
      return "StructField[" + this.describe() + "]";
   }
}
