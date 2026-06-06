package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.menu.AmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.BulkAmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

final class AmountMenuClickHandler {
   private final ZaminShopPlugin plugin;
   private final ConfiguredActionHandler configuredActionHandler;
   private final ShopItemClickHandler buyClickHandler;
   private final ShopItemClickHandler sellClickHandler;

   AmountMenuClickHandler(ZaminShopPlugin plugin, ConfiguredActionHandler configuredActionHandler, ShopItemClickHandler buyClickHandler, ShopItemClickHandler sellClickHandler) {
      this.plugin = plugin;
      this.configuredActionHandler = configuredActionHandler;
      this.buyClickHandler = buyClickHandler;
      this.sellClickHandler = sellClickHandler;
   }

   void clickBulkSell(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      BulkAmountSelectorMenu bulkMenu = (BulkAmountSelectorMenu)menuSession;
      if (this.configuredActionHandler.handle(player, slot, clickType, playerData, menuSession, bulkMenu.getShopItem())) {
         return;
      }

      if (bulkMenu.getMenuSettings().getButton("cancel").getSlots().contains(slot)) {
         this.plugin.getSoundManager().playSound(player, SoundAction.CANCEL);
         if (Settings.openBulkGuiImmediately) {
            this.returnFromBulkMenu(player, bulkMenu);
            return;
         }

         this.sellClickHandler.click(player, playerData, bulkMenu.getShopItem(), bulkMenu.getItemStack());
         return;
      }

      GuiButton sellButton = bulkMenu.getMenuSettings().getButton(slot, "sell");
      if (sellButton == null) {
         return;
      }

      this.plugin.getShopManager().handleItemSell(player, bulkMenu.getShopItem(), sellButton.getItemQuantityValue(bulkMenu.getShopItem().getMaxStackSize()), true, true);
      if (!Settings.quickBuySell) {
         this.returnFromBulkMenu(player, bulkMenu);
      }
   }

   void clickBulkBuy(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      BulkAmountSelectorMenu bulkMenu = (BulkAmountSelectorMenu)menuSession;
      if (this.configuredActionHandler.handle(player, slot, clickType, playerData, menuSession, bulkMenu.getShopItem())) {
         return;
      }

      if (bulkMenu.getMenuSettings().getButton("cancel").getSlots().contains(slot)) {
         this.plugin.getSoundManager().playSound(player, SoundAction.CANCEL);
         if (Settings.openBulkGuiImmediately) {
            this.returnFromBulkMenu(player, bulkMenu);
            return;
         }

         this.buyClickHandler.click(player, playerData, bulkMenu.getShopItem(), bulkMenu.getItemStack());
         return;
      }

      GuiButton buyButton = bulkMenu.getMenuSettings().getButton(slot, "buy");
      if (buyButton == null) {
         return;
      }

      int selectedAmount = buyButton.getItemQuantityValue(bulkMenu.getShopItem().getMaxStackSize());
      if (this.shouldRequirePurchaseConfirmation(playerData, bulkMenu.getShopItem()) && this.plugin.getShopManager().openPurchaseConfirmation(player, playerData, bulkMenu.getShopItem(), selectedAmount, ShopManager.ShopAction.BUY, bulkMenu)) {
         return;
      }

      if (bulkMenu.getShopItem().getType().equals(ShopItemType.COMMAND)) {
         this.plugin.getShopManager().handleCommandBuy(player, bulkMenu.getShopItem(), selectedAmount, true);
      } else {
         this.plugin.getShopManager().handleItemBuy(player, bulkMenu.getShopItem(), selectedAmount, true);
      }

      if (!Settings.quickBuySell) {
         this.returnFromBulkMenu(player, bulkMenu);
      }
   }

   void clickAmountSelector(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      AmountSelectorMenu amountMenu = (AmountSelectorMenu)menuSession;
      if (this.configuredActionHandler.handle(player, slot, clickType, playerData, menuSession, amountMenu.getShopItem())) {
         return;
      }

      Inventory inventory = amountMenu.getInventory();
      if (slot >= inventory.getSize()) {
         return;
      }
      if (Settings.enableAmountSelectionFix && playerData.getLastAmountMenuClick() != 0L && System.currentTimeMillis() - playerData.getLastAmountMenuClick() <= 100L) {
         return;
      }

      ItemStack visibleItem = inventory.getItem(slot);
      ItemStack configuredCustomItem = Settings.amountSelectionGUISettings.getCustomItemsBySlot().get(slot);
      if (visibleItem != null && configuredCustomItem != null && ItemUtils.compareItemStacks(visibleItem, configuredCustomItem, true, true, true, false, true)) {
         return;
      }

      String actionId = amountMenu.getActionId(slot);
      if (actionId == null || actionId.startsWith("configured:")) {
         return;
      }

      int maxStackSize = amountMenu.getShopItem().getMaxStackSize();
      if (actionId.equals("set1")) {
         amountMenu.setItemAmount(playerData, 1);
      } else if (actionId.equals("remove10")) {
         if (amountMenu.getItemAmount() - 10 >= 1) {
            amountMenu.setItemAmount(playerData, amountMenu.getItemAmount() - 10);
         }
      } else if (actionId.equals("remove1")) {
         if (amountMenu.getItemAmount() - 1 >= 1) {
            amountMenu.setItemAmount(playerData, amountMenu.getItemAmount() - 1);
         }
      } else if (actionId.equals("add1")) {
         if (amountMenu.getItemAmount() + 1 <= maxStackSize) {
            amountMenu.setItemAmount(playerData, amountMenu.getItemAmount() + 1);
         }
      } else if (actionId.equals("add10")) {
         if (amountMenu.getItemAmount() + 10 <= maxStackSize) {
            amountMenu.setItemAmount(playerData, amountMenu.getItemAmount() + 10);
         }
      } else if (actionId.equals("set64") || actionId.equals("set16")) {
         amountMenu.setItemAmount(playerData, maxStackSize);
      } else if (actionId.equals("confirm")) {
         this.confirmAmountSelection(player, amountMenu);
      } else if (actionId.equals("sellAll")) {
         this.sellAllFromAmountMenu(player, amountMenu);
      } else if (actionId.equals("cancel")) {
         this.plugin.getSoundManager().playSound(player, SoundAction.CANCEL);
         this.returnFromAmountMenu(player, amountMenu);
      } else if (actionId.equals("buyMore") && Settings.enableBulkBuyGUI && amountMenu.getActionType() == ShopManager.ShopAction.BUY && amountMenu.getShopItem().isEnableBuyMoreGUI()) {
         this.openBulkBuyMenu(player, playerData, amountMenu);
      } else if (actionId.equals("sellMore") && Settings.enableBulkSellGUI && amountMenu.getActionType() == ShopManager.ShopAction.SELL && amountMenu.getShopItem().isEnableSellMoreGUI() && amountMenu.getShopItem().getType() != ShopItemType.COMMAND && PermissionManager.hasPermission(player, "zaminshop.sellmore")) {
         this.openBulkSellMenu(player, playerData, amountMenu);
      }
   }

   private void confirmAmountSelection(Player player, AmountSelectorMenu amountMenu) {
      if (amountMenu.getActionType() == ShopManager.ShopAction.BUY) {
         if (this.shouldRequirePurchaseConfirmation(amountMenu.getPlayerData(), amountMenu.getShopItem()) && this.plugin.getShopManager().openPurchaseConfirmation(player, amountMenu.getPlayerData(), amountMenu.getShopItem(), amountMenu.getItemStack().getAmount(), ShopManager.ShopAction.BUY, amountMenu)) {
            return;
         }

         if (amountMenu.getShopItem().getType() == ShopItemType.ITEM) {
            this.plugin.getShopManager().handleItemBuy(player, amountMenu.getShopItem(), amountMenu.getItemStack().getAmount(), true);
         } else if (amountMenu.getShopItem().getType() == ShopItemType.COMMAND) {
            this.plugin.getShopManager().handleCommandBuy(player, amountMenu.getShopItem(), amountMenu.getItemStack().getAmount(), true);
         }
      } else if (amountMenu.getActionType() == ShopManager.ShopAction.SELL) {
         this.plugin.getShopManager().handleItemSell(player, amountMenu.getShopItem(), amountMenu.getItemStack().getAmount(), true, true);
      }

      if (!Settings.quickBuySell) {
         this.returnFromAmountMenu(player, amountMenu);
      }
   }

   private void sellAllFromAmountMenu(Player player, AmountSelectorMenu amountMenu) {
      if (amountMenu.getActionType() != ShopManager.ShopAction.SELL) {
         return;
      }

      this.plugin.getShopManager().handleItemSellAll(player, amountMenu.getShopItem(), true);
      this.returnFromAmountMenu(player, amountMenu);
   }

   private void openBulkBuyMenu(Player player, PlayerData playerData, AmountSelectorMenu amountMenu) {
      ShopItem shopItem = amountMenu.getShopItem();
      if ((shopItem.getType() == ShopItemType.ITEM || shopItem.getType() == ShopItemType.COMMAND) && PermissionManager.hasPermission(player, "zaminshop.buymore")) {
         BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY, amountMenu.getShop(), ShopManager.ShopAction.BUY, shopItem, amountMenu.getItemStack(), Settings.amountSelectionGUISettingsBulkBuy);
         InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
      }
   }

   private void openBulkSellMenu(Player player, PlayerData playerData, AmountSelectorMenu amountMenu) {
      BulkAmountSelectorMenu bulkSellMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL, amountMenu.getShop(), ShopManager.ShopAction.SELL, amountMenu.getShopItem(), amountMenu.getItemStack(), Settings.amountSelectionGUISettingsBulkSell);
      InventoryUtils.openInventory(player, playerData, bulkSellMenu.getInventory(), bulkSellMenu);
   }

   private void returnFromBulkMenu(Player player, BulkAmountSelectorMenu bulkMenu) {
      if (this.shouldReturnToShop(bulkMenu.getPlayerData())) {
         this.plugin.getShopManager().openShopMenu(player, bulkMenu.getShop(), bulkMenu.getShopItem().getPage(), false);
      } else {
         player.closeInventory();
      }
   }

   private void returnFromAmountMenu(Player player, AmountSelectorMenu amountMenu) {
      if (this.shouldReturnToShop(amountMenu.getPlayerData())) {
         this.plugin.getShopManager().openShopMenu(player, amountMenu.getShop(), amountMenu.getShopItem().getPage(), false);
      } else {
         player.closeInventory();
      }
   }

   private boolean shouldRequirePurchaseConfirmation(PlayerData playerData, ShopItem shopItem) {
      return playerData != null
            && playerData.getPreferences() != null
            && playerData.getPreferences().isConfirmPurchases()
            && shopItem != null
            && (shopItem.getType() == ShopItemType.ITEM || shopItem.getType() == ShopItemType.COMMAND);
   }

   private boolean shouldReturnToShop(PlayerData playerData) {
      return playerData != null && playerData.getPreferences() != null ? playerData.getPreferences().isReturnToShop() : Settings.returnToShop;
   }

   interface ConfiguredActionHandler {
      boolean handle(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession session, ShopItem shopItem);
   }

   interface ShopItemClickHandler {
      void click(Player player, PlayerData playerData, ShopItem shopItem, ItemStack itemStack);
   }
}
