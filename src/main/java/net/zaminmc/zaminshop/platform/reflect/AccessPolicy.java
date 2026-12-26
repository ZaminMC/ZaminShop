package net.zaminmc.zaminshop.platform.reflect;

/**
 * Which members a search may consider, independent of the structural contract itself.
 * {@code PUBLIC_ONLY} restricts the search to public members and never needs special access
 * rights. {@code FORCE_ACCESS} also considers private, protected and package-private members;
 * whether they can actually be read or invoked is decided later by the {@link AccessorFactory}
 * and reported as {@link ResolutionStatus#ACCESS_DENIED} when the JVM refuses.
 */
public enum AccessPolicy {
   PUBLIC_ONLY,
   FORCE_ACCESS;

   /** {@code true} when a member with the given modifiers may be considered under this policy. */
   public boolean accepts(int modifiers) {
      return this == FORCE_ACCESS || java.lang.reflect.Modifier.isPublic(modifiers);
   }
}
