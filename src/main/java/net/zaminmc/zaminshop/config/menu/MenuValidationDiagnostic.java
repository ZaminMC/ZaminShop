package net.zaminmc.zaminshop.config.menu;

public class MenuValidationDiagnostic {
   public enum Severity {
      WARNING,
      ERROR
   }

   private final Severity severity;
   private final String file;
   private final String location;
   private final String message;

   public MenuValidationDiagnostic(Severity severity, String file, String location, String message) {
      this.severity = severity;
      this.file = file;
      this.location = location;
      this.message = message;
   }

   public Severity getSeverity() {
      return this.severity;
   }

   public String getFile() {
      return this.file;
   }

   public String getLocation() {
      return this.location;
   }

   public String getMessage() {
      return this.message;
   }

   public String format() {
      String suffix = this.location == null || this.location.trim().isEmpty() ? "" : " [" + this.location + "]";
      return this.file + suffix + ": " + this.message;
   }
}
