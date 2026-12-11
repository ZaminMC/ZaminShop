package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.ZaminSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.hook.item.ItemProvider;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.service.economy.EconomyManager;
import com.zamin.zaminshop.service.economy.EconomyProviderIds;
import com.zamin.zaminshop.util.Constants;
import com.zamin.zaminshop.util.PluginUtils;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class HooksSubcommand extends ZaminSubCommand {
   public HooksSubcommand() {
      this.aliases.add("hooks");
      this.correctUsage = "/zaminshop hooks";
      this.permission = "zaminshop.admin.diagnostics";
      this.senderMustBePlayer = false;
   }

   @Override
   public void execute() {
      // Diagnostics permission is already enforced by the subcommand base; debug
      // mode is not required so owners can check hooks on live servers.
      this.msgConfigLines("debug.hooks.header");
      this.sendHook(Constants.PLUGIN_PLACEHOLDERAPI, this.main.hasPlaceholderExpansion(), this.describePlaceholderApi());
      this.sendHook(Constants.PLUGIN_LANGUTILS, this.main.getLanguageProvider() != null, this.describeLangUtils());
      this.sendHook("Permissions", this.main.getPermissions() != null, this.describePermissions());
      this.sendEconomyHooks();
      this.sendItemHooks();
      this.sendSpawnerHooks();
      this.msgConfigLines("debug.hooks.footer");
   }

   private void sendSpawnerHooks() {
      if (this.main.getSpawnerManager() == null) {
         return;
      }

      boolean external = this.main.getSpawnerManager().isUsingExternalProvider();
      this.sendHook("Spawners/" + this.main.getSpawnerManager().getActiveProviderName(), true,
         external ? "external provider active" : "built-in handler active");
   }

   private void sendEconomyHooks() {
      EconomyManager economyManager = this.main.getEconomyManager();
      if (economyManager == null) {
         this.sendHook("Economy", false, "economy manager is not available");
         return;
      }

      Map<String, String> statuses = economyManager.getProviderStatusReasons();
      String selectedProviderId = economyManager.getSelectedProviderId();
      Set<String> providerIds = new LinkedHashSet<String>();
      providerIds.add(EconomyProviderIds.normalize(Settings.defaultCurrencyProviderId));
      providerIds.addAll(Settings.currencyProviderTypes.keySet());
      providerIds.addAll(statuses.keySet());
      for (String providerId : providerIds) {
         String normalizedId = EconomyProviderIds.normalize(providerId);
         if (normalizedId.isEmpty()) {
            continue;
         }

         boolean enabled = economyManager.isProviderEnabled(normalizedId);
         EconomyProvider provider = economyManager.getEconomyProvider(normalizedId);
         String detail = statuses.containsKey(normalizedId) ? statuses.get(normalizedId) : "not configured";
         if (enabled && provider != null) {
            detail = provider.getName() + " | " + detail;
         }
         if (enabled && normalizedId.equals(selectedProviderId)) {
            detail = detail + " | selected";
         }
         this.sendHook("Economy/" + normalizedId, enabled, detail);
      }

      String activeProviderId = economyManager.getSelectedProviderId();
      String selectedDetail = activeProviderId == null || activeProviderId.trim().isEmpty() ? "none" : activeProviderId;
      this.sendHook("Runtime/economy-selected", activeProviderId != null && !activeProviderId.trim().isEmpty(), selectedDetail);
      this.sendHook("Runtime/vault-refresh-task", this.main.getPendingVaultRefreshTaskCount() > 0, String.valueOf(this.main.getPendingVaultRefreshTaskCount()));
   }

   private void sendItemHooks() {
      if (this.main.getItemManager() == null) {
         return;
      }

      for (ItemProvider provider : this.main.getItemManager().getItemProviders()) {
         if (provider == null) {
            continue;
         }
         this.sendHook("Items/" + provider.getName(), provider.isReady(), provider.isReady() ? "ready" : "provider is registered but not ready");
      }
      if (this.main.getMenuInputService() != null) {
         this.sendHook("Runtime/input-sessions", true, String.valueOf(this.main.getMenuInputService().getActiveSessionCount()));
         this.sendHook("Runtime/amount-states", true, String.valueOf(this.main.getMenuInputService().getTrackedAmountStateCount()));
      }
      if (this.main.getTransactionService() != null) {
         this.sendHook("Runtime/transaction-locks", true, String.valueOf(this.main.getTransactionService().getLockService().getActiveLockCount()));
      }
      if (this.main.getShopManager() != null && this.main.getShopManager().getLastLoadReport() != null) {
         this.sendHook(
            "Runtime/shop-content",
            true,
            com.zamin.zaminshop.util.StringUtils.pluralize(this.main.getShopManager().getShopPacksById().size(), "pack") + ", "
               + com.zamin.zaminshop.util.StringUtils.pluralize(this.main.getShopManager().getLastLoadReport().getLoadedShops(), "shop") + ", "
               + com.zamin.zaminshop.util.StringUtils.pluralize(this.main.getShopManager().getLastLoadReport().getLoadedItems(), "item")
         );
      }
   }

   private String describePlaceholderApi() {
      if (this.main.hasPlaceholderExpansion()) {
         return "registered";
      }
      if (PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_PLACEHOLDERAPI)) {
         return "plugin is installed but the expansion is not registered";
      }
      return "plugin is not installed";
   }

   private String describeLangUtils() {
      if (this.main.getLanguageProvider() != null) {
         return "localized item names enabled";
      }
      if (PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_LANGUTILS)) {
         return "plugin is installed but its API is unavailable";
      }
      return "plugin is not installed";
   }

   private String describePermissions() {
      if (this.main.getPermissions() != null) {
         return this.main.getPermissions().getProviderName();
      }
      return "falling back to Bukkit defaults";
   }

   private void sendHook(String name, boolean hooked, String detail) {
      String color = hooked ? "&a" : "&c";
      this.msg(color + name + "&7 - &f" + detail);
   }
}
