package net.zaminmc.zaminshop.config.canonical;

public class CompatibilityWarning {
   private final String path;
   private final String message;

   public CompatibilityWarning(String path, String message) {
      this.path = path;
      this.message = message;
   }

   public String getPath() {
      return this.path;
   }

   public String getMessage() {
      return this.message;
   }

   public String format() {
      return this.path == null || this.path.isEmpty() ? this.message : this.path + ": " + this.message;
   }
}
