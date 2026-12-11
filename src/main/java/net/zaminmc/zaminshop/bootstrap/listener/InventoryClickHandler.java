package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.webhook.ShopWebhookEvent;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.exception.shop.ShopsNotLoadedException;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.ItemStack;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.LinkedHashMap;

final class InventoryClickHandler {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final MenuClickDispatcher menuClickDispatcher;
   private final ShopItemClickHandler buyClickHandler;
   private final ShopItemClickHandler sellClickHandler;
   private final Map<UUID, Long> lastSuspiciousLog = new ConcurrentHashMap<UUID, Long>();

   InventoryClickHandler(ZaminShopPlugin plugin, PlatformScheduler scheduler, MenuClickDispatcher menuClickDispatcher, ShopItemClickHandler buyClickHandler, ShopItemClickHandler sellClickHandler) {
      this.plugin = plugin;
      this.scheduler = scheduler;
      this.menuClickDispatcher = menuClickDispatcher;
      this.buyClickHandler = buyClickHandler;
      this.sellClickHandler = sellClickHandler;
   }

   void handle(InventoryClickEvent event) {
      if (this.plugin.getMenuInputService() != null && this.plugin.getMenuInputService().handleInventoryClick(event)) {
         return;
      }

      Player player = (Player)event.getWhoClicked();
      int rawSlot = event.getRawSlot();
      ClickType clickType = event.getClick();
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      if (topInventory == null) {
         event.setCancelled(true);
         return;
      }

      int topInventorySize = topInventory.getSize();
      if (this.plugin.getGuiOwnedItemService() != null) {
         if (this.plugin.getGuiOwnedItemService().sanitizeCursor(player)) {
            event.setCancelled(true);
            player.updateInventory();
            return;
         }

         if (rawSlot >= topInventorySize && this.plugin.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(event.getCurrentItem())) {
            event.setCurrentItem(null);
            event.setCancelled(true);
            player.updateInventory();
            return;
         }
      }

      if (this.plugin.getSellGuiManager() != null && this.plugin.getSellGuiManager().isSellGui(topInventory)) {
         this.plugin.getSellGuiManager().handleClick(event);
         return;
      }
      if (event.getInventory().getHolder() instanceof ZaminInventoryHolder) {
         event.setCancelled(true);
      }

      if (event.getSlotType() == SlotType.OUTSIDE || !this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return;
      }

      PlayerData playerData;
      try {
         playerData = this.plugin.getPlayerManager().getPlayerData(player);
      } catch (PlayerDataNotLoadedException exception) {
         return;
      }

      if (!playerData.hasOpenMenu()) {
         if (topInventory.getHolder() instanceof ZaminInventoryHolder) {
            this.suspicious(player, "holder-backed inventory has no active menu session");
         }
         return;
      }

      if (playerData.getLastGuiClick() != 0L && System.currentTimeMillis() - playerData.getLastGuiClick() < Settings.guiClickCooldown) {
         event.setCancelled(true);
         return;
      }

      event.setCancelled(true);
      playerData.setLastGuiClick(System.currentTimeMillis());
      MenuSession session = playerData.getOpenMenu();
      if (!this.isSafeGuiClick(event, player, playerData, session, rawSlot, topInventorySize)) {
         return;
      }

      if (rawSlot >= topInventorySize) {
         this.handleMenuInventoryShortcut(event, player, clickType, playerData, session);
         return;
      }

      this.menuClickDispatcher.dispatch(player, rawSlot, clickType, playerData, session);
   }

   private boolean handleMenuInventoryShortcut(InventoryClickEvent event, Player player, ClickType clickType, PlayerData playerData, MenuSession session) {
      if (!Settings.enableInventoryClickShortcuts) {
         return false;
      }
      if (!this.isInventoryShortcutEnabledFor(session)) {
         return false;
      }
      if (clickType != ClickType.LEFT && clickType != ClickType.RIGHT) {
         return false;
      }

      ItemStack clickedItem = event.getCurrentItem();
      if (clickedItem == null || clickedItem.getType() == Material.AIR) {
         return false;
      }

      ShopManager.ShopAction action = clickType == ClickType.LEFT ? ShopManager.ShopAction.BUY : ShopManager.ShopAction.SELL;
      ShopItem shopItem = session != null && session.getShop() != null ? this.findShortcutShopItem(player, session.getShop(), clickedItem, action) : this.findGlobalShortcutShopItem(player, clickedItem, action);
      if (shopItem == null) {
         return false;
      }

      ItemStack displayItem = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (clickType == ClickType.LEFT) {
         this.buyClickHandler.click(player, playerData, shopItem, displayItem);
      } else {
         this.sellClickHandler.click(player, playerData, shopItem, displayItem);
      }

      return true;
   }

   private boolean isSafeGuiClick(InventoryClickEvent event, Player player, PlayerData playerData, MenuSession session, int rawSlot, int topInventorySize) {
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      String staleMessage = this.plugin.getLanguageManager() == null
         ? "This menu changed. Please reopen it."
         : this.plugin.getLanguageManager().get("input.stale");
      if (session == null || session.isClosed()) {
         return false;
      }
      if (!session.isMenuRuntimeValid(this.plugin.getMenuRuntimeGeneration())) {
         this.suspicious(player, "stale menu generation " + session.getSessionId());
         this.publishCancelledClick(player, event, session, "stale-menu-generation");
         this.expireSession(player, playerData, session, staleMessage);
         return false;
      }
      if (!session.isSnapshotValid(this.plugin.getConfigSnapshotVersion())) {
         this.suspicious(player, "stale menu snapshot " + session.getSessionId());
         this.publishCancelledClick(player, event, session, "stale-menu-snapshot");
         this.expireSession(player, playerData, session, staleMessage);
         return false;
      }
      if (Settings.guiSecurityStrictInventoryReferenceValidation && !session.matchesTopInventory(topInventory)) {
         this.suspicious(player, "top inventory did not match session " + session.getSessionId());
         this.publishCancelledClick(player, event, session, "inventory-reference-mismatch");
         this.expireSession(player, playerData, session, staleMessage);
         return false;
      }
      if (Settings.guiSecurityStrictHolderValidation) {
         if (!(topInventory.getHolder() instanceof ZaminInventoryHolder)
            || !((ZaminInventoryHolder)topInventory.getHolder()).matchesSession(player.getUniqueId(), session.getSessionId())) {
            this.suspicious(player, "inventory holder did not match session " + session.getSessionId());
            this.publishCancelledClick(player, event, session, "inventory-holder-mismatch");
            this.expireSession(player, playerData, session, staleMessage);
            return false;
         }
      }
      if (isUnsafeClick(event)) {
         this.suspicious(player, "blocked unsafe click " + event.getClick() + "/" + event.getAction());
         this.publishCancelledClick(player, event, session, "unsafe-click");
         return false;
      }
      boolean validSlot = rawSlot >= topInventorySize || session.hasAction(rawSlot);
      if (!validSlot) {
         this.suspicious(player, "top slot " + rawSlot + " has no registered action");
         this.publishCancelledClick(player, event, session, "untracked-top-slot");
      }
      return validSlot;
   }

   static boolean isUnsafeClick(InventoryClickEvent event) {
      ClickType clickType = event.getClick();
      if (clickType == ClickType.DOUBLE_CLICK
            || clickType == ClickType.NUMBER_KEY
            || clickType == ClickType.CREATIVE
            || clickType == ClickType.DROP
            || clickType == ClickType.CONTROL_DROP
            || clickType == ClickType.UNKNOWN
            || "SWAP_OFFHAND".equalsIgnoreCase(clickType.name())) {
         return true;
      }

      InventoryAction action = event.getAction();
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      int topSize = topInventory == null ? 0 : topInventory.getSize();
      if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY && (clickType == ClickType.SHIFT_LEFT || clickType == ClickType.SHIFT_RIGHT) && event.getRawSlot() >= 0 && event.getRawSlot() < topSize) {
         return false;
      }

      return action == InventoryAction.COLLECT_TO_CURSOR || action == InventoryAction.HOTBAR_SWAP || action == InventoryAction.HOTBAR_MOVE_AND_READD || action == InventoryAction.MOVE_TO_OTHER_INVENTORY || action == InventoryAction.UNKNOWN;
   }

   private void expireSession(Player player, PlayerData playerData, MenuSession session, String message) {
      session.markClosed();
      playerData.resetOpenMenu();
      if (!Settings.guiSecurityCloseOnInvalidSession) {
         return;
      }
         this.scheduler.runAtEntityLater(player, ignored -> {
            player.closeInventory();
            if (message != null && !message.isEmpty()) {
               player.sendMessage(ChatUtils.fixColors(message));
            }
         }, 1L);
      }

   private void suspicious(Player player, String reason) {
      if (!Settings.debug) {
         return;
      }

      long now = System.currentTimeMillis();
      Long previous = this.lastSuspiciousLog.put(player.getUniqueId(), now);
      if (previous != null && now - previous < 5000L) {
         return;
      }
      this.plugin.debug("GUI security | " + player.getName() + " | " + reason);
   }

   private void publishCancelledClick(Player player, InventoryClickEvent event, MenuSession session, String reason) {
      if (this.plugin.getShopWebhookService() == null) {
         return;
      }

      Map<String, String> values = new LinkedHashMap<String, String>();
      values.put("player", player == null ? "unknown" : player.getName());
      values.put("click", event == null || event.getClick() == null ? "unknown" : event.getClick().name());
      values.put("action", event == null || event.getAction() == null ? "unknown" : event.getAction().name());
      values.put("menu", session == null || session.getMenuId() == null ? "unknown" : session.getMenuId());
      values.put("reason", reason == null ? "unknown" : reason);
      this.plugin.getShopWebhookService().publish(new ShopWebhookEvent("shop", "cancelled-click", values));
   }

   private boolean isInventoryShortcutEnabledFor(MenuSession session) {
      if (session == null) {
         return false;
      }

      switch (session.getType()) {
         case MAIN:
            return Settings.enableInventoryClickShortcutsInMainMenu;
         case SHOP:
            return Settings.enableInventoryClickShortcutsInShopMenu;
         case AMOUNT_SELECTION:
            return Settings.enableInventoryClickShortcutsInAmountSelector;
         case AMOUNT_SELECTION_BULK_BUY:
            return Settings.enableInventoryClickShortcutsInBulkBuyMenu;
         case AMOUNT_SELECTION_BULK_SELL:
            return Settings.enableInventoryClickShortcutsInBulkSellMenu;
         case SEARCH_RESULTS:
         case FAVORITES:
         case RECENT_TRANSACTIONS:
            return false;
         default:
            return false;
      }
   }

   private ShopItem findShortcutShopItem(Player player, Shop shop, ItemStack itemStack, ShopManager.ShopAction action) {
      for(ShopItem shopItem : shop.findShopItems(player, itemStack, action == ShopManager.ShopAction.SELL)) {
         if (shopItem.getType() != ShopItemType.ITEM) {
            continue;
         }
         if (action == ShopManager.ShopAction.BUY && shopItem.getBuyPrice(player) >= 0.0D) {
            return shopItem;
         }
         if (action == ShopManager.ShopAction.SELL && shopItem.getSellPrice(player) >= 0.0D) {
            return shopItem;
         }
      }

      return null;
   }

   private ShopItem findGlobalShortcutShopItem(Player player, ItemStack itemStack, ShopManager.ShopAction action) {
      ShopItem bestMatch = null;

      try {
         for(Shop shop : this.plugin.getShopManager().getShops()) {
            if (!shop.hasAccess(player)) {
               continue;
            }

            ShopItem candidate = this.findShortcutShopItem(player, shop, itemStack, action);
            if (candidate != null && (bestMatch == null || this.isBetterShortcutCandidate(player, candidate, bestMatch, action))) {
               bestMatch = candidate;
            }
         }
      } catch (ShopsNotLoadedException exception) {
         return null;
      }

      return bestMatch;
   }

   private boolean isBetterShortcutCandidate(Player player, ShopItem candidate, ShopItem currentBest, ShopManager.ShopAction action) {
      if (action == ShopManager.ShopAction.SELL) {
         return candidate.getSellPrice(player) > currentBest.getSellPrice(player);
      }
      return candidate.getBuyPrice(player) < currentBest.getBuyPrice(player);
   }

   interface MenuClickDispatcher {
      void dispatch(Player player, int rawSlot, ClickType clickType, PlayerData playerData, MenuSession session);
   }

   interface ShopItemClickHandler {
      void click(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack);
   }
}

