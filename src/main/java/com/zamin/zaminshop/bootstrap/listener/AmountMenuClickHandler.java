package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.menu.AmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.BulkAmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import java.util.Locale;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

final class AmountMenuClickHandler {
   private final ZaminShopPlugin plugin;
   private final GuiTransactionFailureFeedback transactionFailureFeedback;
   private final ConfiguredActionHandler configuredActionHandler;
   private final ShopItemClickHandler buyClickHandler;
   private final ShopItemClickHandler sellClickHandler;

   AmountMenuClickHandler(ZaminShopPlugin plugin, GuiTransactionFailureFeedback transactionFailureFeedback, ConfiguredActionHandler configuredActionHandler, ShopItemClickHandler buyClickHandler, ShopItemClickHandler sellClickHandler) {
      this.plugin = plugin;
      this.transactionFailureFeedback = transactionFailureFeedback;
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

      if (this.transactionFailureFeedback.isActive(player, bulkMenu, slot)) {
         return;
      }

      int selectedAmount = sellButton.getItemQuantityValue(bulkMenu.getShopItem().getMaxStackSize());
      if (!Settings.currencySelectionBeforeAmountSelector
            && this.plugin.getCurrencySelectionService().shouldSelect(player, bulkMenu.getShopItem(), ShopManager.ShopAction.SELL)
            && this.plugin.getCurrencySelectionService().open(player, playerData, bulkMenu.getShopItem(), ShopManager.ShopAction.SELL, selectedAmount, bulkMenu)) {
         return;
      }

      boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
      ShopTransactionResult result = this.plugin.getShopManager().handleItemSell(player, bulkMenu.getShopItem(), selectedAmount, true, notifyFailure, true);
      boolean feedbackShown = this.transactionFailureFeedback.show(player, bulkMenu, slot, result);
      if (!Settings.quickBuySell && !feedbackShown) {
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
      if (this.transactionFailureFeedback.isActive(player, bulkMenu, slot)) {
         return;
      }

      int selectedAmount = buyButton.getItemQuantityValue(bulkMenu.getShopItem().getMaxStackSize());
      if (!Settings.currencySelectionBeforeAmountSelector
            && this.plugin.getCurrencySelectionService().shouldSelect(player, bulkMenu.getShopItem(), ShopManager.ShopAction.BUY)
            && this.plugin.getCurrencySelectionService().open(player, playerData, bulkMenu.getShopItem(), ShopManager.ShopAction.BUY, selectedAmount, bulkMenu)) {
         return;
      }
      if (this.shouldRequirePurchaseConfirmation(playerData, bulkMenu.getShopItem()) && this.plugin.getShopManager().openPurchaseConfirmation(player, playerData, bulkMenu.getShopItem(), selectedAmount, ShopManager.ShopAction.BUY, bulkMenu)) {
         return;
      }

      boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
      ShopTransactionResult result;
      if (bulkMenu.getShopItem().getType().equals(ShopItemType.COMMAND)) {
         result = this.plugin.getShopManager().handleCommandBuy(player, bulkMenu.getShopItem(), selectedAmount, true, notifyFailure);
      } else {
         result = this.plugin.getShopManager().handleItemBuy(player, bulkMenu.getShopItem(), selectedAmount, true, notifyFailure);
      }

      boolean feedbackShown = this.transactionFailureFeedback.show(player, bulkMenu, slot, result);
      if (!Settings.quickBuySell && !feedbackShown) {
         this.returnFromBulkMenu(player, bulkMenu);
      }
   }

   void clickAmountSelector(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      AmountSelectorMenu amountMenu = (AmountSelectorMenu)menuSession;
      if (this.handleAmountInputSlot(player, clickType, playerData, amountMenu, slot)) {
         return;
      }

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

      String actionId = amountMenu.getActionId(slot);
      if (actionId != null && actionId.startsWith("amount-control:")) {
         if (this.handleExplicitAmountControl(playerData, amountMenu, slot)) {
            return;
         }
      }

      if (actionId == null || actionId.startsWith("configured:")) {
         return;
      }

      int maxStackSize = amountMenu.resolveSelectableMaxAmount();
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
      } else if (actionId.equals("set16")) {
         amountMenu.setItemAmount(playerData, Math.min(16, maxStackSize));
      } else if (actionId.equals("set64")) {
         amountMenu.setItemAmount(playerData, Math.min(64, maxStackSize));
      } else if (actionId.equals("confirm")) {
         this.confirmAmountSelection(player, slot, amountMenu);
      } else if (actionId.equals("sellAll")) {
         this.sellAllFromAmountMenu(player, amountMenu);
      } else if (actionId.equals("cancel")) {
         this.plugin.getSoundManager().playSound(player, SoundAction.CANCEL);
         this.returnFromAmountMenu(player, amountMenu);
      } else if (actionId.equals("buyMore") && Settings.enableBulkBuyGUI && amountMenu.getActionType() == ShopManager.ShopAction.BUY && amountMenu.getShopItem().isEnableBuyMoreGUI()) {
         this.openBulkBuyMenu(player, playerData, amountMenu);
      } else if (actionId.equals("sellMore") && Settings.enableBulkSellGUI && amountMenu.getActionType() == ShopManager.ShopAction.SELL && amountMenu.getShopItem().isEnableSellMoreGUI() && amountMenu.getShopItem().getType() != ShopItemType.COMMAND && PermissionManager.hasPermission(player, "zaminshop.player.sell-more")) {
         this.openBulkSellMenu(player, playerData, amountMenu);
      }
   }

   private boolean handleAmountInputSlot(Player player, ClickType clickType, PlayerData playerData, AmountSelectorMenu amountMenu, int slot) {
      ZMenuItemDefinition definition = amountMenu.getMenuSettings().getCustomDefinition(slot);
      if (definition == null || definition.getType() == null) {
         return false;
      }

      String type = definition.getType().trim().toUpperCase(Locale.ROOT);
      if (!type.equals("AMOUNT_INPUT")) {
         return false;
      }

      if (clickType == ClickType.RIGHT || clickType == ClickType.SHIFT_RIGHT) {
         return this.openAmountInput(player, playerData, amountMenu, this.resolveForcedInputMode(definition, type));
      }

      if (clickType == ClickType.LEFT || clickType == ClickType.SHIFT_LEFT) {
         Integer selectedAmount = this.plugin.getMenuInputService() == null ? null : this.plugin.getMenuInputService().getSelectedAmount(player, amountMenu.getShop(), amountMenu.getShopItem(), amountMenu.getActionType());
         if (selectedAmount == null || selectedAmount.intValue() < 1) {
            return this.openAmountInput(player, playerData, amountMenu, this.resolveForcedInputMode(definition, type));
         }

         amountMenu.setItemAmount(playerData, selectedAmount.intValue());
         this.confirmAmountSelection(player, slot, amountMenu);
         return true;
      }

      return true;
   }

   private boolean openAmountInput(Player player, PlayerData playerData, AmountSelectorMenu amountMenu, String forcedMode) {
      if (this.plugin.getMenuInputService() == null) {
         return true;
      }

      this.plugin.getSoundManager().playSound(player, SoundAction.SHOP_SELECT_ITEM);
      this.plugin.getMenuInputService().requestAmount(player, playerData, amountMenu, forcedMode);
      return true;
   }

   private String resolveForcedInputMode(String type) {
      return this.resolveForcedInputMode(null, type);
   }

   private String resolveForcedInputMode(ZMenuItemDefinition definition, String type) {
      if (definition != null) {
         String configuredMode = definition.getStringMetadata("input-mode");
         if (configuredMode != null && !configuredMode.trim().isEmpty()) {
            return configuredMode.trim().toUpperCase(Locale.ROOT);
         }
      }

      if (type == null) {
         return null;
      }

      if ("AMOUNT_SIGN".equals(type)) {
         return "SIGN";
      }
      if ("AMOUNT_CHAT".equals(type)) {
         return "CHAT";
      }
      return null;
   }

   private boolean handleExplicitAmountControl(PlayerData playerData, AmountSelectorMenu amountMenu, int slot) {
      ZMenuItemDefinition definition = amountMenu.getAmountControlDefinition(slot);
      if (definition == null) {
         return false;
      }

      String action = AmountSelectorMenu.normalizeAmountControlAction(definition.getStringMetadata("amount-action"));
      int value = AmountSelectorMenu.resolveAmountControlValue(definition);
      if (value < 1) {
         return false;
      }

      int currentAmount = amountMenu.getItemAmount();
      int maxStackSize = amountMenu.resolveSelectableMaxAmount();
      if ("SET".equals(action)) {
         if (value >= 1 && value <= maxStackSize && value != currentAmount) {
            amountMenu.setItemAmount(playerData, value);
         }
         return true;
      }
      if ("ADD".equals(action)) {
         if (currentAmount + value <= maxStackSize) {
            amountMenu.setItemAmount(playerData, currentAmount + value);
         }
         return true;
      }
      if ("REMOVE".equals(action)) {
         if (currentAmount - value >= 1) {
            amountMenu.setItemAmount(playerData, currentAmount - value);
         }
         return true;
      }

      return false;
   }

   private void confirmAmountSelection(Player player, int slot, AmountSelectorMenu amountMenu) {
      if (this.transactionFailureFeedback.isActive(player, amountMenu, slot)) {
         return;
      }

      ShopTransactionResult result = null;
      int selectedAmount = amountMenu.resolveDisplayedAmount();
      boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
      if (!Settings.currencySelectionBeforeAmountSelector
            && this.plugin.getCurrencySelectionService().shouldSelect(player, amountMenu.getShopItem(), amountMenu.getActionType())
            && this.plugin.getCurrencySelectionService().open(player, amountMenu.getPlayerData(), amountMenu.getShopItem(), amountMenu.getActionType(), selectedAmount, amountMenu)) {
         return;
      }
      if (amountMenu.getActionType() == ShopManager.ShopAction.BUY) {
         if (this.shouldRequirePurchaseConfirmation(amountMenu.getPlayerData(), amountMenu.getShopItem()) && this.plugin.getShopManager().openPurchaseConfirmation(player, amountMenu.getPlayerData(), amountMenu.getShopItem(), selectedAmount, ShopManager.ShopAction.BUY, amountMenu)) {
            return;
         }

         if (amountMenu.getShopItem().getType() == ShopItemType.ITEM) {
            result = this.plugin.getShopManager().handleItemBuy(player, amountMenu.getShopItem(), selectedAmount, true, notifyFailure);
         } else if (amountMenu.getShopItem().getType() == ShopItemType.COMMAND) {
            result = this.plugin.getShopManager().handleCommandBuy(player, amountMenu.getShopItem(), selectedAmount, true, notifyFailure);
         }
      } else if (amountMenu.getActionType() == ShopManager.ShopAction.SELL) {
         result = this.plugin.getShopManager().handleItemSell(player, amountMenu.getShopItem(), selectedAmount, true, notifyFailure, true);
      }

      boolean feedbackShown = this.transactionFailureFeedback.show(player, amountMenu, slot, result);
      if (!Settings.quickBuySell && !feedbackShown) {
         this.finishAmountMenuAfterSuccess(player, amountMenu, result);
      }
   }

   private void sellAllFromAmountMenu(Player player, AmountSelectorMenu amountMenu) {
      if (amountMenu.getActionType() != ShopManager.ShopAction.SELL) {
         return;
      }

      if (!Settings.currencySelectionBeforeAmountSelector
            && this.plugin.getCurrencySelectionService().shouldSelect(player, amountMenu.getShopItem(), ShopManager.ShopAction.SELL_ALL)
            && this.plugin.getCurrencySelectionService().open(player, amountMenu.getPlayerData(), amountMenu.getShopItem(), ShopManager.ShopAction.SELL_ALL, 1, amountMenu)) {
         return;
      }

      GuiButton sellAllButton = amountMenu == null || amountMenu.getShop() == null ? null : this.plugin.getShopManager().getAmountSelectorSettings(amountMenu.getShop()).getButton("sellAll");
      int slot = sellAllButton == null ? -1 : sellAllButton.getSlot();
      if (this.transactionFailureFeedback.isActive(player, amountMenu, slot)) {
         return;
      }

      boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
      ShopTransactionResult result = this.plugin.getShopManager().handleItemSellAll(player, amountMenu.getShopItem(), true, notifyFailure);
      if (!this.transactionFailureFeedback.show(player, amountMenu, slot, result)) {
         this.finishAmountMenuAfterSuccess(player, amountMenu, result);
      }
   }

   private void openBulkBuyMenu(Player player, PlayerData playerData, AmountSelectorMenu amountMenu) {
      ShopItem shopItem = amountMenu.getShopItem();
      if ((shopItem.getType() == ShopItemType.ITEM || shopItem.getType() == ShopItemType.COMMAND) && PermissionManager.hasPermission(player, "zaminshop.player.buy-more")) {
         BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY, amountMenu.getShop(), ShopManager.ShopAction.BUY, shopItem, amountMenu.getItemStack(), this.plugin.getShopManager().getBulkBuySettings(amountMenu.getShop()), this.plugin.getShopManager().getBulkBuyMenuId(amountMenu.getShop()));
         InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
      }
   }

   private void openBulkSellMenu(Player player, PlayerData playerData, AmountSelectorMenu amountMenu) {
      BulkAmountSelectorMenu bulkSellMenu = new BulkAmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL, amountMenu.getShop(), ShopManager.ShopAction.SELL, amountMenu.getShopItem(), amountMenu.getItemStack(), this.plugin.getShopManager().getBulkSellSettings(amountMenu.getShop()), this.plugin.getShopManager().getBulkSellMenuId(amountMenu.getShop()));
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

   private void finishAmountMenuAfterSuccess(Player player, AmountSelectorMenu amountMenu, ShopTransactionResult result) {
      if (result == null || result.getResult() != ShopTransactionResult.ShopTransactionResultType.SUCCESS) {
         this.returnFromAmountMenu(player, amountMenu);
         return;
      }

      String action = this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null
         ? "BACK"
         : this.plugin.getConfigGuiSettings().getConfig().getString("input.amount.after-purchase", "BACK");
      if ("CLOSE".equalsIgnoreCase(action)) {
         player.closeInventory();
         return;
      }

      this.returnFromAmountMenu(player, amountMenu);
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
