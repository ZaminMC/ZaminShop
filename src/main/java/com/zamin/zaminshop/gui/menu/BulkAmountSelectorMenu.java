package com.zamin.zaminshop.gui.menu;

import java.util.List;
import java.util.Map;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.inventory.BulkAmountSelectorMenuInventoryHolder;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.config.menu.MenuSettings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import com.zamin.zaminshop.util.PlaceholderUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class BulkAmountSelectorMenu extends MenuSession {
   private ShopManager.ShopAction shopAction;
   private ShopItem shopItem;
   private ItemStack itemStack;
   private MenuSettings menuSettings;
   private final String resolvedMenuId;

   public BulkAmountSelectorMenu(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop, ShopManager.ShopAction shopAction, ShopItem shopItem, ItemStack itemStack, MenuSettings menuSettings, String menuId) {
      super(player, playerData, type, shop);
      this.shopAction = shopAction;
      this.shopItem = shopItem;
      this.itemStack = itemStack == null ? null : itemStack.clone();
      this.menuSettings = menuSettings;
      this.resolvedMenuId = menuId == null || menuId.trim().isEmpty() ? (type == MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL ? "bulk-sell" : "bulk-buy") : menuId;
      this.setMenuId(this.resolvedMenuId);
      if (com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance() != null && com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry() != null) {
         com.zamin.zaminshop.gui.menu.model.ZMenuDefinition definition = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get(this.resolvedMenuId);
         if (definition != null) {
            this.setCloseActions(definition.getCloseActions());
         }
      }
      this.createInventory();
   }

   public ShopManager.ShopAction getShopAction() {
      return this.shopAction;
   }

   public void setShopAction(ShopManager.ShopAction shopAction) {
      this.shopAction = shopAction;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public void setShopItem(ShopItem shopItem) {
      this.shopItem = shopItem;
   }

   public ItemStack getItemStack() {
      return this.itemStack;
   }

   public void setItemStack(ItemStack itemStack) {
      this.itemStack = itemStack;
   }

   public MenuSettings getMenuSettings() {
      return this.menuSettings;
   }

   public void setMenuSettings(MenuSettings menuSettings) {
      this.menuSettings = menuSettings;
   }

   private void createInventory() {
      String inventoryTitle = "";
      String configuredName = this.menuSettings.getName();
      if (this.shopAction == ShopManager.ShopAction.BUY) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_BULKBUY_NAME.toString() : configuredName).replace("%item%", ItemUtils.formatItemName(this.itemStack, this.player));
      } else if (this.shopAction == ShopManager.ShopAction.SELL) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_BULKSELL_NAME.toString() : configuredName).replace("%item%", ItemUtils.formatItemName(this.itemStack, this.player));
      }

      inventoryTitle = ChatUtils.fixColors(PlaceholderUtils.apply(this.player, inventoryTitle));
      if (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9) && inventoryTitle.length() > 26) {
         inventoryTitle = inventoryTitle.substring(0, 26);
      }

      Inventory inventory = (new BulkAmountSelectorMenuInventoryHolder(this.menuSettings.getRows() * 9, inventoryTitle)).getInventory();
      this.renderConfiguredStaticItems(inventory);
      this.renderButton(this.menuSettings.getButton("cancel"), inventory);
      if (this.shopAction == ShopManager.ShopAction.BUY) {
         for(GuiButton button : this.menuSettings.getButtons("buy")) {
            if (this.menuSettings.isReplaceButtonsType()) {
               button.replaceFromItem(this.itemStack);
            }

            button.replacePlaceholder("%buy%", ChatUtils.formatCurrencyString(this.shopItem.getShop(), this.shopItem.getBuyPriceForAmount(this.player, button.getItemQuantityValue(Settings.getMaxStackSize(this.itemStack)))));
            this.renderButton(button, inventory);
         }
      } else if (this.shopAction == ShopManager.ShopAction.SELL) {
         for(GuiButton button : this.menuSettings.getButtons("sell")) {
            if (this.menuSettings.isReplaceButtonsType()) {
               button.replaceFromItem(this.itemStack);
            }

            button.replacePlaceholder("%sell%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, button.getItemQuantityValue(Settings.getMaxStackSize(this.itemStack)))));
            this.renderButton(button, inventory);
         }
      }

      for(int slot = 0; slot < inventory.getSize(); ++slot) {
         if (inventory.getItem(slot) == null || inventory.getItem(slot).getType() == Material.AIR) {
            inventory.setItem(slot, this.applyViewerPlaceholders(this.menuSettings.getFillItem()));
         }
      }

      this.setInventory(inventory);
      this.refreshSlotActions();
   }

   private void refreshSlotActions() {
      this.resetActions();
      this.registerAction(this.menuSettings.getButton("cancel").getSlot(), "cancel");

      for(GuiButton button : this.shopAction == ShopManager.ShopAction.BUY ? this.menuSettings.getButtons("buy") : this.menuSettings.getButtons("sell")) {
         this.registerAction(button.getSlot(), button.getId());
      }

      for(Map.Entry<Integer, ItemStack> entry : this.menuSettings.getCustomItemsBySlot().entrySet()) {
         this.registerAction(entry.getKey(), "configured:" + entry.getKey());
         Map<String, List<String>> actions = this.menuSettings.getCustomClickActions(entry.getKey());
         if (actions != null && !actions.isEmpty()) {
            this.registerConfiguredClickActions(entry.getKey(), actions);
         }
      }
   }

   private void renderConfiguredStaticItems(Inventory inventory) {
      for(Map.Entry<Integer, ItemStack> entry : this.menuSettings.getCustomItemsBySlot().entrySet()) {
         int slot = entry.getKey();
         if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, this.applyViewerPlaceholders(entry.getValue()));
         }
      }
   }

   private void renderButton(GuiButton button, Inventory inventory) {
      if (button == null || inventory == null) {
         return;
      }

      button.setInInventory(inventory);
      for(int slot : button.getSlots()) {
         if (slot < 0 || slot >= inventory.getSize()) {
            continue;
         }

         ItemStack rendered = inventory.getItem(slot);
         if (rendered != null && rendered.getType() != Material.AIR) {
            inventory.setItem(slot, this.applyViewerPlaceholders(rendered));
         }
      }
   }

   private ItemStack applyViewerPlaceholders(ItemStack itemStack) {
      if (itemStack == null) {
         return null;
      }

      return ItemUtils.applyViewerPlaceholders(this.player, itemStack.clone());
   }
}

