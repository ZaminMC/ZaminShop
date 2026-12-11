package net.zaminmc.zaminshop.feature.shop.loading;

public class ShopLoadDiagnostic {
   private final ShopLoadSeverity severity;
   private final String location;
   private final String message;

   public ShopLoadDiagnostic(ShopLoadSeverity severity, String location, String message) {
      this.severity = severity;
      this.location = location;
      this.message = message;
   }

   public ShopLoadSeverity getSeverity() {
      return this.severity;
   }

   public String getLocation() {
      return this.location;
   }

   public String getMessage() {
      return this.message;
   }

   public String format() {
      return this.location + ": " + this.message;
   }
}
