package net.zaminmc.zaminshop.bootstrap;

import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import net.zaminmc.zaminshop.config.canonical.ConfigCompatibilityReport;
import net.zaminmc.zaminshop.config.menu.MenuValidationDiagnostic;
import net.zaminmc.zaminshop.config.menu.MenuValidationReport;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadDiagnostic;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.service.overwatcher.OverwatcherFinding;
import net.zaminmc.zaminshop.service.overwatcher.OverwatcherLevel;
import java.util.Collection;

/**
 * Produces a bounded lifecycle health report without repeating healthy zeroes.
 */
final class LifecycleAuditReporter {
   private static final int MAX_DETAILS = 6;
   private final ZaminShopPlugin plugin;
   private LifecycleHealthReport lastReport = new LifecycleHealthReport(0, 0, 0, 0);
   private String lastValidationSignature = "";
   private String lastFindingSignature = "";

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
      String validationSignature = this.buildValidationSignature(compatibility, menus, shops);
      String findingSignature = this.buildFindingSignature(findings);

      this.lastReport = new LifecycleHealthReport(errors, warnings, critical, watcherWarnings);
      boolean validationChanged = !validationSignature.equals(this.lastValidationSignature);
      boolean findingChanged = !findingSignature.equals(this.lastFindingSignature);
      if (validationChanged) {
         this.logConfigurationIssues(configErrors, configWarnings, menuErrors, menuWarnings, shopErrors, shopWarnings);
      }
      if (findingChanged) {
         this.logPricingSafetyIssues(critical, watcherWarnings);
      }
      if (validationChanged && (errors > 0 || warnings > 0)) {
         this.logValidationDetails(compatibility, menus, shops);
      }
      if (findingChanged && (critical > 0 || watcherWarnings > 0)) {
         this.logFindingDetails(findings);
      }
      this.lastValidationSignature = validationSignature;
      this.lastFindingSignature = findingSignature;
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
         this.plugin.failure("ZaminShop found " + net.zaminmc.zaminshop.util.StringUtils.pluralize(errors, "configuration error") + " and "
            + net.zaminmc.zaminshop.util.StringUtils.pluralize(warnings, "warning") + ": " + affected);
      } else {
         this.plugin.warningStatus("ZaminShop found " + net.zaminmc.zaminshop.util.StringUtils.pluralize(warnings, "configuration warning") + ": " + affected);
      }
   }

   private void logPricingSafetyIssues(int critical, int warnings) {
      if (!Settings.overwatcherEnabled) {
         return;
      } else if (critical > 0) {
         this.plugin.failure("ZaminShop detected " + net.zaminmc.zaminshop.util.StringUtils.pluralize(critical, "unsafe price configuration") + " and "
            + net.zaminmc.zaminshop.util.StringUtils.pluralize(warnings, "warning") + ". Review them with /zaminshop dump.");
      } else if (warnings > 0) {
         this.plugin.warningStatus("ZaminShop detected " + net.zaminmc.zaminshop.util.StringUtils.pluralize(warnings, "price configuration warning")
            + ". Review them with /zaminshop dump.");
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
            if (diagnostic.getSeverity() == net.zaminmc.zaminshop.feature.shop.loading.ShopLoadSeverity.INFO) {
               continue;
            }
            shown = this.detail("Shop", diagnostic.format(),
               diagnostic.getSeverity() == net.zaminmc.zaminshop.feature.shop.loading.ShopLoadSeverity.ERROR, shown);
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

   private String buildValidationSignature(ConfigCompatibilityReport compatibility, MenuValidationReport menus, ShopLoadReport shops) {
      StringBuilder builder = new StringBuilder();
      if (compatibility != null) {
         for (CompatibilityWarning error : compatibility.getErrors()) {
            builder.append("ce:").append(error.format()).append('\n');
         }
         for (CompatibilityWarning warning : compatibility.getWarnings()) {
            builder.append("cw:").append(warning.format()).append('\n');
         }
      }
      if (menus != null) {
         for (MenuValidationDiagnostic diagnostic : menus.getDiagnostics()) {
            builder.append("m:").append(diagnostic.format()).append('\n');
         }
      }
      if (shops != null) {
         for (ShopLoadDiagnostic diagnostic : shops.getDiagnostics()) {
            if (diagnostic.getSeverity() != net.zaminmc.zaminshop.feature.shop.loading.ShopLoadSeverity.INFO) {
               builder.append("s:").append(diagnostic.format()).append('\n');
            }
         }
      }
      return builder.toString();
   }

   private String buildFindingSignature(Collection<OverwatcherFinding> findings) {
      if (findings == null || findings.isEmpty()) {
         return "";
      }
      StringBuilder builder = new StringBuilder();
      for (OverwatcherFinding finding : findings) {
         builder.append(finding.getLevel()).append(':')
            .append(finding.getFindingId()).append(':')
            .append(finding.getShopId()).append(':')
            .append(finding.getItemId()).append(':')
            .append(finding.getReason()).append('\n');
      }
      return builder.toString();
   }
}
