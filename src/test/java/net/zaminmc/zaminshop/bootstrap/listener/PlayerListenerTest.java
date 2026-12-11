package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.webhook.ShopWebhookEvent;
import net.zaminmc.zaminshop.webhook.ShopWebhookService;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.player.PlayerManager;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.Test;
import org.bukkit.configuration.file.YamlConfiguration;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

class PlayerListenerTest {
   @Test
   void favoriteClickFollowsConfiguredClickMap() throws Exception {
      PlayerListener listener = new PlayerListener(mock(ZaminShopPlugin.class));
      Method method = PlayerListener.class.getDeclaredMethod("isFavoriteClick", ClickType.class);
      method.setAccessible(true);

      Settings.clickActions.clear();
      Settings.clickActions.load(
         YamlConfiguration.loadConfiguration(new StringReader(
            "left: BUY\n" +
               "shift-left: FAVORITE\n" +
               "middle: NONE\n"
         )),
         false
      );

      assertTrue((Boolean)method.invoke(listener, ClickType.SHIFT_LEFT));
      assertFalse((Boolean)method.invoke(listener, ClickType.MIDDLE));
   }

   @Test
   void allowsShiftClickFromTopInventory() throws Exception {
      PlayerListener listener = new PlayerListener(mock(ZaminShopPlugin.class));
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
      when(event.getAction()).thenReturn(InventoryAction.MOVE_TO_OTHER_INVENTORY);
      when(event.getRawSlot()).thenReturn(5);
      when(event.getView()).thenReturn(view);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(54);

      Method method = PlayerListener.class.getDeclaredMethod("isUnsafeClick", InventoryClickEvent.class);
      method.setAccessible(true);

      assertFalse((Boolean)method.invoke(listener, event));
   }

   @Test
   void stillBlocksShiftClickMoveToOtherInventoryFromPlayerInventory() throws Exception {
      PlayerListener listener = new PlayerListener(mock(ZaminShopPlugin.class));
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
      when(event.getAction()).thenReturn(InventoryAction.MOVE_TO_OTHER_INVENTORY);
      when(event.getRawSlot()).thenReturn(60);
      when(event.getView()).thenReturn(view);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(54);

      Method method = PlayerListener.class.getDeclaredMethod("isUnsafeClick", InventoryClickEvent.class);
      method.setAccessible(true);

      assertTrue((Boolean)method.invoke(listener, event));
   }

   @Test
   void treatsDropAndOffhandSwapAsUnsafeClicks() throws Exception {
      PlayerListener listener = new PlayerListener(mock(ZaminShopPlugin.class));
      Method method = PlayerListener.class.getDeclaredMethod("isUnsafeClick", InventoryClickEvent.class);
      method.setAccessible(true);

      InventoryClickEvent drop = mock(InventoryClickEvent.class);
      when(drop.getClick()).thenReturn(ClickType.DROP);
      assertTrue((Boolean)method.invoke(listener, drop));

      InventoryClickEvent swap = mock(InventoryClickEvent.class);
      when(swap.getClick()).thenReturn(ClickType.SWAP_OFFHAND);
      assertTrue((Boolean)method.invoke(listener, swap));
   }

   @Test
   void fakeHolderInventoryWithMatchingTitleDoesNotDispatchAction() throws Exception {
      Settings.guiSecurityLogSuspiciousClicks = false;
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      ZaminInventoryHolder holder = mock(ZaminInventoryHolder.class);
      AtomicBoolean dispatched = new AtomicBoolean(false);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);
      when(player.getName()).thenReturn("Zamin");
      when(event.getWhoClicked()).thenReturn(player);
      when(event.getRawSlot()).thenReturn(4);
      when(event.getClick()).thenReturn(ClickType.LEFT);
      when(event.getAction()).thenReturn(InventoryAction.PICKUP_ALL);
      when(event.getSlotType()).thenReturn(InventoryType.SlotType.CONTAINER);
      when(event.getView()).thenReturn(view);
      when(event.getInventory()).thenReturn(topInventory);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(27);
      when(topInventory.getHolder()).thenReturn(holder);

      InventoryClickHandler handler = new InventoryClickHandler(plugin, null,
         (clickedPlayer, slot, click, data, session) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true));

      handler.handle(event);

      verify(event).setCancelled(true);
      assertFalse(dispatched.get());
   }

   @Test
   void staleMenuSessionIsExpiredBeforeActionDispatch() throws Exception {
      Settings.guiSecurityLogSuspiciousClicks = false;
      Settings.guiSecurityCloseOnInvalidSession = false;
      Settings.guiSecurityStrictHolderValidation = false;
      Settings.guiSecurityStrictInventoryReferenceValidation = false;
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      MenuSession session = new MenuSession(player, playerData, MenuSession.MenuType.MAIN, null);
      session.registerAction(4, "open:shop");
      playerData.setOpenMenu(session);
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      AtomicBoolean dispatched = new AtomicBoolean(false);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(plugin.getMenuRuntimeGeneration()).thenReturn(0L);
      when(plugin.getConfigSnapshotVersion()).thenReturn(session.getConfigSnapshotVersion() + 1L);
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);
      when(player.getName()).thenReturn("Zamin");
      when(event.getWhoClicked()).thenReturn(player);
      when(event.getRawSlot()).thenReturn(4);
      when(event.getClick()).thenReturn(ClickType.LEFT);
      when(event.getAction()).thenReturn(InventoryAction.PICKUP_ALL);
      when(event.getSlotType()).thenReturn(InventoryType.SlotType.CONTAINER);
      when(event.getView()).thenReturn(view);
      when(event.getInventory()).thenReturn(topInventory);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(27);

      InventoryClickHandler handler = new InventoryClickHandler(plugin, null,
         (clickedPlayer, slot, click, data, activeSession) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true));

      handler.handle(event);

      verify(event).setCancelled(true);
      verify(player, never()).closeInventory();
      assertFalse(dispatched.get());
      assertTrue(session.isClosed());
      assertNull(playerData.getOpenMenu());
   }

   @Test
   void staleMenuGenerationIsExpiredBeforeActionDispatch() throws Exception {
      Settings.guiSecurityLogSuspiciousClicks = false;
      Settings.guiSecurityCloseOnInvalidSession = false;
      Settings.guiSecurityStrictHolderValidation = false;
      Settings.guiSecurityStrictInventoryReferenceValidation = false;
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      MenuSession session = new MenuSession(player, playerData, MenuSession.MenuType.MAIN, null);
      session.registerAction(4, "open:shop");
      playerData.setOpenMenu(session);
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      AtomicBoolean dispatched = new AtomicBoolean(false);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(plugin.getMenuRuntimeGeneration()).thenReturn(session.getMenuRuntimeGeneration() + 1L);
      when(plugin.getConfigSnapshotVersion()).thenReturn(session.getConfigSnapshotVersion());
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);
      when(player.getName()).thenReturn("Zamin");
      when(event.getWhoClicked()).thenReturn(player);
      when(event.getRawSlot()).thenReturn(4);
      when(event.getClick()).thenReturn(ClickType.LEFT);
      when(event.getAction()).thenReturn(InventoryAction.PICKUP_ALL);
      when(event.getSlotType()).thenReturn(InventoryType.SlotType.CONTAINER);
      when(event.getView()).thenReturn(view);
      when(event.getInventory()).thenReturn(topInventory);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(27);

      InventoryClickHandler handler = new InventoryClickHandler(plugin, null,
         (clickedPlayer, slot, click, data, activeSession) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true));

      handler.handle(event);

      verify(event).setCancelled(true);
      verify(player, never()).closeInventory();
      assertFalse(dispatched.get());
      assertTrue(session.isClosed());
      assertNull(playerData.getOpenMenu());
   }

   @Test
   void unsafeGuiClickPublishesCancelledClickWebhook() throws Exception {
      Settings.guiSecurityLogSuspiciousClicks = false;
      Settings.guiSecurityCloseOnInvalidSession = false;
      Settings.guiSecurityStrictHolderValidation = false;
      Settings.guiSecurityStrictInventoryReferenceValidation = false;
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      PlayerManager playerManager = mock(PlayerManager.class);
      ShopWebhookService webhookService = mock(ShopWebhookService.class);
      org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
      UUID playerId = UUID.randomUUID();
      PlayerData playerData = new PlayerData(playerId, "Zamin", null);
      MenuSession session = new MenuSession(player, playerData, MenuSession.MenuType.MAIN, null);
      session.registerAction(4, "open:shop");
      playerData.setOpenMenu(session);
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      AtomicBoolean dispatched = new AtomicBoolean(false);

      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(plugin.getShopWebhookService()).thenReturn(webhookService);
      when(plugin.getMenuRuntimeGeneration()).thenReturn(0L);
      when(plugin.getConfigSnapshotVersion()).thenReturn(session.getConfigSnapshotVersion());
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(player.getUniqueId()).thenReturn(playerId);
      when(player.getName()).thenReturn("Zamin");
      when(event.getWhoClicked()).thenReturn(player);
      when(event.getRawSlot()).thenReturn(4);
      when(event.getClick()).thenReturn(ClickType.DROP);
      when(event.getAction()).thenReturn(InventoryAction.DROP_ONE_SLOT);
      when(event.getSlotType()).thenReturn(InventoryType.SlotType.CONTAINER);
      when(event.getView()).thenReturn(view);
      when(event.getInventory()).thenReturn(topInventory);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(27);

      InventoryClickHandler handler = new InventoryClickHandler(plugin, null,
         (clickedPlayer, slot, click, data, activeSession) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true),
         (clickedPlayer, data, item, stack) -> dispatched.set(true));

      handler.handle(event);

      verify(event).setCancelled(true);
      verify(webhookService).publish(argThat((ShopWebhookEvent webhookEvent) ->
         "shop".equals(webhookEvent.getModule())
            && "cancelled-click".equals(webhookEvent.getEventType())
            && "unsafe-click".equals(webhookEvent.getPlaceholders().get("reason"))
            && "DROP".equals(webhookEvent.getPlaceholders().get("click"))
      ));
      assertFalse(dispatched.get());
   }
}

