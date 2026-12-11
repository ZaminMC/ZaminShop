package net.zaminmc.zaminshop.util;

import java.util.Arrays;

public final class NumberUtils {
   private NumberUtils() {
   }

   public static boolean isPositiveDouble(String value) {
      Double parsedValue = parseDouble(value);
      return parsedValue != null && Double.isFinite(parsedValue) && parsedValue > 0.0D;
   }

   public static boolean isPositiveInteger(String value) {
      Integer parsedValue = parseInteger(value);
      return parsedValue != null && parsedValue > 0;
   }

   public static int[] toIntArray(String serializedArray) {
      String trimmed = serializedArray == null ? "" : serializedArray.trim();
      if (trimmed.length() < 2 || trimmed.charAt(0) != '[' || trimmed.charAt(trimmed.length() - 1) != ']') {
         throw new IllegalArgumentException("Expected serialized integer array in [1, 2, 3] format");
      }

      String contents = trimmed.substring(1, trimmed.length() - 1).trim();
      if (contents.isEmpty()) {
         return new int[0];
      }

      return Arrays.stream(contents.split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
   }

   private static Double parseDouble(String value) {
      if (value == null) {
         return null;
      }

      try {
         return Double.parseDouble(value.trim());
      } catch (NumberFormatException exception) {
         return null;
      }
   }

   private static Integer parseInteger(String value) {
      if (value == null) {
         return null;
      }

      try {
         return Integer.parseInt(value.trim());
      } catch (NumberFormatException exception) {
         return null;
      }
   }
}


