package net.zaminmc.zaminshop.config.settings;

public final class LanguageSettings {
   private final String languageCode;

   public LanguageSettings(String languageCode) {
      this.languageCode = languageCode == null || languageCode.trim().isEmpty() ? "en_US" : languageCode.trim();
   }

   public String getLanguageCode() {
      return this.languageCode;
   }
}
