package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.common.support.BInventoryHolder;
import com.zamin.zaminshop.event.ShopPostTransactionEvent;
import com.zamin.zaminshop.event.ShopPreTransactionEvent;
import com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.zamin.zaminshop.gui.click.GuiClickAction;
import com.zamin.zaminshop.gui.menu.BulkAmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.AmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.ConfiguredListMenu;
import com.zamin.zaminshop.gui.menu.CustomMenuSession;
import com.zamin.zaminshop.gui.menu.FavoritesSession;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.RecentTransactionsSession;
import com.zamin.zaminshop.gui.menu.SearchResultsSession;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.gui.menu.ShopDirectorySession;
import com.zamin.zaminshop.gui.menu.ZMenuActionParser;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.sound.ResolvedSound;
import com.zamin.zaminshop.platform.sound.SoundResolver;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.service.risk.RiskFinding;
import com.zamin.zaminshop.feature.shop.ShopDirectoryEntry;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemPermission;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.feature.shop.item.ShopLink;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.InventoryViewAccess;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Locale;

public class PlayerListener implements Listener {
   private ZaminShopPlugin main;
   private PlatformScheduler scheduler;
   private PlayerConnectionHandler connectionHandler;
   private InventoryClickHandler inventoryClickHandler;
   private AmountMenuClickHandler amountMenuClickHandler;
   private ConfiguredMenuActionHandler configuredMenuActionHandler;
   private InventoryCloseHandler inventoryCloseHandler;
   private InventoryDragHandler inventoryDragHandler;
   private GuiOwnedItemEventHandler guiOwnedItemEventHandler;

   public PlayerListener(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
      this.connectionHandler = new PlayerConnectionHandler(plugin, this.scheduler, this::sanitizeEscapedGuiItems);
      this.inventoryClickHandler = new InventoryClickHandler(plugin, this.scheduler, this::dispatchMenuClick, this::clickBuyItem, this::clickSellItem);
      this.configuredMenuActionHandler = new ConfiguredMenuActionHandler(plugin, this.scheduler);
      this.amountMenuClickHandler = new AmountMenuClickHandler(plugin, this.configuredMenuActionHandler::handle, this::clickBuyItem, this::clickSellItem);
      this.inventoryCloseHandler = new InventoryCloseHandler(plugin, this::sanitizeEscapedGuiItems, this.configuredMenuActionHandler::executeCloseActions);
      this.inventoryDragHandler = new InventoryDragHandler(plugin);
      this.guiOwnedItemEventHandler = new GuiOwnedItemEventHandler(plugin);
   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      this.connectionHandler.handleJoin(event.getPlayer());
   }

   @EventHandler
   public void onPlayerQuit(PlayerQuitEvent event) {
      this.connectionHandler.handleQuit(event.getPlayer());
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onPlayerDropItem(PlayerDropItemEvent event) {
      this.guiOwnedItemEventHandler.handleDrop(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onPlayerPickupItem(PlayerPickupItemEvent event) {
      this.guiOwnedItemEventHandler.handlePickup(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onPlayerInteract(PlayerInteractEvent event) {
      this.guiOwnedItemEventHandler.handleInteract(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onInventoryClose(InventoryCloseEvent event) {
      this.inventoryCloseHandler.handle(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onInventoryDrag(InventoryDragEvent event) {
      this.inventoryDragHandler.handle(event);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onInventoryClick(InventoryClickEvent event) {
      this.inventoryClickHandler.handle(event);
   }

   private void dispatchMenuClick(Player player, int rawSlot, ClickType clickType, PlayerData playerData, MenuSession session) {
      switch (session.getType()) {
         case AMOUNT_SELECTION:
            this.amountMenuClickHandler.clickAmountSelector(player, rawSlot, clickType, playerData, session);
            break;
         case AMOUNT_SELECTION_BULK_BUY:
            this.amountMenuClickHandler.clickBulkBuy(player, rawSlot, clickType, playerData, session);
            break;
         case AMOUNT_SELECTION_BULK_SELL:
            this.amountMenuClickHandler.clickBulkSell(player, rawSlot, clickType, playerData, session);
            break;
         case SHOP:
            this.clickShopMenu(player, rawSlot, clickType, playerData, session);
            break;
         case SEARCH_RESULTS:
            this.clickSearchResultsMenu(player, rawSlot, clickType, playerData, session);
            break;
         case FAVORITES:
            this.clickFavoritesMenu(player, rawSlot, clickType, playerData, session);
            break;
         case RECENT_TRANSACTIONS:
            this.clickRecentTransactionsMenu(player, rawSlot, clickType, playerData, session);
            break;
         case CUSTOM:
            this.clickCustomMenu(player, rawSlot, clickType, playerData, session);
            break;
         default:
            this.clickMainGui(player, rawSlot, playerData, session, clickType);
      }
   }

   private boolean isUnsafeClick(InventoryClickEvent event) {
      return InventoryClickHandler.isUnsafeClick(event);
   }

   private void clickShopMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      ShopMenuSession shopSession = (ShopMenuSession)menuSession;
      Shop shop = shopSession.getShop();
      int currentPage = shopSession.getCurrentPage();
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(player);
      if (topInventory != null && slot < topInventory.getSize()) {
         if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, menuSession, shopSession.getContextShopItem(slot))) {
            return;
         }

         String actionId = shopSession.getActionId(slot);
         if ("back".equals(actionId)) {
            this.main.getShopManager().openShopDirectory(player, playerData.canBypassShopAccessForCurrentMenu());
            return;
         }

         if ("previous-page".equals(actionId) && currentPage > 1) {
            this.main.getSoundManager().playSound(player, SoundAction.SHOP_SWITCH_PAGE);
            shopSession.setCurrentPage(currentPage - 1);
            InventoryUtils.openInventory(player, playerData, this.main.getShopManager().renderShopInventory(player, shopSession), menuSession);
            return;
         }

         if ("next-page".equals(actionId) && currentPage < shop.getPages()) {
            this.main.getSoundManager().playSound(player, SoundAction.SHOP_SWITCH_PAGE);
            shopSession.setCurrentPage(currentPage + 1);
            InventoryUtils.openInventory(player, playerData, this.main.getShopManager().renderShopInventory(player, shopSession), menuSession);
            return;
         }

         ShopItem shopItem = shopSession.getContextShopItem(slot);
         if (shopItem != null && shop.hasAccessToItem(player, shopItem, true)) {
            if (this.handleFavoriteToggle(player, clickType, shopItem)) {
               return;
            }

            this.main.getSoundManager().playSound(player, SoundAction.SHOP_SELECT_ITEM);

            for(String playerCommand : shopItem.getCommandsOnClick()) {
               this.scheduler.runAtEntity(player, (task) -> Bukkit.dispatchCommand(player, playerCommand.replace("%PLAYER%", player.getName())));
            }

            for(String consoleCommand : shopItem.getCommandsOnClickConsole()) {
               this.scheduler.runNextTick((task) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), consoleCommand.replace("%PLAYER%", player.getName())));
            }

            if (shopItem.getType() == ShopItemType.SHOP_LINK) {
               ShopLink shopLink = shopItem.getShopLink();
               this.main.getShopManager().openShopMenu(player, shopLink.getShopId(), shopSession.getShopPackId(), shopLink.getPage(), true, shopSession);
            } else if (shopItem.isCloseGuiOnClick()) {
               this.main.getShopManager().closeGui(player);
            } else if (shopItem.getType() != ShopItemType.SPECIAL) {
               ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
               this.handleShopItemClick(player, clickType, playerData, shopSession, shopItem, itemStack);
            }
         }
      }
   }

   private void clickMainGui(Player player, int slot, PlayerData playerData, MenuSession session, ClickType clickType) {
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, null)) {
         return;
      }

      if (this.main.getShopManager().getDirectoryEntryBySlot(slot) != null) {
         ShopDirectoryEntry directoryEntry = this.main.getShopManager().getDirectoryEntryBySlot(slot);
         if (directoryEntry.isCloseGuiOnClick()) {
            this.main.getShopManager().closeGui(player);
         } else {
            if (directoryEntry.getType() == ShopManager.DirectoryEntryType.SHOP) {
               String shopId = directoryEntry.getShopId();
               if (PermissionManager.hasPermission(player, "zaminshop.shops." + shopId)) {
                  directoryEntry.executeAllCommands(player);
               }

               this.main.getShopManager().openShopMenu(player, shopId, this.main.getShopManager().getDefaultShopPackId(), 1, true, session);
            } else if (directoryEntry.getType() == ShopManager.DirectoryEntryType.DUMMY) {
               directoryEntry.executeAllCommands(player);
            }

         }
      }
   }

   private void clickSearchResultsMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      SearchResultsSession session = (SearchResultsSession)menuSession;
      ShopItem shopItem = session.getResult(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, shopItem)) {
         return;
      }

      if (shopItem == null) {
         return;
      }

      if (this.handleFavoriteToggle(player, clickType, shopItem)) {
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (clickType == ClickType.LEFT) {
         switch (shopItem.getType()) {
            case ITEM:
               this.clickBuyItem(player, playerData, shopItem, itemStack);
               break;
            case PERMISSION:
               this.main.getShopManager().handlePermissionBuy(player, (ShopMenuSession)null, shopItem);
               break;
            case ENCHANTMENT:
               this.clickBuyEnchantment(player, shopItem);
               break;
            case COMMAND:
               this.clickBuyCommand(player, playerData, shopItem, itemStack);
               break;
            default:
               break;
         }
      } else if (clickType == ClickType.RIGHT && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
      }
   }

   private void clickRecentTransactionsMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      RecentTransactionsSession session = (RecentTransactionsSession)menuSession;
      ShopItem configuredItem = session.getItem(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, configuredItem)) {
         return;
      }

      ShopItem shopItem = configuredItem;
      if (shopItem == null) {
         return;
      }

      if (this.handleFavoriteToggle(player, clickType, shopItem)) {
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (session.getAction(slot) == com.zamin.zaminshop.service.recent.RecentTransactionAction.SELL && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
      } else {
         switch (shopItem.getType()) {
            case ITEM:
               if (clickType == ClickType.RIGHT) {
                  this.clickSellItem(player, playerData, shopItem, itemStack);
               } else {
                  this.clickBuyItem(player, playerData, shopItem, itemStack);
               }
               break;
            case PERMISSION:
               this.main.getShopManager().handlePermissionBuy(player, (ShopMenuSession)null, shopItem);
               break;
            case ENCHANTMENT:
               this.clickBuyEnchantment(player, shopItem);
               break;
            case COMMAND:
               this.clickBuyCommand(player, playerData, shopItem, itemStack);
               break;
            default:
               break;
         }
      }
   }

   private void clickFavoritesMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      FavoritesSession session = (FavoritesSession)menuSession;
      ShopItem configuredItem = session.getItem(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, configuredItem)) {
         return;
      }

      ShopItem shopItem = configuredItem;
      if (shopItem == null) {
         return;
      }

      if (clickType == ClickType.SHIFT_LEFT || clickType == ClickType.SHIFT_RIGHT) {
         if (this.main.getFavoriteService().remove(player, shopItem)) {
            player.sendMessage(Lang.MSG_FAVORITE_REMOVED.toMsg().replace("%item%", ItemUtils.formatItemName(shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder(), player)));
         }

         this.main.getShopManager().openFavorites(player);
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if (clickType == ClickType.RIGHT && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
      } else {
         switch (shopItem.getType()) {
            case ITEM:
               this.clickBuyItem(player, playerData, shopItem, itemStack);
               break;
            case PERMISSION:
               this.main.getShopManager().handlePermissionBuy(player, (ShopMenuSession)null, shopItem);
               break;
            case ENCHANTMENT:
               this.clickBuyEnchantment(player, shopItem);
               break;
            case COMMAND:
               this.clickBuyCommand(player, playerData, shopItem, itemStack);
               break;
            default:
               break;
         }
      }
   }

   private void clickCustomMenu(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession session) {
      ShopItem shopItem = session.getContextShopItem(slot);
      if (this.configuredMenuActionHandler.handle(player, slot, clickType, playerData, session, shopItem)) {
         return;
      }

      if (shopItem == null) {
         return;
      }

      String actionId = session.getActionId(slot);
      String dynamicType = session.getContextDynamicType(slot);
      if ((actionId != null && actionId.startsWith("favorite-item:") || "FAVORITES".equalsIgnoreCase(dynamicType)) && (clickType == ClickType.SHIFT_LEFT || clickType == ClickType.SHIFT_RIGHT)) {
         if (this.main.getFavoriteService().remove(player, shopItem)) {
            player.sendMessage(Lang.MSG_FAVORITE_REMOVED.toMsg().replace("%item%", ItemUtils.formatItemName(shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder(), player)));
         }

         this.configuredMenuActionHandler.reopenCurrentList(player, session);
         return;
      }

      if (this.handleFavoriteToggle(player, clickType, shopItem)) {
         return;
      }

      ItemStack itemStack = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      if ((actionId != null && actionId.startsWith("recent-item:") || "RECENT".equalsIgnoreCase(dynamicType)) && session.getContextRecentAction(slot) == RecentTransactionAction.SELL && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
         return;
      }

      if (clickType == ClickType.RIGHT && shopItem.getType() == ShopItemType.ITEM) {
         this.clickSellItem(player, playerData, shopItem, itemStack);
         return;
      }

      switch (shopItem.getType()) {
         case ITEM:
            this.clickBuyItem(player, playerData, shopItem, itemStack);
            break;
         case PERMISSION:
            this.main.getShopManager().handlePermissionBuy(player, (ShopMenuSession)null, shopItem);
            break;
         case ENCHANTMENT:
            this.clickBuyEnchantment(player, shopItem);
            break;
         case COMMAND:
            this.clickBuyCommand(player, playerData, shopItem, itemStack);
            break;
         default:
            break;
      }
   }

   private boolean handleFavoriteToggle(Player player, ClickType clickType, ShopItem shopItem) {
      if (clickType != ClickType.MIDDLE || shopItem == null || !PermissionManager.hasPermission(player, "zaminshop.player.favorite") || !this.main.getShopManager().isSearchableItemType(shopItem)) {
         return false;
      } else {
         boolean added = this.main.getFavoriteService().toggle(player, shopItem);
         String itemName = ItemUtils.formatItemName(shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder(), player);
         player.sendMessage((added ? Lang.MSG_FAVORITE_ADDED : Lang.MSG_FAVORITE_REMOVED).toMsg().replace("%item%", itemName));
         return true;
      }
   }

   private void sanitizeEscapedGuiItems(Player player) {
      if (player != null && this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().sanitizePlayerInventory(player);
      }
   }

   private void handleShopItemClick(Player player, ClickType clickType, PlayerData playerData, ShopMenuSession session, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      GuiClickAction action = null;
      if (shop.getGuiClickActions().hasClickType(clickType)) {
         action = shop.getGuiClickActions().getGuiClickAction(clickType);
      } else if (Settings.clickActions.hasClickType(clickType)) {
         action = Settings.clickActions.getGuiClickAction(clickType);
      }

      if (action != null) {
         if (action == GuiClickAction.BUY) {
            switch (shopItem.getType()) {
               case ITEM:
                  this.clickBuyItem(player, playerData, shopItem, itemStack);
                  break;
               case PERMISSION:
                  this.clickBuyPermission(player, session, shopItem);
                  break;
               case ENCHANTMENT:
                  this.clickBuyEnchantment(player, shopItem);
                  break;
               case COMMAND:
                  this.clickBuyCommand(player, playerData, shopItem, itemStack);
                  break;
               default:
                  break;
            }
         } else if (action == GuiClickAction.SELL && shopItem.getType() == ShopItemType.ITEM) {
            this.clickSellItem(player, playerData, shopItem, itemStack);
         } else if (action == GuiClickAction.SELL_ALL && shopItem.getType() == ShopItemType.ITEM) {
            if (!Settings.enableSellAll) {
               return;
            }

            if (shopItem.getSellPrice(player) <= (double)0.0F) {
               player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTSELL.toString());
               return;
            }

            this.clickSellAllItem(player, shopItem);
         }
      }
   }

   private void clickBuyItem(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      if (this.handleRiskBlockedItem(player, shopItem, ShopManager.ShopAction.BUY)) {
         return;
      } else if (this.shouldRequirePurchaseConfirmation(playerData, shopItem)) {
         if (this.main.getShopManager().openPurchaseConfirmation(player, playerData, shopItem, this.getConfiguredTransactionAmount(shopItem), ShopManager.ShopAction.BUY, playerData.getOpenMenu())) {
            return;
         }
      } else if (shopItem.getBuyPrice(player) <= (double)0.0F) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTBUY.toString());
      } else if (Settings.enableBuyGUI && shopItem.isEnableBuyGUI()) {
         if (Settings.openBulkGuiImmediately && Settings.enableBulkBuyGUI) {
            if (PermissionManager.hasPermission(player, "zaminshop.buymore")) {
               BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY, shop, ShopManager.ShopAction.BUY, shopItem, itemStack, Settings.amountSelectionGUISettingsBulkBuy);
               InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
            } else {
               player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_NOACCESS.toString());
            }
         } else {
            AmountSelectorMenu amountMenu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, ShopManager.ShopAction.BUY, shopItem, itemStack);
            InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
         }

      } else {
         this.main.getShopManager().handleItemBuy(player, shopItem, this.getConfiguredTransactionAmount(shopItem), true);
      }
   }

   private void clickSellItem(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      if (this.handleRiskBlockedItem(player, shopItem, ShopManager.ShopAction.SELL)) {
         return;
      } else if (shopItem.getSellPrice(player) <= (double)0.0F) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTSELL.toString());
      } else if (Settings.enableSellGUI && shopItem.isEnableSellGUI()) {
         if (Settings.openBulkGuiImmediately && Settings.enableBulkSellGUI) {
            if (PermissionManager.hasPermission(player, "zaminshop.sellmore")) {
               BulkAmountSelectorMenu bulkSellMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL, shop, ShopManager.ShopAction.SELL, shopItem, itemStack, Settings.amountSelectionGUISettingsBulkSell);
               InventoryUtils.openInventory(player, playerData, bulkSellMenu.getInventory(), bulkSellMenu);
            } else {
               player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_NOACCESS.toString());
            }
         } else {
            AmountSelectorMenu amountMenu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, ShopManager.ShopAction.SELL, shopItem, itemStack);
            InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
         }

      } else {
         this.main.getShopManager().handleItemSell(player, shopItem, this.getConfiguredTransactionAmount(shopItem), true, true);
      }
   }

   private void clickSellAllItem(Player player, ShopItem shopItem) {
      if (!this.handleRiskBlockedItem(player, shopItem, ShopManager.ShopAction.SELL)) {
         this.main.getShopManager().handleItemSellAll(player, shopItem, true);
      }
   }

   private boolean handleRiskBlockedItem(Player player, ShopItem shopItem, ShopManager.ShopAction action) {
      if (this.main.getRiskGuardService() == null || !this.main.getRiskGuardService().isItemBlocked(shopItem)) {
         return false;
      }

      RiskFinding finding = this.main.getRiskGuardService().getItemBlocker(shopItem);
      if (player.hasPermission("zaminshop.admin")) {
         String riskId = finding == null ? "unknown" : finding.getRiskId();
         player.sendMessage(Lang.MSG_RISK_BLOCKED_ITEM.toMsg().replace("%riskId%", riskId));
      } else if (action == ShopManager.ShopAction.SELL) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTSELL.toString());
      } else {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTBUY.toString());
      }

      return true;
   }

   private void clickBuyEnchantment(Player player, ShopItem shopItem) {
      this.main.getShopManager().handleEnchantmentBuy(player, shopItem);
   }

   private void clickBuyPermission(Player player, ShopMenuSession shopSession, ShopItem shopItem) {
      this.main.getShopManager().handlePermissionBuy(player, shopSession, shopItem);
   }

   private void clickBuyCommand(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack) {
      Shop shop = shopItem.getShop();
      if (this.shouldRequirePurchaseConfirmation(playerData, shopItem)) {
         if (this.main.getShopManager().openPurchaseConfirmation(player, playerData, shopItem, this.getConfiguredTransactionAmount(shopItem), ShopManager.ShopAction.BUY, playerData.getOpenMenu())) {
            return;
         }
      }

      if (Settings.enableBuyGUI && shopItem.isEnableBuyGUI()) {
         if (Settings.openBulkGuiImmediately && Settings.enableBulkBuyGUI) {
            if (PermissionManager.hasPermission(player, "zaminshop.buymore")) {
               BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY, shop, ShopManager.ShopAction.BUY, shopItem, itemStack, Settings.amountSelectionGUISettingsBulkBuy);
               InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
            } else {
               player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_NOACCESS.toString());
            }
         } else {
            AmountSelectorMenu amountMenu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, ShopManager.ShopAction.BUY, shopItem, itemStack);
            InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
         }

      } else {
         this.main.getShopManager().handleCommandBuy(player, shopItem, this.getConfiguredTransactionAmount(shopItem), true);
      }
   }

   private int getConfiguredTransactionAmount(ShopItem shopItem) {
      return Math.min(Math.max(1, shopItem.getOriginalStackSize()), shopItem.getMaxStackSize());
   }

   private boolean shouldRequirePurchaseConfirmation(PlayerData playerData, ShopItem shopItem) {
      return playerData != null
            && playerData.getPreferences() != null
            && playerData.getPreferences().isConfirmPurchases()
            && shopItem != null
            && (shopItem.getType() == ShopItemType.ITEM || shopItem.getType() == ShopItemType.COMMAND);
   }

}


