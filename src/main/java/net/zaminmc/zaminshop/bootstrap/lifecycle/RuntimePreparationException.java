package net.zaminmc.zaminshop.bootstrap.lifecycle;

import net.zaminmc.zaminshop.config.menu.MenuValidationDiagnostic;
import net.zaminmc.zaminshop.config.menu.MenuValidationReport;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadDiagnostic;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RuntimePreparationException extends RuntimeException {
   private final ShopLoadReport shopLoadReport;
   private final MenuValidationReport menuValidationReport;
   private final List<String> details;

   public RuntimePreparationException(String message, ShopLoadReport shopLoadReport, MenuValidationReport menuValidationReport, Throwable cause) {
      super(message == null || message.trim().isEmpty() ? "Runtime preparation failed." : message, cause);
      this.shopLoadReport = shopLoadReport;
      this.menuValidationReport = menuValidationReport;
      this.details = Collections.unmodifiableList(this.buildDetails());
   }

   public ShopLoadReport getShopLoadReport() {
      return this.shopLoadReport;
   }

   public MenuValidationReport getMenuValidationReport() {
      return this.menuValidationReport;
   }

   public List<String> getDetails() {
      return this.details;
   }

   public boolean hasDetails() {
      return !this.details.isEmpty();
   }

   public static RuntimePreparationException find(Throwable throwable) {
      Throwable current = throwable;
      while (current != null) {
         if (current instanceof RuntimePreparationException) {
            return (RuntimePreparationException)current;
         }
         current = current.getCause();
      }
      return null;
   }

   private List<String> buildDetails() {
      List<String> result = new ArrayList<String>();
      if (this.menuValidationReport != null) {
         for(MenuValidationDiagnostic diagnostic : this.menuValidationReport.getDiagnostics()) {
            if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR) {
               result.add("Menu error: " + diagnostic.format());
            }
         }
      }

      if (this.shopLoadReport != null) {
         for(ShopLoadDiagnostic diagnostic : this.shopLoadReport.getDiagnostics()) {
            result.add("Shop " + diagnostic.getSeverity().name().toLowerCase(java.util.Locale.ROOT) + ": " + diagnostic.format());
         }
         result.add(this.shopLoadReport.buildSummary());
      }

      Throwable cause = this.getCause();
      if (cause != null && (result.isEmpty() || cause.getMessage() != null && !cause.getMessage().trim().isEmpty())) {
         result.add("Cause: " + cause.getClass().getSimpleName() + (cause.getMessage() == null || cause.getMessage().trim().isEmpty() ? "" : " - " + cause.getMessage()));
      }

      return result;
   }
}
