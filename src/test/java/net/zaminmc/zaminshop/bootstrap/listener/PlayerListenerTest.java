package net.zaminmc.zaminshop.bootstrap.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionHolder;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionService;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.player.PlayerManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.Test;

/**
 * Ports the pre-cutover click-handler tests onto the engine routing: engine
 * menus are never double-handled, remaining ZaminShop-built inventories are
 * cancelled and dispatched, and the currency selection continues the stored
 * transaction request.
 */
class PlayerListenerTest {

   @Test
   void fakeHolderInventoryIsCancelledWithoutDispatch() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      InventoryClickEvent event = clickEvent(player, 4, ClickType.LEFT);
      ZaminInventoryHolder holder = mock(ZaminInventoryHolder.class);
      when(holder.getInventory()).thenReturn(mock(Inventory.class));
      topInventoryWithHolder(event, holder.getInventory(), 27, holder);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);

      new InventoryClickHandler(plugin, new CurrencySelectionClickHandler(plugin)).handle(event);

      verify(event).setCancelled(true);
   }

   @Test
   void currencySelectionClickContinuesStoredTransaction() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      CurrencySelectionService selectionService = mock(CurrencySelectionService.class);
      ShopManager shopManager = mock(ShopManager.class);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      ShopItem item = mock(ShopItem.class);

      CurrencySelectionHolder holder = mock(CurrencySelectionHolder.class);
      when(holder.getInventory()).thenReturn(mock(Inventory.class));
      when(holder.getProviderId(11)).thenReturn("vault");
      when(holder.getShopItem()).thenReturn(item);
      when(holder.getAction()).thenReturn(ShopManager.ShopAction.BUY);
      when(holder.getAmount()).thenReturn(5);
      InventoryClickEvent event = clickEvent(player, 11, ClickType.LEFT);
      topInventoryWithHolder(event, holder.getInventory(), 27, holder);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(plugin.getCurrencySelectionService()).thenReturn(selectionService);
      when(plugin.getShopManager()).thenReturn(shopManager);
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);
      when(item.getType()).thenReturn(ShopItemType.ITEM);

      new InventoryClickHandler(plugin, new CurrencySelectionClickHandler(plugin)).handle(event);

      verify(event).setCancelled(true);
      verify(selectionService).select(player, item, ShopManager.ShopAction.BUY, "vault");
      verify(shopManager).handleItemBuy(player, item, 5, true, true);
   }

   @Test
   void currencySelectionSellActionSellsStoredAmount() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      CurrencySelectionService selectionService = mock(CurrencySelectionService.class);
      ShopManager shopManager = mock(ShopManager.class);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      ShopItem item = mock(ShopItem.class);

      CurrencySelectionHolder holder = mock(CurrencySelectionHolder.class);
      when(holder.getInventory()).thenReturn(mock(Inventory.class));
      when(holder.getProviderId(11)).thenReturn("vault");
      when(holder.getShopItem()).thenReturn(item);
      when(holder.getAction()).thenReturn(ShopManager.ShopAction.SELL);
      when(holder.getAmount()).thenReturn(3);
      InventoryClickEvent event = clickEvent(player, 11, ClickType.LEFT);
      topInventoryWithHolder(event, holder.getInventory(), 27, holder);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(plugin.getCurrencySelectionService()).thenReturn(selectionService);
      when(plugin.getShopManager()).thenReturn(shopManager);
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);
      when(item.getType()).thenReturn(ShopItemType.ITEM);

      new InventoryClickHandler(plugin, new CurrencySelectionClickHandler(plugin)).handle(event);

      verify(selectionService).select(player, item, ShopManager.ShopAction.SELL, "vault");
      verify(shopManager).handleItemSell(player, item, 3, true, true, true);
   }

   @Test
   void currencySelectionSlotWithoutProviderIsCancelledOnly() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      CurrencySelectionHolder holder = mock(CurrencySelectionHolder.class);
      when(holder.getInventory()).thenReturn(mock(Inventory.class));
      when(holder.getProviderId(4)).thenReturn(null);
      InventoryClickEvent event = clickEvent(player, 4, ClickType.LEFT);
      topInventoryWithHolder(event, holder.getInventory(), 27, holder);
      when(player.getUniqueId()).thenReturn(playerId);

      new InventoryClickHandler(plugin, new CurrencySelectionClickHandler(plugin)).handle(event);

      verify(event).setCancelled(true);
      verify(plugin, never()).getShopManager();
   }

   @Test
   void clicksOutsideTrackedSurfacesAreLeftToTheEngine() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      InventoryClickEvent event = clickEvent(player, 4, ClickType.LEFT);
      topInventory(event, mock(Inventory.class), 27);
      when(player.getUniqueId()).thenReturn(playerId);

      new InventoryClickHandler(plugin, new CurrencySelectionClickHandler(plugin)).handle(event);

      // The engine listener cancels engine menu clicks; ZaminShop's handler
      // must not interfere with anything it does not track.
      verify(event, never()).setCancelled(true);
   }

   private static InventoryClickEvent clickEvent(Player player, int rawSlot, ClickType clickType) {
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      when(event.getWhoClicked()).thenReturn(player);
      when(event.getRawSlot()).thenReturn(rawSlot);
      when(event.getClick()).thenReturn(clickType);
      when(event.getAction()).thenReturn(InventoryAction.PICKUP_ALL);
      when(event.getSlotType()).thenReturn(InventoryType.SlotType.CONTAINER);
      when(event.getView()).thenReturn(view);
      return event;
   }

   private static void topInventory(InventoryClickEvent event, Inventory top, int size) {
      when(top.getSize()).thenReturn(size);
      when(event.getView().getTopInventory()).thenReturn(top);
      when(event.getInventory()).thenReturn(top);
   }

   private static void topInventoryWithHolder(InventoryClickEvent event, Inventory top, int size, org.bukkit.inventory.InventoryHolder holder) {
      topInventory(event, top, size);
      when(top.getHolder()).thenReturn(holder);
   }
}
