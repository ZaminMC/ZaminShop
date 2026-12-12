package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Field;

/**
 * Typed, invocation-safe view over one field. Implementations are immutable and thread-safe, so a
 * resolved accessor is created once per member (typically via {@link AccessorFactory} or
 * {@link ReflectionCache}) and reused for every operation; never per player interaction.
 * <p>
 * Read and write failures after successful resolution surface as
 * {@link ReflectionAccessException}; write attempts on a non-writable field (for example a
 * {@code static final} constant) surface as {@link ReflectionAccessException#accessDenied}.
 */
public interface FieldAccessor {
   /**
    * Reads the field value.
    *
    * @param target the owning instance, or {@code null} for a static field
    * @return the field value, boxed for primitive fields
    * @throws ReflectionAccessException when the JVM refuses access or the target is invalid
    */
   Object get(Object target);

   /**
    * Writes the field value.
    *
    * @param target the owning instance, or {@code null} for a static field
    * @param value  the new value, unboxed as required by the field type
    * @throws ReflectionAccessException when the field is not writable or access is refused
    */
   void set(Object target, Object value);

   /** {@code false} when the underlying field cannot be written (for example {@code static final}). */
   boolean isWritable();

   /** The reflected field this accessor was built from. */
   Field getField();
}
