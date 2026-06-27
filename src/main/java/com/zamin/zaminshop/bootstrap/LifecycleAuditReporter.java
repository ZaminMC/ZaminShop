package com.zamin.zaminshop.bootstrap;

import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import com.zamin.zaminshop.config.canonical.ConfigCompatibilityReport;
import com.zamin.zaminshop.config.menu.MenuValidationDiagnostic;
import com.zamin.zaminshop.config.menu.MenuValidationReport;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadDiagnostic;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.service.overwatcher.OverwatcherFinding;
import com.zamin.zaminshop.service.overwatcher.OverwatcherLevel;
import java.util.Collection;

/**
 * Produces a bounded lifecycle health report without repeating healthy zeroes.
 */
final class LifecycleAuditReporter {
   private static final int MAX_DETAILS = 6;
   private final ZaminShopPlugin plugin;
   private LifecycleHealthReport lastReport = new LifecycleHealthReport(0, 0, 0, 0);

   LifecycleAuditReporter(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   LifecycleHealthReport report(
      ConfigCompatibilityReport compatibility,
      MenuValidationReport menus,
      ShopLoadReport shops,
      Collection<OverwatcherFinding> findings
   ) {
      int configErrors = compatibility == null ? 0 : compatibility.getErrors().size();
      int configWarnings = compatibility == null ? 0 : compatibility.getWarnings().size();
      int menuErrors = menus == null ? 0 : menus.getErrorCount();
      int menuWarnings = menus == null ? 0 : menus.getWarningCount();
      int shopErrors = shops == null ? 0 : shops.getErrorsCount();
      int shopWarnings = shops == null ? 0 : shops.getWarningsCount();
      int critical = countFindings(findings, OverwatcherLevel.CRITICAL);
      int watcherWarnings = countFindings(findings, OverwatcherLevel.WARNING);
      int errors = configErrors + menuErrors + shopErrors;
      int warnings = configWarnings + menuWarnings + shopWarnings;

      this.lastReport = new LifecycleHealthReport(errors, warnings, critical, watcherWarnings);
      this.logConfigurationIssues(configErrors, configWarnings, menuErrors, menuWarnings, shopErrors, shopWarnings);
      this.logPricingSafetyIssues(critical, watcherWarnings);
      if (errors > 0 || warnings > 0) {
         this.logValidationDetails(compatibility, menus, shops);
      }
      if (critical > 0 || watcherWarnings > 0) {
         this.logFindingDetails(findings);
      }
      return this.lastReport;
   }

   LifecycleHealthReport getLastReport() {
      return this.lastReport;
   }

   private void logConfigurationIssues(
      int configErrors,
      int configWarnings,
      int menuErrors,
      int menuWarnings,
      int shopErrors,
      int shopWarnings
   ) {
      int errors = configErrors + menuErrors + shopErrors;
      int warnings = configWarnings + menuWarnings + shopWarnings;
      if (errors == 0 && warnings == 0) {
         return;
      }

      StringBuilder affected = new StringBuilder();
      appendAffected(affected, "configuration", configErrors, configWarnings);
      appendAffected(affected, "menus", menuErrors, menuWarnings);
      appendAffected(affected, "shops", shopErrors, shopWarnings);
      if (errors > 0) {
         this.plugin.failure("ZaminShop found " + errors + " configuration error(s) and "
            + warnings + " warning(s): " + affected);
      } else {
         this.plugin.warningStatus("ZaminShop found " + warnings + " configuration warning(s): " + affected);
      }
   }

   private void logPricingSafetyIssues(int critical, int warnings) {
      if (!Settings.overwatcherEnabled) {
         return;
      } else if (critical > 0) {
         this.plugin.failure("ZaminShop detected " + critical + " unsafe price configuration(s) and "
            + warnings + " warning(s). Review them with /zaminshop dump.");
      } else if (warnings > 0) {
         this.plugin.warningStatus("ZaminShop detected " + warnings
            + " price configuration warning(s). Review them with /zaminshop dump.");
      }
   }

   private void logValidationDetails(ConfigCompatibilityReport compatibility, MenuValidationReport menus, ShopLoadReport shops) {
      int shown = 0;
      if (compatibility != null) {
         for (CompatibilityWarning error : compatibility.getErrors()) {
            shown = this.detail("Configuration", error.format(), true, shown);
         }
         for (CompatibilityWarning warning : compatibility.getWarnings()) {
            shown = this.detail("Configuration", warning.format(), false, shown);
         }
      }
      if (menus != null) {
         for (MenuValidationDiagnostic diagnostic : menus.getDiagnostics()) {
            shown = this.detail("Menu", diagnostic.format(),
               diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR, shown);
         }
      }
      if (shops != null) {
         for (ShopLoadDiagnostic diagnostic : shops.getDiagnostics()) {
            if (diagnostic.getSeverity() == com.zamin.zaminshop.feature.shop.loading.ShopLoadSeverity.INFO) {
               continue;
            }
            shown = this.detail("Shop", diagnostic.format(),
               diagnostic.getSeverity() == com.zamin.zaminshop.feature.shop.loading.ShopLoadSeverity.ERROR, shown);
         }
      }
   }

   private void logFindingDetails(Collection<OverwatcherFinding> findings) {
      if (findings == null) {
         return;
      }
      int shown = 0;
      for (OverwatcherFinding finding : findings) {
         if (shown >= MAX_DETAILS) {
            break;
         }
         String detail = finding.getFindingId() + " " + finding.getShopId() + "/" + finding.getItemId()
            + " | " + finding.getReason();
         if (finding.getLevel() == OverwatcherLevel.CRITICAL) {
            this.plugin.failure("Unsafe shop price: " + detail);
         } else {
            this.plugin.warningStatus("Shop price warning: " + detail);
         }
         shown++;
      }
   }

   private int detail(String component, String detail, boolean error, int shown) {
      if (shown >= MAX_DETAILS) {
         return shown;
      }
      if (error) {
         this.plugin.failure(component + ": " + detail);
      } else {
         this.plugin.warningStatus(component + ": " + detail);
      }
      return shown + 1;
   }

   private static int countFindings(Collection<OverwatcherFinding> findings, OverwatcherLevel level) {
      int count = 0;
      if (findings != null) {
         for (OverwatcherFinding finding : findings) {
            if (finding.getLevel() == level) {
               count++;
            }
         }
      }
      return count;
   }

   private static void appendAffected(StringBuilder output, String label, int errors, int warnings) {
      if (errors == 0 && warnings == 0) {
         return;
      }
      if (output.length() > 0) {
         output.append(", ");
      }
      output.append(label).append(' ').append(errors).append('/').append(warnings);
   }
}
