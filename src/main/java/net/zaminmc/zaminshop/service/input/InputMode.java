package net.zaminmc.zaminshop.service.input;

import java.util.Locale;

public enum InputMode {
   CHAT,
   SIGN;

   public static InputMode fromConfig(String value, InputMode fallback) {
      if (value == null || value.trim().isEmpty()) {
         return fallback;
      }

      try {
         return valueOf(value.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ignored) {
         return fallback;
      }
   }
}
