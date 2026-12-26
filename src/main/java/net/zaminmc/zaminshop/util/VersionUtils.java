package net.zaminmc.zaminshop.util;

public final class VersionUtils {
   private VersionUtils() {
   }

   public static int getMajorJavaVersion() {
      String javaVersion = System.getProperty("java.version", "");
      if (javaVersion.startsWith("1.")) {
         return parseLeadingNumber(javaVersion.substring(2));
      }

      return parseLeadingNumber(javaVersion);
   }

   private static int parseLeadingNumber(String value) {
      int separator = value.indexOf('.');
      String majorPart = separator >= 0 ? value.substring(0, separator) : value;
      return Integer.parseInt(majorPart);
   }
}


