package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.menu.MenuValidationDiagnostic;
import com.zamin.zaminshop.config.menu.MenuValidationReport;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import com.zamin.zaminshop.config.canonical.ConfigCompatibilityReport;
import com.zamin.zaminshop.config.canonical.ConfigCompatibilityValidator;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadDiagnostic;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import java.util.LinkedHashMap;
import java.util.Map;

public class ValidateSubcommand extends BSubCommand {
   private static final int MAX_DETAILS = 12;

   public ValidateSubcommand() {
      this.aliases.add("validate");
      this.correctUsage = "/zaminshop validate";
      this.permission = "zaminshop.admin.validate";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      ServerCapabilities capabilities = (new ServerCapabilityDetector()).detect();
      ConfigCompatibilityReport compatibilityReport = (new ConfigCompatibilityValidator(this.main, capabilities)).validate();
      this.msgConfigLines("MSG.VALIDATE.HEADER", "%configVersion%", String.valueOf(compatibilityReport.getConfigVersion()), "%serverVersion%", capabilities.getServerVersion());
      this.msgConfig("MSG.VALIDATE.CAPABILITIES",
         "%flattening%", String.valueOf(capabilities.supportsFlattening()),
         "%customModelData%", String.valueOf(capabilities.supportsCustomModelData()),
         "%hexColors%", String.valueOf(capabilities.supportsHexColors()),
         "%modernSounds%", String.valueOf(capabilities.supportsModernSounds())
      );
      int compatibilityShown = 0;
      for(CompatibilityWarning warning : compatibilityReport.getErrors()) {
         if (compatibilityShown >= MAX_DETAILS) {
            break;
         }

         this.msgConfig("MSG.VALIDATE.COMPATIBILITY.ERROR", "%detail%", warning.format());
         ++compatibilityShown;
      }

      for(CompatibilityWarning warning : compatibilityReport.getWarnings()) {
         if (compatibilityShown >= MAX_DETAILS) {
            break;
         }

         this.msgConfig("MSG.VALIDATE.COMPATIBILITY.WARNING", "%detail%", warning.format());
         ++compatibilityShown;
      }

      MenuValidationReport menuReport = this.main.getMenuSettingsValidator().buildReport();
      this.msgConfig("MSG.VALIDATE.MENU.SUMMARY", "%errors%", String.valueOf(menuReport.getErrorCount()), "%warnings%", String.valueOf(menuReport.getWarningCount()));
      this.sendMenuDiagnostics(menuReport);

      ShopLoadReport report = this.main.validateShopConfiguration();
      String summary;
      if (!report.hasErrors() && !report.hasWarnings()) {
         summary = Lang.MSG_VALIDATE_OK.toMsg();
      } else {
         summary = Lang.MSG_VALIDATE_ISSUES.toMsg();
      }

      summary = summary.replace("%shops%", String.valueOf(report.getLoadedShops())).replace("%items%", String.valueOf(report.getLoadedItems())).replace("%skippedShops%", String.valueOf(report.getSkippedShops())).replace("%skippedItems%", String.valueOf(report.getSkippedItems())).replace("%warnings%", String.valueOf(report.getWarningsCount())).replace("%errors%", String.valueOf(report.getErrorsCount()));
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().setValidationSummary(String.valueOf(report.getLoadedShops()), String.valueOf(report.getLoadedItems()), String.valueOf(report.getSkippedShops()), String.valueOf(report.getSkippedItems()), String.valueOf(report.getWarningsCount()), String.valueOf(report.getErrorsCount()));
      }

      this.msg(summary);
      int shown = 0;

      for(ShopLoadDiagnostic diagnostic : report.getDiagnostics()) {
         if (shown >= MAX_DETAILS) {
            break;
         }

         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().setValidationDiagnostic(diagnostic.getSeverity().name(), diagnostic.format());
         }

         this.msgConfig("MSG.VALIDATE.DETAIL", "%severity%", diagnostic.getSeverity().name(), "%detail%", diagnostic.format());
         ++shown;
      }

      if (report.getDiagnostics().size() > shown) {
         this.msgConfig("MSG.VALIDATE.MORE", "%count%", String.valueOf(report.getDiagnostics().size() - shown));
      }

      if (report.hasErrors() || report.hasWarnings()) {
         report.logToConsole(this.main);
      }
   }

   private void sendMenuDiagnostics(MenuValidationReport report) {
      if (report == null || report.getDiagnostics().isEmpty()) {
         return;
      }

      Map<String, Integer> shownByFile = new LinkedHashMap<>();
      int shown = 0;
      for(MenuValidationDiagnostic diagnostic : report.getDiagnostics()) {
         if (shown >= MAX_DETAILS) {
            break;
         }

         int fileCount = shownByFile.getOrDefault(diagnostic.getFile(), 0);
         if (fileCount == 0) {
            this.msgConfig("MSG.VALIDATE.MENU.FILE", "%file%", diagnostic.getFile());
         }

         if (fileCount >= 3) {
            continue;
         }

         this.msgConfig("MSG.VALIDATE.MENU.DIAGNOSTIC", "%severity%", diagnostic.getSeverity().name(), "%detail%", formatMenuDiagnostic(diagnostic));
         shownByFile.put(diagnostic.getFile(), fileCount + 1);
         ++shown;
      }

      if (report.getDiagnostics().size() > shown) {
         this.msgConfig("MSG.VALIDATE.MENU.MORE", "%count%", String.valueOf(report.getDiagnostics().size() - shown));
      }
   }

   private static String formatMenuDiagnostic(MenuValidationDiagnostic diagnostic) {
      String location = diagnostic.getLocation();
      return (location == null || location.trim().isEmpty() ? "" : "[" + location + "] ") + diagnostic.getMessage();
   }
}
