package net.zaminmc.zaminshop.service.input;

enum BedrockInputPolicy {
   FALLBACK,
   ALLOW,
   CHAT;

   static BedrockInputPolicy fromConfig(String value, BedrockInputPolicy fallback) {
      if (value == null || value.trim().isEmpty()) {
         return fallback;
      }

      try {
         return BedrockInputPolicy.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
      } catch (IllegalArgumentException ignored) {
         return fallback;
      }
   }
}
