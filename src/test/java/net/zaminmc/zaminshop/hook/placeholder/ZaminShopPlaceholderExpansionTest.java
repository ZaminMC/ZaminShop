package net.zaminmc.zaminshop.hook.placeholder;

import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.economy.EconomyManager;
import net.zaminmc.zaminshop.service.favorite.FavoriteService;
import net.zaminmc.zaminshop.service.limit.SellLimitService;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderContextService;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import net.zaminmc.zaminshop.service.recent.RecentTransactionService;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ZaminShopPlaceholderExpansionTest {
   @Test
   void resolvesFavoritesRecentAndLimitPlaceholders() {
      Settings.favoriteMenuMaxRecordsPerPlayer = 25;
      Settings.favoritesLimitBypassPermission = "";

      UUID playerId = UUID.randomUUID();
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(playerId);
      when(player.getName()).thenReturn("Abasing");

      FavoriteService favoriteService = mock(FavoriteService.class);
      when(favoriteService.getCount(playerId)).thenReturn(3);
      when(favoriteService.getCount(player)).thenReturn(3);

      RecentTransactionService recentTransactionService = mock(RecentTransactionService.class);
      when(recentTransactionService.getBoughtCount(playerId)).thenReturn(5);
      when(recentTransactionService.getBoughtCount(player)).thenReturn(5);
      when(recentTransactionService.getSoldCount(playerId)).thenReturn(2);
      when(recentTransactionService.getSoldCount(player)).thenReturn(2);
      when(recentTransactionService.getEntries(player)).thenReturn(java.util.Collections.emptyList());
      when(recentTransactionService.getLatest(playerId)).thenReturn(new RecentTransactionEntry("blocks", "stone", RecentTransactionAction.SELL, 64, 3200.0D, 123L));
      when(recentTransactionService.getLatest(player)).thenReturn(new RecentTransactionEntry("blocks", "stone", RecentTransactionAction.SELL, 64, 3200.0D, 123L));

      SellLimitService sellLimitService = mock(SellLimitService.class);
      when(sellLimitService.getPlayerSnapshot(playerId)).thenReturn(new SellLimitService.PlayerSellLimitSnapshot(100.0D, 20, 250.0D, 40, 500.0D, 100, 1000.0D, 200));

      PlaceholderContextService placeholderContextService = mock(PlaceholderContextService.class);
      when(placeholderContextService.getValue(player, "query")).thenReturn("diamond blocks");
      when(placeholderContextService.getValue(player, "search-query")).thenReturn("diamond blocks");
      when(placeholderContextService.getValue(player, "search-count")).thenReturn("0");
      when(placeholderContextService.getValue(player, "shop")).thenReturn("blocks");
      when(placeholderContextService.getValue(player, "current-category")).thenReturn("Building Blocks");
      when(placeholderContextService.getValue(player, "current-category-id")).thenReturn("building_blocks");
      when(placeholderContextService.getValue(player, "current-item")).thenReturn("Melon Seeds");
      when(placeholderContextService.getValue(player, "current-item-id")).thenReturn("melon_seeds");
      when(placeholderContextService.getValue(player, "selected-item")).thenReturn("qa-crossbow:65");
      when(placeholderContextService.getValue(player, "selected-item-exact")).thenReturn("CROSSBOW");
      when(placeholderContextService.getValue(player, "selected-item-name")).thenReturn("Flamer");
      when(placeholderContextService.getValue(player, "storage-buyable")).thenReturn("27");
      when(placeholderContextService.getValue(player, "current-shop-pack")).thenReturn("survival");
      when(placeholderContextService.getValue(player, "current-shop-pack-id")).thenReturn("survival_shop");
      when(placeholderContextService.getValue(player, "transaction-id")).thenReturn("A1B2C3D4");
      when(placeholderContextService.getValue(player, "player-name")).thenReturn("Abasing");
      when(placeholderContextService.getValue(player, "prefix")).thenReturn("&aZaminShop > &f");

      PluginDescriptionFile description = new PluginDescriptionFile("ZaminShop", "1.6.0", "net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin");

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDescription()).thenReturn(description);
      when(plugin.getFavoriteService()).thenReturn(favoriteService);
      when(plugin.getRecentTransactionService()).thenReturn(recentTransactionService);
      when(plugin.getSellLimitService()).thenReturn(sellLimitService);
      when(plugin.getPlaceholderContextService()).thenReturn(placeholderContextService);

      ZaminShopPlaceholderExpansion expansion = new ZaminShopPlaceholderExpansion(plugin);
      assertEquals("3", expansion.onPlaceholderRequest(player, "favorites_count"));
      assertEquals("25", expansion.onPlaceholderRequest(player, "favorite_limit"));
      assertEquals("5", expansion.onPlaceholderRequest(player, "recent_bought_count"));
      assertEquals("2", expansion.onPlaceholderRequest(player, "recent_sold_count"));
      assertEquals("64", expansion.onPlaceholderRequest(player, "last_transaction_amount"));
      assertEquals("3200.0", expansion.onPlaceholderRequest(player, "last_transaction_price"));
      assertEquals("SELL", expansion.onPlaceholderRequest(player, "last_transaction_type"));
      assertEquals("100.0", expansion.onPlaceholderRequest(player, "daily_sell_money"));
      assertEquals("400.0", expansion.onPlaceholderRequest(player, "daily_sell_money_remaining"));
      assertEquals("160", expansion.onPlaceholderRequest(player, "weekly_items_sold_remaining"));
      assertEquals("diamond blocks", expansion.onPlaceholderRequest(player, "query"));
      assertEquals("diamond blocks", expansion.onPlaceholderRequest(player, "search_query"));
      assertEquals("0", expansion.onPlaceholderRequest(player, "search_count"));
      assertEquals("blocks", expansion.onPlaceholderRequest(player, "shop"));
      assertEquals("Building Blocks", expansion.onPlaceholderRequest(player, "current_category"));
      assertEquals("building_blocks", expansion.onPlaceholderRequest(player, "current_category_id"));
      assertEquals("Melon Seeds", expansion.onPlaceholderRequest(player, "current_item"));
      assertEquals("melon_seeds", expansion.onPlaceholderRequest(player, "current_item_id"));
      assertEquals("qa-crossbow:65", expansion.onPlaceholderRequest(player, "selected_item"));
      assertEquals("Flamer", expansion.onPlaceholderRequest(player, "selected_item_name"));
      assertEquals("CROSSBOW", expansion.onPlaceholderRequest(player, "selected_item_exact"));
      assertEquals("27", expansion.onPlaceholderRequest(player, "storage_buyable"));
      assertEquals("survival", expansion.onPlaceholderRequest(player, "current_shop_pack"));
      assertEquals("survival_shop", expansion.onPlaceholderRequest(player, "current_shop_pack_id"));
      assertEquals("A1B2C3D4", expansion.onPlaceholderRequest(player, "transaction_id"));
      assertEquals("Abasing", expansion.onPlaceholderRequest(player, "player_name"));
      assertEquals("&aZaminShop > &f", expansion.onPlaceholderRequest(player, "prefix"));
   }

   @Test
   void formatsActiveEconomyBalancePlaceholders() {
      Settings.numberFormatEnableShortScale = false;
      Settings.numberFormatHideFraction = false;
      Settings.numberFormatDecimalSeparator = ".";
      Settings.numberFormatGroupingSeparator = ",";
      Settings.numberFormatMinimumIntegerDigits = 1;
      Settings.numberFormatMaximumIntegerDigits = 40;
      Settings.numberFormatMinimumFractionDigits = 0;
      Settings.numberFormatMaximumFractionDigits = 2;

      Player player = mock(Player.class);

      EconomyProvider provider = mock(EconomyProvider.class);
      when(provider.getBalance(player)).thenReturn(1747229.1D);
      when(provider.getCurrencyPrefix()).thenReturn("$");
      when(provider.getCurrencySuffix()).thenReturn("");

      EconomyManager economyManager = mock(EconomyManager.class);
      when(economyManager.getDefaultEconomyProvider()).thenReturn(provider);

      PluginDescriptionFile description = new PluginDescriptionFile("ZaminShop", "0.6.8", "net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin");
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDescription()).thenReturn(description);
      when(plugin.getEconomyManager()).thenReturn(economyManager);

      ZaminShopPlaceholderExpansion expansion = new ZaminShopPlaceholderExpansion(plugin);

      assertEquals("1747229.1", expansion.onPlaceholderRequest(player, "eco_balance"));
      assertEquals("1747229.10", expansion.onPlaceholderRequest(player, "eco_balance_fixed"));
      assertEquals("1747229.100", expansion.onPlaceholderRequest(player, "eco_balance_3dp"));
      assertEquals("1,747,229.10", expansion.onPlaceholderRequest(player, "eco_balance_commas"));
      assertEquals("$1,747,229.1", expansion.onPlaceholderRequest(player, "eco_balance_formatted"));
   }
}
