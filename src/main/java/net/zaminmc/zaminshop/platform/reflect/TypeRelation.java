package net.zaminmc.zaminshop.platform.reflect;

import java.util.Objects;

/**
 * How a structural contract compares an expected type against the type a member actually
 * declares. All comparisons are boxing-aware: {@code int} and {@code Integer} are treated as the
 * same type, because reflected signatures mix both freely. Numeric widening (for example
 * {@code int} against a {@code long} parameter) is deliberately never applied; a contract must
 * match the declared signature, not whatever the JVM would implicitly convert.
 */
public enum TypeRelation {
   /** The declared type must be identical to the expected type (boxed primitives normalized). */
   EXACT,
   /** The declared type must be the expected type or a subtype of it. */
   SUBTYPE_OF,
   /** The declared type must be the expected type or a supertype of it. */
   SUPERTYPE_OF,
   /** Any declared type is accepted. */
   ANY;

   /**
    * Tests whether {@code declared} satisfies this relation against {@code expected}.
    *
    * @param expected the type demanded by a contract
    * @param declared the type found on the member
    * @return {@code true} when the relation holds
    */
   public boolean satisfiedBy(Class<?> expected, Class<?> declared) {
      Objects.requireNonNull(expected, "expected");
      Objects.requireNonNull(declared, "declared");
      switch (this) {
         case ANY:
            return true;
         case EXACT:
            return box(expected) == box(declared);
         case SUBTYPE_OF:
            return box(expected).isAssignableFrom(box(declared));
         case SUPERTYPE_OF:
            return box(declared).isAssignableFrom(box(expected));
         default:
            return false;
      }
   }

   /** Boxed form of a type; primitives map to their wrapper, {@code void} maps to {@code Void}. */
   static Class<?> box(Class<?> type) {
      if (!type.isPrimitive()) {
         return type;
      }
      if (type == Integer.TYPE) {
         return Integer.class;
      }
      if (type == Long.TYPE) {
         return Long.class;
      }
      if (type == Boolean.TYPE) {
         return Boolean.class;
      }
      if (type == Byte.TYPE) {
         return Byte.class;
      }
      if (type == Character.TYPE) {
         return Character.class;
      }
      if (type == Short.TYPE) {
         return Short.class;
      }
      if (type == Float.TYPE) {
         return Float.class;
      }
      if (type == Double.TYPE) {
         return Double.class;
      }
      return Void.class;
   }
}
