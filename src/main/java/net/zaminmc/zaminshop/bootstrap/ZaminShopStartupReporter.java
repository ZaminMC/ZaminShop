package net.zaminmc.zaminshop.bootstrap;

import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.item.ItemRuntimeSupport;
import java.util.ArrayList;
import java.util.Collections;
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
         this.plugin.information("Running on " + serverLabel + " with Java " + System.getProperty("java.version")
            + " (" + this.describeSchedulerMode() + " scheduler).");
         this.plugin.information("Using " + economyName + " for economy and " + permissionsState + " for permissions.");
         if (this.plugin.hasPlaceholderExpansion()) {
            this.plugin.information("Hooked into PlaceholderAPI: placeholders enabled.");
         }
         this.plugin.information("Capabilities: " + this.describeCapabilitySummary());
         this.plugin.information("Item hooks: " + this.describeResolvedItemHooks());
         // reflection detail stays at debug level: one line, no probe dumps (probe negatives are cached)
         this.plugin.debug("Capability detail: " + this.describeCapabilityDetail());
      }

      String shops = net.zaminmc.zaminshop.util.StringUtils.pluralize(report.getLoadedShops(), "shop")
         + " | " + net.zaminmc.zaminshop.util.StringUtils.pluralize(report.getLoadedItems(), "item");
      if (skippedEntries > 0) {
         shops += " | " + net.zaminmc.zaminshop.util.StringUtils.pluralize(skippedEntries, "skipped entry");
      }

      this.plugin.information("Loaded " + shops + ".");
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

   /**
    * Concise runtime capability summary for the startup log: platform, probed capabilities
    * and the Folia detection. Every entry comes from the probe-backed
    * {@link ServerCapabilityDetector} snapshot, not from version parsing.
    */
   String describeCapabilitySummary() {
      ServerCapabilities capabilities = ItemRuntimeSupport.current().getCapabilities();
      List<String> parts = new ArrayList<String>();
      parts.add("flattening " + enabledLabel(capabilities.supportsFlattening()));
      parts.add("modern sounds " + enabledLabel(capabilities.supportsModernSounds()));
      parts.add("long titles " + enabledLabel(capabilities.supportsLongInventoryTitles()));
      parts.add("hex colors " + enabledLabel(capabilities.supportsHexColors()));
      parts.add("offhand " + enabledLabel(capabilities.supportsOffhand()));
      parts.add("adventure " + enabledLabel(capabilities.supportsAdventureComponents()));
      return String.join(" | ", parts);
   }

   String describeResolvedItemHooks() {
      net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine engine = this.plugin.getDeluxeMenusEngine();
      if (engine == null || !engine.isStarted() || engine.getItemHooks().isEmpty()) {
         return "none";
      }
      List<String> hookIds = new ArrayList<String>(engine.getItemHooks().keySet());
      Collections.sort(hookIds);
      return String.join(", ", hookIds);
   }

   String describeCapabilityDetail() {
      ItemRuntimeSupport runtime = ItemRuntimeSupport.current();
      List<String> parts = new ArrayList<String>();
      parts.add("server version " + runtime.getCapabilities().getServerVersion());
      parts.add("potion meta " + enabledLabel(runtime.supportsPotionMeta()));
      parts.add("modern potion base " + enabledLabel(runtime.supportsModernPotionBaseType()));
      parts.add("player profile heads " + enabledLabel(runtime.supportsPlayerProfileHeads()));
      parts.add("custom model data " + enabledLabel(runtime.supportsCustomModelData()));
      parts.add("unbreakable " + enabledLabel(runtime.supportsUnbreakableApi()));
      parts.add("attribute reset " + enabledLabel(runtime.supportsAttributeModifierReset()));
      parts.add("goat horns " + enabledLabel(runtime.supportsGoatHorns()));
      parts.add("armor trim " + enabledLabel(runtime.supportsArmorTrim()));
      return String.join(" | ", parts);
   }

   private static String enabledLabel(boolean enabled) {
      return enabled ? "on" : "off";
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
