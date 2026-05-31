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
import com.zamin.zaminshop.util.ChatUtils;
import java.util.LinkedHashMap;
import java.util.List;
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
      this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7Config version: &f" + compatibilityReport.getConfigVersion() + "&7, server: &f" + capabilities.getServerVersion()));
      this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7Capabilities: flattening=&f" + capabilities.supportsFlattening() + "&7, customModelData=&f" + capabilities.supportsCustomModelData() + "&7, hexColors=&f" + capabilities.supportsHexColors() + "&7, modernSounds=&f" + capabilities.supportsModernSounds()));
      int compatibilityShown = 0;
      for(CompatibilityWarning warning : compatibilityReport.getErrors()) {
         if (compatibilityShown >= MAX_DETAILS) {
            break;
         }

         this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&cCompatibility error: &f" + warning.format()));
         ++compatibilityShown;
      }

      for(CompatibilityWarning warning : compatibilityReport.getWarnings()) {
         if (compatibilityShown >= MAX_DETAILS) {
            break;
         }

         this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&eCompatibility warning: &f" + warning.format()));
         ++compatibilityShown;
      }

      MenuValidationReport menuReport = this.main.getMenuSettingsValidator().buildReport();
      this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7Menus: &f" + menuReport.getErrorCount() + "&c error(s)&7, &f" + menuReport.getWarningCount() + "&e warning(s)"));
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

         String detail = Lang.MSG_VALIDATE_DETAIL.toString().replace("%severity%", diagnostic.getSeverity().name()).replace("%detail%", diagnostic.format());
         this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + detail));
         ++shown;
      }

      if (report.getDiagnostics().size() > shown) {
         this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7... and " + (report.getDiagnostics().size() - shown) + " more diagnostics in the console report."));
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
            this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7Menu file: &f" + diagnostic.getFile()));
         }

         if (fileCount >= 3) {
            continue;
         }

         String color = diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR ? "&c" : "&e";
         this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + color + diagnostic.getSeverity().name() + "&7 " + formatMenuDiagnostic(diagnostic)));
         shownByFile.put(diagnostic.getFile(), fileCount + 1);
         ++shown;
      }

      if (report.getDiagnostics().size() > shown) {
         this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7... and " + (report.getDiagnostics().size() - shown) + " more menu diagnostics."));
      }
   }

   private static String formatMenuDiagnostic(MenuValidationDiagnostic diagnostic) {
      String location = diagnostic.getLocation();
      return (location == null || location.trim().isEmpty() ? "" : "[" + location + "] ") + diagnostic.getMessage();
   }
}
