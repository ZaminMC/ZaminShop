package net.zaminmc.zaminshop.service.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.TestBukkit;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderContextService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

/**
 * Ports the configured-menu session tests onto the engine data snapshots:
 * the per-player snapshot replaces the old session objects, and the pending
 * trade state replaces the amount selector sessions.
 */
class EngineMenuDataServiceTest {

   @Test
   void emptyCatalogPreparesBlankCategoryGrid() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getShopManager()).thenReturn(null);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();

      service.prepareMainMenu(player);

      assertEquals("0", service.resolveToken(player, "zshop_categories_count"));
      assertEquals("false", service.resolveToken(player, "zshop_category_1_exists"));
      assertEquals("false", service.resolveToken(player, "zshop_category_21_exists"));
   }

   @Test
   void blankListSnapshotCarriesPaginationScalars() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getShopManager()).thenReturn(null);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();

      service.prepareList(player, EngineMenuDataService.ListKind.FAVORITES, 1, null, null);

      assertEquals("1", service.resolveToken(player, "zshop_favorite_page"));
      assertEquals("1", service.resolveToken(player, "zshop_favorite_max_page"));
      assertEquals("FAVORITE_RECENT", service.resolveToken(player, "zshop_favorite_sort"));
      assertEquals("false", service.resolveToken(player, "zshop_favorite_1_exists"));
   }

   @Test
   void sortModeCyclesThroughEveryMode() {
      EngineMenuDataService.ListKind search = EngineMenuDataService.ListKind.SEARCH;

      assertEquals("CHEAPEST", EngineMenuDataService.cycleSortMode(search, "RELEVANCE", 1));
      assertEquals("MOST_EXPENSIVE", EngineMenuDataService.cycleSortMode(search, "CHEAPEST", 1));
      assertEquals("ALPHABETICAL", EngineMenuDataService.cycleSortMode(search, "MOST_EXPENSIVE", 1));
      assertEquals("RELEVANCE", EngineMenuDataService.cycleSortMode(search, "ALPHABETICAL", 1));
      assertEquals("ALPHABETICAL", EngineMenuDataService.cycleSortMode(search, "RELEVANCE", -1));
      assertEquals("RELEVANCE", EngineMenuDataService.cycleSortMode(search, null, 0));
   }

   @Test
   void snapshotTokensReplaceAndUnknownZshopTokensBlankOut() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getShopManager()).thenReturn(null);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();

      service.prepareList(player, EngineMenuDataService.ListKind.RECENT, 2, "OLDEST", null);

      // An empty row list clamps the page back into range.
      assertEquals("1", service.resolveToken(player, "zshop_recent_page"));
      assertEquals("OLDEST", service.resolveToken(player, "zshop_recent_sort"));
      assertEquals("", service.replaceZshopTokens(player, "%zshop_unknown_token%"));
      // Non-zshop placeholders stay untouched for the caller's pipeline.
      assertEquals("%other%", service.replaceZshopTokens(player, "%other%"));
   }

   @Test
   void resolveTokenOnlyAnswersZshopTokens() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();

      assertNull(service.resolveToken(player, "other_token"));
      assertNull(service.resolveToken(player, null));
   }

   @Test
   void pendingTradeAmountMutationsClampToOne() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getShopManager()).thenReturn(null);
      when(plugin.getPlaceholderContextService()).thenReturn(null);
      when(plugin.getMenuInputService()).thenReturn(null);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();
      Shop shop = mock(Shop.class);
      ShopItem item = mock(ShopItem.class);
      when(shop.getId()).thenReturn("blocks");
      when(item.getId()).thenReturn("stone");

      assertNotNull(service.preparePendingTrade(player, shop, item, ShopManager.ShopAction.BUY, 32));
      assertEquals(42, service.mutatePendingAmount(player, "add", 10));
      assertEquals(42, service.mutatePendingAmount(player, "set", 42));
      assertEquals(41, service.mutatePendingAmount(player, "remove", 1));
      assertEquals(41, service.mutatePendingAmount(player, "unknown-verb", 5));
      assertEquals(1, service.mutatePendingAmount(player, "remove", 100));
      assertEquals(1, service.mutatePendingAmount(player, "add", 0));

      service.clearPendingTrade(player);
      assertNull(service.getPendingTrade(player));
      assertEquals(-1, service.mutatePendingAmount(player, "set", 5));
   }

   @Test
   void reopenWithoutEngineMenuIsAFailure() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();

      // No engine is running in tests, so no menu can be opened.
      assertFalse(service.reopenMainMenu(player));
      assertFalse(service.reopenList(player, EngineMenuDataService.ListKind.FAVORITES, 1, null));
      assertFalse(service.reopenPendingMenu(player, "amount-selector"));
   }

   @Test
   void pendingTradeLifecyclePublishesAndClearsEngineTokens() {
      TestBukkit.install();
      Settings.numberFormatEnableShortScale = false;
      Settings.numberFormatHideFraction = false;
      Settings.numberFormatDecimalSeparator = ".";
      Settings.numberFormatGroupingSeparator = ",";
      Settings.numberFormatMinimumIntegerDigits = 1;
      Settings.numberFormatMaximumIntegerDigits = 40;
      Settings.numberFormatMinimumFractionDigits = 0;
      Settings.numberFormatMaximumFractionDigits = 2;

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlaceholderContextService placeholderContext = new PlaceholderContextService(plugin);
      when(plugin.getPlaceholderContextService()).thenReturn(placeholderContext);
      net.zaminmc.zaminshop.service.input.MenuInputService menuInputService = mock(net.zaminmc.zaminshop.service.input.MenuInputService.class);
      when(plugin.getMenuInputService()).thenReturn(menuInputService);
      when(menuInputService.getMaxAllowedAmount(any(), any(), any(), any())).thenReturn(64);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();
      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn("blocks");
      when(shop.getEconomyProvider()).thenReturn(null);
      ShopItem item = mock(ShopItem.class);
      when(item.getId()).thenReturn("stone");
      when(item.getPage()).thenReturn(3);
      when(item.getMaxStackSize()).thenReturn(64);
      when(item.getType()).thenReturn(null);
      when(item.getItem()).thenReturn(null);
      when(item.getPlaceholder()).thenReturn(null);
      when(item.getSellPriceForAmount(any(Player.class), any(int.class))).thenReturn(12.5D);

      EngineMenuDataService.PendingTrade trade = service.preparePendingTrade(player, shop, item, ShopManager.ShopAction.SELL, 5);
      assertNotNull(trade);
      assertEquals(5, trade.amount);
      assertEquals("blocks", trade.returnCategoryId);
      assertEquals(3, trade.returnPage, "the pending trade remembers the category page to return to");
      assertTrue(service.getPendingTrade(player) != null);

      assertEquals("true", service.resolveToken(player, "zshop_pending_exists"));
      assertEquals("blocks", service.resolveToken(player, "zshop_pending_category"));
      assertEquals("stone", service.resolveToken(player, "zshop_pending_item_id"));
      assertEquals("5", service.resolveToken(player, "zshop_pending_amount"));
      assertEquals("sell", service.resolveToken(player, "zshop_pending_mode"));
      assertEquals("12.5", service.resolveToken(player, "zshop_pending_price"));
      assertEquals("3", service.resolveToken(player, "zshop_pending_return_page"));
      assertEquals("64", service.resolveToken(player, "zshop_pending_max"));

      assertEquals(9, service.mutatePendingAmount(player, "add", 4));
      assertEquals(1, service.mutatePendingAmount(player, "remove", 100), "amounts clamp to the minimum of one");
      assertEquals(64, service.mutatePendingAmount(player, "max", 0), "max clamps to the configured maximum allowed amount");
      assertEquals(5, service.mutatePendingAmount(player, "set", 5));

      service.clearPendingContext(player);

      assertNull(service.getPendingTrade(player), "closing or finishing the trade drops the pending trade");
      assertEquals("false", service.resolveToken(player, "zshop_pending_exists"));
      assertEquals("", service.resolveToken(player, "zshop_pending_amount"));
      assertEquals("", service.resolveToken(player, "zshop_pending_item_id"));
   }

   @Test
   void preparePendingTradeRejectsInvalidInput() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getPlaceholderContextService()).thenReturn(null);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player player = player();
      Shop shop = mock(Shop.class);
      ShopItem item = mock(ShopItem.class);

      assertNull(service.preparePendingTrade(null, shop, item, ShopManager.ShopAction.BUY, 1));
      assertNull(service.preparePendingTrade(player, null, item, ShopManager.ShopAction.BUY, 1));
      assertNull(service.preparePendingTrade(player, shop, null, ShopManager.ShopAction.BUY, 1));
      assertNull(service.preparePendingTrade(player, shop, item, null, 1));
      assertEquals(1, service.preparePendingTrade(player, shop, item, ShopManager.ShopAction.BUY, -7).amount,
         "non-positive amounts are clamped to a single unit");
      service.clearPendingTrade(player);
   }

   @Test
   void clearAllDropsPendingTradesAndSnapshotsOnReloadOrShutdown() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getPlaceholderContextService()).thenReturn(null);
      when(plugin.getMenuInputService()).thenReturn(null);
      EngineMenuDataService service = new EngineMenuDataService(plugin);
      Player first = player();
      Player second = player();
      Shop shop = mock(Shop.class);
      ShopItem item = mock(ShopItem.class);

      service.prepareMainMenu(first);
      assertNotNull(service.preparePendingTrade(first, shop, item, ShopManager.ShopAction.SELL, 3));
      assertNotNull(service.preparePendingTrade(second, shop, item, ShopManager.ShopAction.BUY, 2));

      service.clearAll();

      assertNull(service.getPendingTrade(first), "no pending trade may survive a reload or shutdown");
      assertNull(service.getPendingTrade(second));
      assertFalse(Boolean.parseBoolean(service.resolveToken(first, "zshop_pending_exists")), "stale pending tokens are dropped too");
      assertEquals("null", service.resolveToken(first, "zshop_categories_count"), "stale menu snapshots are dropped with them");
   }

   private static Player player() {
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(UUID.nameUUIDFromBytes("EngineMenu".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
      when(player.getName()).thenReturn("EngineMenu");
      return player;
   }
}
