package net.zaminmc.zaminshop.platform.reflect;

/**
 * A {@link StructInspector} bound to one concrete instance. Reads and writes address fields by
 * index (the enumeration order of the inspector, derived class first). Access failures surface as
 * {@link ReflectionAccessException}; wrong indices as {@link IndexOutOfBoundsException}.
 */
public final class StructInstance {
   private final StructInspector inspector;
   private final Object target;

   private StructInstance(StructInspector inspector, Object target) {
      this.inspector = inspector;
      this.target = target;
   }

   static StructInstance bind(StructInspector inspector, Object target) {
      if (target == null) {
         throw new IllegalArgumentException("target must not be null");
      }
      if (!inspector.getTargetType().isInstance(target)) {
         throw new IllegalArgumentException("target of type " + target.getClass().getName()
               + " is not an instance of " + inspector.getTargetType().getName());
      }
      return new StructInstance(inspector, target);
   }

   public StructInspector getInspector() {
      return this.inspector;
   }

   public Object getTarget() {
      return this.target;
   }

   /**
    * Reads the field at the given index.
    *
    * @param index field position in the inspector's enumeration order
    * @return the field value, boxed for primitives
    * @throws IndexOutOfBoundsException      when the index is out of range
    * @throws ReflectionAccessException      when the JVM refuses access
    */
   public Object read(int index) {
      return this.inspector.fieldAt(index).read(this.target);
   }

   /**
    * Reads the field at the given index and casts it.
    *
    * @param index    field position in the inspector's enumeration order
    * @param expected expected value type
    * @return the field value
    * @throws IndexOutOfBoundsException      when the index is out of range
    * @throws ReflectionAccessException      when the JVM refuses access
    * @throws ClassCastException             when the value is not of the expected type
    */
   public <T> T readAs(int index, Class<T> expected) {
      return expected.cast(this.read(index));
   }

   /**
    * Writes the field at the given index.
    *
    * @param index field position in the inspector's enumeration order
    * @param value the new value
    * @throws IndexOutOfBoundsException      when the index is out of range
    * @throws ReflectionAccessException      when the field is unwritable or access is refused
    */
   public void write(int index, Object value) {
      this.inspector.fieldAt(index).write(this.target, value);
   }
}
