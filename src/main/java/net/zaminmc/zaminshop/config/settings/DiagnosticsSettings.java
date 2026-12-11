package net.zaminmc.zaminshop.config.settings;

public final class DiagnosticsSettings {
   private final int pasteTimeoutMs;
   private final int pasteMaxChars;
   private final String yamlErrorStyle;
   private final int yamlErrorContextLines;
   private final boolean yamlErrorShowFixedPreview;
   private final boolean yamlErrorShowVisibleSpaces;

   public DiagnosticsSettings(
      int pasteTimeoutMs,
      int pasteMaxChars,
      String yamlErrorStyle,
      int yamlErrorContextLines,
      boolean yamlErrorShowFixedPreview,
      boolean yamlErrorShowVisibleSpaces
   ) {
      this.pasteTimeoutMs = pasteTimeoutMs;
      this.pasteMaxChars = pasteMaxChars;
      this.yamlErrorStyle = yamlErrorStyle == null || yamlErrorStyle.trim().isEmpty() ? "detailed" : yamlErrorStyle;
      this.yamlErrorContextLines = yamlErrorContextLines;
      this.yamlErrorShowFixedPreview = yamlErrorShowFixedPreview;
      this.yamlErrorShowVisibleSpaces = yamlErrorShowVisibleSpaces;
   }

   public int getPasteTimeoutMs() {
      return this.pasteTimeoutMs;
   }

   public int getPasteMaxChars() {
      return this.pasteMaxChars;
   }

   public String getYamlErrorStyle() {
      return this.yamlErrorStyle;
   }

   public int getYamlErrorContextLines() {
      return this.yamlErrorContextLines;
   }

   public boolean isYamlErrorShowFixedPreview() {
      return this.yamlErrorShowFixedPreview;
   }

   public boolean isYamlErrorShowVisibleSpaces() {
      return this.yamlErrorShowVisibleSpaces;
   }
}
