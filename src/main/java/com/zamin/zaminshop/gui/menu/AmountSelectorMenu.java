package com.zamin.zaminshop.gui.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.inventory.AmountSelectorMenuInventoryHolder;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.config.menu.MenuWithItemSettings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import com.zamin.zaminshop.util.PlaceholderUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class AmountSelectorMenu extends MenuSession {
   private ShopManager.ShopAction actionType;
   private ShopItem shopItem;
   private ItemStack itemStack;
   private List<String> originalLore;

   public AmountSelectorMenu(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop, ShopManager.ShopAction actionType, ShopItem shopItem, ItemStack itemStack) {
      super(player, playerData, type, shop);
      this.actionType = actionType;
      this.shopItem = shopItem;
      this.itemStack = itemStack == null ? null : itemStack.clone();
      if (this.itemStack != null) {
         this.itemStack.setAmount(Math.min(Math.max(1, shopItem.getOriginalStackSize()), shopItem.getMaxStackSize()));
      }
      this.setMenuId("amount-selector");
      if (com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance() != null && com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry() != null && com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get("amount-selector") != null) {
         this.setCloseActions(com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get("amount-selector").getCloseActions());
      }
      this.loadLore();
      this.createInventory();
   }

   public ShopManager.ShopAction getActionType() {
      return this.actionType;
   }

   public void setActionType(ShopManager.ShopAction actionType) {
      this.actionType = actionType;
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

   public List<String> getOriginalLore() {
      return this.originalLore;
   }

   public void setOriginalLore(List<String> originalLore) {
      this.originalLore = originalLore;
   }

   private void createInventory() {
      MenuWithItemSettings settings = Settings.amountSelectionGUISettings;
      String inventoryTitle = "";
      String configuredName = settings.getName();
      if (this.actionType == ShopManager.ShopAction.BUY) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_BUY_NAME.toString() : configuredName).replace("%item%", ItemUtils.formatItemName(this.itemStack, this.player));
      } else if (this.actionType == ShopManager.ShopAction.SELL) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_SELL_NAME.toString() : configuredName).replace("%item%", ItemUtils.formatItemName(this.itemStack, this.player));
      }

      inventoryTitle = ChatUtils.fixColors(inventoryTitle);
      if (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9) && inventoryTitle.length() > 26) {
         inventoryTitle = inventoryTitle.substring(0, 26);
      }

      Inventory inventory = (new AmountSelectorMenuInventoryHolder(settings.getRows() * 9, inventoryTitle)).getInventory();
      this.renderConfiguredStaticItems(settings, inventory);
      settings.getButton("confirm").setInInventory(inventory);
      settings.getButton("cancel").setInInventory(inventory);
      if (this.actionType == ShopManager.ShopAction.BUY && (this.shopItem.getType() == ShopItemType.ITEM || this.shopItem.getType() == ShopItemType.COMMAND)) {
         if (Settings.enableBuyMoreGUI && this.shopItem.isEnableBuyMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.buymore")) {
            settings.getButton("buyMore").setInInventory(inventory);
         }
      } else if (this.actionType == ShopManager.ShopAction.SELL && this.shopItem.getType() != ShopItemType.COMMAND) {
         if (Settings.enableSellMoreGUI && this.shopItem.isEnableSellMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.sellmore")) {
            settings.getButton("sellMore").setInInventory(inventory);
         }

         if (Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll()) {
            settings.getButton("sellAll").setInInventory(inventory);
         }
      }

      inventory.setItem(settings.getItemSlot(), this.itemStack.clone());

      for(int slot = 0; slot < inventory.getSize(); ++slot) {
         if (inventory.getItem(slot) == null || inventory.getItem(slot).getType() == Material.AIR) {
            inventory.setItem(slot, settings.getFillItem().clone());
         }
      }

      this.setInventory(inventory);
      this.refreshSlotActions();
      this.handleAmountChange(this.getItemAmount());
   }

   public void setItemAmount(PlayerData playerData, int amount) {
      playerData.setLastGuiClick(System.currentTimeMillis());
      this.itemStack = this.itemStack.clone();
      this.itemStack.setAmount(amount);
      ItemStack displayedItem = this.itemStack.clone();
      this.inventory.setItem(Settings.amountSelectionGUISettings.getItemSlot(), displayedItem);
      this.handleAmountChange(amount);
   }

   private void loadLore() {
      if (this.itemStack.hasItemMeta() && this.itemStack.getItemMeta().hasLore()) {
         this.originalLore = this.itemStack.getItemMeta().getLore();
      } else {
         this.originalLore = new ArrayList<>();
      }

   }

   public int getItemAmount() {
      return this.itemStack.getAmount();
   }

   private void handleAmountChange(int amount) {
      int maxStackSize = this.getMaxStackSize();
      if (amount > 1 && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("set1").getSlot())) {
         Settings.amountSelectionGUISettings.getButton("set1").setInInventory(this.inventory);
      } else if (amount == 1 && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("set1").getSlot())) {
         this.clearControlButton(Settings.amountSelectionGUISettings.getButton("set1"));
      }

      if (amount > 1 && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("remove1").getSlot())) {
         Settings.amountSelectionGUISettings.getButton("remove1").setInInventory(this.inventory);
      } else if (amount <= 1 && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("remove1").getSlot())) {
         this.clearControlButton(Settings.amountSelectionGUISettings.getButton("remove1"));
      }

      if (amount > 10 && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("remove10").getSlot())) {
         Settings.amountSelectionGUISettings.getButton("remove10").setInInventory(this.inventory);
      } else if (amount <= 10 && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("remove10").getSlot())) {
         this.clearControlButton(Settings.amountSelectionGUISettings.getButton("remove10"));
      }

      if (amount < maxStackSize && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("add1").getSlot())) {
         Settings.amountSelectionGUISettings.getButton("add1").setInInventory(this.inventory);
      } else if (amount >= maxStackSize && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("add1").getSlot())) {
         this.clearControlButton(Settings.amountSelectionGUISettings.getButton("add1"));
      }

      if (amount <= maxStackSize - 10 && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("add10").getSlot())) {
         Settings.amountSelectionGUISettings.getButton("add10").setInInventory(this.inventory);
      } else if (amount > maxStackSize - 10 && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("add10").getSlot())) {
         this.clearControlButton(Settings.amountSelectionGUISettings.getButton("add10"));
      }

      if (maxStackSize == 16) {
         if (amount < 16 && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("set16").getSlot())) {
            Settings.amountSelectionGUISettings.getButton("set16").setInInventory(this.inventory);
         } else if (amount == 16 && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("set16").getSlot())) {
            this.clearControlButton(Settings.amountSelectionGUISettings.getButton("set16"));
         }
      } else if (maxStackSize == 64) {
         if (amount < 64 && this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("set64").getSlot())) {
            Settings.amountSelectionGUISettings.getButton("set64").setInInventory(this.inventory);
         } else if (amount == 64 && !this.isSlotEmpty(Settings.amountSelectionGUISettings.getButton("set64").getSlot())) {
            this.clearControlButton(Settings.amountSelectionGUISettings.getButton("set64"));
         }
      }

      if (this.actionType == ShopManager.ShopAction.BUY || this.actionType == ShopManager.ShopAction.SELL) {
         boolean buyAction = this.actionType == ShopManager.ShopAction.BUY;
         ItemStack selectedItem = this.inventory.getItem(Settings.amountSelectionGUISettings.getItemSlot());
         if (selectedItem == null || selectedItem.getType() == Material.AIR) {
            selectedItem = this.itemStack.clone();
            this.inventory.setItem(Settings.amountSelectionGUISettings.getItemSlot(), selectedItem);
         }

         ItemMeta selectedItemMeta = selectedItem.getItemMeta();
         if (selectedItemMeta == null) {
            return;
         }
         List<String> selectedItemLore = new ArrayList<>(this.originalLore);
         selectedItemLore.addAll(buyAction ? Settings.shopItemLoreFormatItemBuyGUI : Settings.shopItemLoreFormatItemSellGUI);
         String formattedPrice = buyAction ? ChatUtils.formatCurrencyString(this.shop, this.shopItem.getBuyPriceForAmount(this.player, amount)) : ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, amount));
         Map<String, String> amountPlaceholders = new HashMap<>();
         amountPlaceholders.put("%amount%", String.valueOf(amount));
         amountPlaceholders.put("%buy%", formattedPrice);
         amountPlaceholders.put("%sell%", formattedPrice);
         selectedItemLore.replaceAll((line) -> ChatUtils.fixColors(PlaceholderUtils.apply(this.player, line, amountPlaceholders)));
         selectedItemMeta.setLore(selectedItemLore);
         selectedItem.setItemMeta(selectedItemMeta);
         this.inventory.setItem(Settings.amountSelectionGUISettings.getItemSlot(), selectedItem);
         GuiButton confirmButton = Settings.amountSelectionGUISettings.getButton("confirm");
         ItemMeta confirmMeta = confirmButton.getItemStack().getItemMeta();
         amountPlaceholders.put("%price%", formattedPrice);
         String confirmName = ChatUtils.fixColors(PlaceholderUtils.apply(this.player, confirmMeta.getDisplayName(), amountPlaceholders));
         List<String> confirmLore = new ArrayList<>();
         if (confirmMeta.getLore() != null) {
            confirmLore.addAll(confirmMeta.getLore());
         }

         confirmLore.replaceAll((line) -> ChatUtils.fixColors(PlaceholderUtils.apply(this.player, line, amountPlaceholders)));
         confirmMeta.setDisplayName(confirmName);
         confirmMeta.setLore(confirmLore);
         this.inventory.getItem(confirmButton.getSlot()).setItemMeta(confirmMeta);
      }

      if (this.actionType == ShopManager.ShopAction.SELL && Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll() && Settings.amountSelectionGUISettings.getButton("sellAll").getSlot() > 0) {
         int sellableStacks = 0;
         double sellAllPrice;
         if (Settings.allowAllSellAllStackSizes) {
            sellAllPrice = this.shopItem.getSellPrice(this.player) / (double)this.shopItem.getOriginalStackSize() * (double)InventoryUtils.getPlayersItemAmount(this.player, this.getItemStack(), this.shopItem.isCompareMeta(), this.shopItem.isCompareModel(), this.shopItem.isCompareDamage(), this.shopItem.isCompareNbt(), this.shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9));
         } else {
            sellableStacks = InventoryUtils.getPlayersItemAmount(this.player, this.getItemStack(), this.shopItem.isCompareMeta(), this.shopItem.isCompareModel(), this.shopItem.isCompareDamage(), this.shopItem.isCompareNbt(), this.shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) / this.getItemStack().getAmount();
            sellAllPrice = this.shopItem.getSellPrice(this.player) * (double)this.getItemStack().getAmount() / (double)this.shopItem.getOriginalStackSize() * (double)sellableStacks;
         }

         ItemMeta sellAllMeta = this.inventory.getItem(Settings.amountSelectionGUISettings.getButton("sellAll").getSlot()).getItemMeta();
         List<String> sellAllLore = new ArrayList<>(Settings.shopItemLoreFormatItemSellGUISellAll);

         for(int index = 0; index < sellAllLore.size(); ++index) {
            if (!Settings.allowAllSellAllStackSizes && sellableStacks <= 0) {
               sellAllLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(this.player, sellAllLore.get(index), Map.of("%sell%", "-"))));
            } else {
               sellAllLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(this.player, sellAllLore.get(index), Map.of("%sell%", ChatUtils.formatCurrencyString(this.shop, sellAllPrice)))));
            }
         }

         sellAllMeta.setLore(sellAllLore);
         this.inventory.getItem(Settings.amountSelectionGUISettings.getButton("sellAll").getSlot()).setItemMeta(sellAllMeta);
      }

   }

   private boolean isSlotEmpty(int slot) {
      if (slot < 0) {
         return false;
      }

      ItemStack item = this.inventory.getItem(slot);
      if (item == null || item.getType() == Material.AIR || ItemUtils.compareItemStacks(item, Settings.amountSelectionGUISettings.getFillItem(), true, true, true, true, true)) {
         return true;
      }

      ItemStack configuredBlank = Settings.amountSelectionGUISettings.getCustomItemsBySlot().get(slot);
      return configuredBlank != null && ItemUtils.compareItemStacks(item, configuredBlank, true, true, true, true, true);
   }

   private void clearControlButton(GuiButton button) {
      if (button == null) {
         return;
      }

      for(int slot : button.getSlots()) {
         ItemStack customItem = Settings.amountSelectionGUISettings.getCustomItemsBySlot().get(slot);
         if (customItem != null) {
            this.inventory.setItem(slot, this.markGuiItem(customItem.clone()));
         } else {
            ItemStack blank = button.getFillItem() != null ? button.getFillItem().clone() : new ItemStack(Material.AIR, 1);
            this.inventory.setItem(slot, this.markGuiItem(blank));
         }
      }
   }

   private ItemStack markGuiItem(ItemStack item) {
      if (item == null || item.getType() == Material.AIR) {
         return item;
      }

      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      return plugin != null && plugin.getGuiOwnedItemService() != null ? plugin.getGuiOwnedItemService().mark(item) : item;
   }

   /** @deprecated */
   @Deprecated
   public int getMaxStackSize() {
      return this.shopItem.getMaxStackSize();
   }

   private void refreshSlotActions() {
      this.resetActions();
      this.registerAction(Settings.amountSelectionGUISettings.getButton("confirm").getSlot(), "confirm");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("cancel").getSlot(), "cancel");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("set1").getSlot(), "set1");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("remove10").getSlot(), "remove10");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("remove1").getSlot(), "remove1");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("add1").getSlot(), "add1");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("add10").getSlot(), "add10");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("set16").getSlot(), "set16");
      this.registerAction(Settings.amountSelectionGUISettings.getButton("set64").getSlot(), "set64");
      if (Settings.amountSelectionGUISettings.getButton("sellAll") != null) {
         this.registerAction(Settings.amountSelectionGUISettings.getButton("sellAll").getSlot(), "sellAll");
      }

      if (Settings.amountSelectionGUISettings.getButton("buyMore") != null) {
         this.registerAction(Settings.amountSelectionGUISettings.getButton("buyMore").getSlot(), "buyMore");
      }

      if (Settings.amountSelectionGUISettings.getButton("sellMore") != null) {
         this.registerAction(Settings.amountSelectionGUISettings.getButton("sellMore").getSlot(), "sellMore");
      }

      for(Map.Entry<Integer, ItemStack> entry : Settings.amountSelectionGUISettings.getCustomItemsBySlot().entrySet()) {
         this.registerAction(entry.getKey(), "configured:" + entry.getKey());
         Map<String, List<String>> actions = Settings.amountSelectionGUISettings.getCustomClickActions(entry.getKey());
         if (actions != null && !actions.isEmpty()) {
            this.registerConfiguredClickActions(entry.getKey(), actions);
         }
      }
   }

   private void renderConfiguredStaticItems(MenuWithItemSettings settings, Inventory inventory) {
      for(Map.Entry<Integer, ItemStack> entry : settings.getCustomItemsBySlot().entrySet()) {
         int slot = entry.getKey();
         if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, entry.getValue().clone());
         }
      }
   }
}


