package net.zaminmc.zaminshop.service.currency;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.economy.EconomyManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resolves the provider and price used by every transaction path.
 */
public final class CurrencyResolutionService {
   private final ZaminShopPlugin plugin;

   public CurrencyResolutionService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public List<ResolvedCurrency> resolveAvailable(ShopItem item, ShopManager.ShopAction action) {
      if (item == null || item.getShop() == null) {
         return Collections.emptyList();
      }

      EconomyManager economyManager = this.plugin.getEconomyManager();
      if (economyManager == null) {
         return this.resolveWithoutRuntime(item, action);
      }

      List<String> providerIds = this.resolveProviderIds(item);
      List<ResolvedCurrency> resolved = new ArrayList<ResolvedCurrency>();
      for(String providerId : providerIds) {
         EconomyProvider provider = economyManager.getEconomyProvider(providerId);
         if (provider == null) {
            continue;
         }
         double unitPrice = isSell(action) ? item.getSellPrice(providerId) : item.getBuyPrice(providerId);
         if (unitPrice > 0.0D) {
            resolved.add(new ResolvedCurrency(providerId, provider));
         }
      }
      return resolved;
   }

   private List<ResolvedCurrency> resolveWithoutRuntime(ShopItem item, ShopManager.ShopAction action) {
      double price = isSell(action) ? item.getSellPrice() : item.getBuyPrice();
      if (price <= 0.0D) {
         return Collections.emptyList();
      }
      return Collections.singletonList(new ResolvedCurrency("", null));
   }

   public ResolvedCurrency resolve(ShopItem item, ShopManager.ShopAction action, String requestedProviderId) {
      List<ResolvedCurrency> available = this.resolveAvailable(item, action);
      if (requestedProviderId != null) {
         for(ResolvedCurrency currency : available) {
            if (currency.getProviderId().equalsIgnoreCase(requestedProviderId)) {
               return currency;
            }
         }
      }
      return available.isEmpty() ? null : available.get(0);
   }

   public double resolvePrice(ShopItem item, ShopManager.ShopAction action, org.bukkit.entity.Player player, int amount, String providerId) {
      return isSell(action)
         ? item.getSellPriceForAmount(player, amount, providerId)
         : item.getBuyPriceForAmount(player, amount, providerId);
   }

   private List<String> resolveProviderIds(ShopItem item) {
      if (item.getCurrencyProviderId() != null && !item.getCurrencyProviderId().isEmpty()) {
         return Collections.singletonList(item.getCurrencyProviderId());
      }

      Shop shop = item.getShop();
      if (!shop.getCurrencyProviderIds().isEmpty()) {
         return shop.getCurrencyProviderIds();
      }

      if (!item.getProviderPrices().isEmpty()) {
         return new ArrayList<String>(item.getProviderPrices().keySet());
      }

      EconomyManager economyManager = this.plugin.getEconomyManager();
      String legacyProviderId = economyManager == null ? "" : economyManager.getProviderId(shop.getEconomyType());
      if (!legacyProviderId.isEmpty()) {
         if (economyManager != null && !economyManager.isProviderEnabled(legacyProviderId)) {
            String selectedProviderId = economyManager.getSelectedProviderId();
            if (selectedProviderId != null && !selectedProviderId.trim().isEmpty()) {
               return Collections.singletonList(selectedProviderId);
            }
         }
         return Collections.singletonList(legacyProviderId);
      }

      if (economyManager != null) {
         String selectedProviderId = economyManager.getSelectedProviderId();
         if (selectedProviderId != null && !selectedProviderId.trim().isEmpty()) {
            return Collections.singletonList(selectedProviderId);
         }
      }

      return Collections.singletonList(Settings.defaultCurrencyProviderId);
   }

   private static boolean isSell(ShopManager.ShopAction action) {
      return action == ShopManager.ShopAction.SELL || action == ShopManager.ShopAction.SELL_ALL;
   }

   public static final class ResolvedCurrency {
      private final String providerId;
      private final EconomyProvider provider;

      ResolvedCurrency(String providerId, EconomyProvider provider) {
         this.providerId = providerId;
         this.provider = provider;
      }

      public String getProviderId() {
         return this.providerId;
      }

      public EconomyProvider getProvider() {
         return this.provider;
      }
   }
}
