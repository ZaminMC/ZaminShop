package net.zaminmc.zaminshop.platform.reflect;

/** Formats a member for diagnostics and exception messages. */
final class Describe {
   private Describe() {
   }

   static String member(java.lang.reflect.Member member) {
      return member.getDeclaringClass().getName() + "#" + member.getName();
   }
}
