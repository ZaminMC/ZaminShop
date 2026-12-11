package net.zaminmc.zaminshop.bootstrap;

import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;

final class ZaminShopStartupReporter {
   private final ZaminShopPlugin plugin;

   ZaminShopStartupReporter(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void logStartupSummary(boolean startupPhase) {
      ShopLoadReport report = this.plugin.getShopManager().getLastLoadReport();
      if (Settings.debug && Settings.startupLogShowShopBreakdown) {
         this.plugin.getShopManager().logShopBreakdown();
      }

      String serverLabel = this.describeServerLabel();
      String economyName = this.plugin.getEconomyManager().getDefaultEconomyProvider().getName();
      String permissionsState = this.plugin.enablePermissions() ? this.plugin.getPermissions().getProviderName() : "Bukkit";
      int skippedEntries = report.getSkippedShops() + report.getSkippedItems();
      long elapsedMillis = (System.nanoTime() - this.plugin.getStartupStartedAtNanos()) / 1000000L;
      if (startupPhase) {
         this.plugin.information("Running on " + serverLabel + " with Java " + System.getProperty("java.version") + ".");
         this.plugin.information("Using " + economyName + " for economy and " + permissionsState + " for permissions.");
         if (this.plugin.hasPlaceholderExpansion()) {
            this.plugin.information("Hooked into PlaceholderAPI: placeholders enabled.");
         }
      }

      String shops = net.zaminmc.zaminshop.util.StringUtils.pluralize(report.getLoadedShops(), "shop")
         + " | " + net.zaminmc.zaminshop.util.StringUtils.pluralize(report.getLoadedItems(), "item");
      if (skippedEntries > 0) {
         shops += " | " + net.zaminmc.zaminshop.util.StringUtils.pluralize(skippedEntries, "skipped entry");
      }

      int packCount = this.plugin.getShopManager().getShopPacksById().size();
      this.plugin.information("Loaded " + net.zaminmc.zaminshop.util.StringUtils.pluralize(packCount, "shop pack") + ", " + shops + ".");
      String result = (startupPhase ? "Ready" : "Reload complete") + " in " + elapsedMillis + "ms";
      String diagnosticsSummary = this.buildStartupSummaryCounts();
      if (!diagnosticsSummary.isEmpty()) {
         result += " | " + diagnosticsSummary;
      }

      if (this.plugin.hasStartupFailed()) {
         this.plugin.failure(result);
      } else if (this.plugin.getStartupWarningCount() > 0) {
         this.plugin.warningStatus(result);
      } else {
         this.plugin.success(result);
      }
   }

   String getSchedulerModeName() {
      return this.describeSchedulerMode();
   }

   String describeServerLabel() {
      String serverVersion = Bukkit.getVersion();
      String minecraftVersion = this.extractMinecraftVersion(serverVersion);
      return this.detectServerBrand(serverVersion) + " " + minecraftVersion;
   }

   String describeSchedulerMode() {
      if (ZaminShopPlugin.foliaLib().isFolia()) {
         return "Folia";
      }
      if (ZaminShopPlugin.foliaLib().isPaper()) {
         return "Paper";
      }
      if (ZaminShopPlugin.foliaLib().isUnsupported()) {
         return "Legacy fallback";
      }
      return "Spigot";
   }

   String buildStartupSummaryCounts() {
      List<String> parts = new ArrayList<String>(2);
      if (this.plugin.getStartupWarningCount() > 0) {
         parts.add(this.plugin.getStartupWarningCount() + " " + (this.plugin.getStartupWarningCount() == 1 ? "warning" : "warnings"));
      }
      if (this.plugin.getStartupErrorCount() > 0) {
         parts.add(this.plugin.getStartupErrorCount() + " " + (this.plugin.getStartupErrorCount() == 1 ? "error" : "errors"));
      }
      return String.join(", ", parts);
   }

   private String extractMinecraftVersion(String serverVersion) {
      int markerIndex = serverVersion.indexOf("(MC: ");
      if (markerIndex >= 0) {
         int closeIndex = serverVersion.indexOf(41, markerIndex);
         if (closeIndex > markerIndex) {
            return serverVersion.substring(markerIndex + 5, closeIndex).trim();
         }
      }

      String bukkitVersion = this.plugin.getServer().getBukkitVersion();
      int dashIndex = bukkitVersion.indexOf(45);
      return dashIndex >= 0 ? bukkitVersion.substring(0, dashIndex) : bukkitVersion;
   }

   private String detectServerBrand(String serverVersion) {
      if (serverVersion.contains("Purpur")) {
         return "Purpur";
      }
      if (serverVersion.contains("Paper")) {
         return serverVersion.contains("PaperSpigot") ? "PaperSpigot" : "Paper";
      }
      if (serverVersion.contains("Spigot")) {
         return "Spigot";
      }
      return Bukkit.getName();
   }
}
