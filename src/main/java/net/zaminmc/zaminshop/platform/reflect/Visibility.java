package net.zaminmc.zaminshop.platform.reflect;

import java.lang.reflect.Modifier;

/**
 * Declared visibility levels ordered from most restrictive to most permissive. Contracts use
 * {@code requireVisibilityAtLeast} so a {@code PROTECTED} requirement accepts protected and
 * public members but rejects package-private and private ones.
 */
public enum Visibility {
   PRIVATE,
   PACKAGE_PRIVATE,
   PROTECTED,
   PUBLIC;

   /** Visibility of a member with the given modifier bit field. */
   public static Visibility of(int modifiers) {
      if (Modifier.isPublic(modifiers)) {
         return PUBLIC;
      }
      if (Modifier.isProtected(modifiers)) {
         return PROTECTED;
      }
      if (Modifier.isPrivate(modifiers)) {
         return PRIVATE;
      }
      return PACKAGE_PRIVATE;
   }

   /** {@code true} when a member with the given modifiers is at least this visible. */
   public boolean satisfiedBy(int modifiers) {
      return of(modifiers).ordinal() >= this.ordinal();
   }
}
