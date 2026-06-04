package com.zamin.zaminshop.gui.menu;

import java.util.ArrayList;
import java.util.Collections;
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
      this.updateAmountSelectorPlaceholderContext();
      String inventoryTitle = "";
      String configuredName = settings.getName();
      if (this.actionType == ShopManager.ShopAction.BUY) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_BUY_NAME.toString() : configuredName).replace("%item%", ItemUtils.formatItemName(this.itemStack, this.player));
      } else if (this.actionType == ShopManager.ShopAction.SELL) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_SELL_NAME.toString() : configuredName).replace("%item%", ItemUtils.formatItemName(this.itemStack, this.player));
      }

      inventoryTitle = ChatUtils.fixColors(PlaceholderUtils.apply(this.player, inventoryTitle, this.createAmountPlaceholders(this.getItemAmount())));
      if (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9) && inventoryTitle.length() > 26) {
         inventoryTitle = inventoryTitle.substring(0, 26);
      }

      Inventory inventory = (new AmountSelectorMenuInventoryHolder(settings.getRows() * 9, inventoryTitle)).getInventory();
      this.setInventory(inventory);
      this.rebuildInventoryLayout();
   }

   public void setItemAmount(PlayerData playerData, int amount) {
      playerData.setLastGuiClick(System.currentTimeMillis());
      this.itemStack = this.itemStack.clone();
      this.itemStack.setAmount(amount);
      this.updateAmountSelectorPlaceholderContext();
      this.rebuildInventoryLayout();
      this.player.updateInventory();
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

   private void rebuildInventoryLayout() {
      if (this.inventory == null) {
         return;
      }

      this.inventory.clear();
      MenuWithItemSettings settings = Settings.amountSelectionGUISettings;
      this.renderConfiguredStaticItems(settings, this.inventory);
      this.renderPersistentButtons(settings, this.inventory);
      this.inventory.setItem(settings.getItemSlot(), this.itemStack.clone());

      for(int slot = 0; slot < this.inventory.getSize(); ++slot) {
         if (this.inventory.getItem(slot) == null || this.inventory.getItem(slot).getType() == Material.AIR) {
            this.inventory.setItem(slot, this.applyViewerPlaceholders(settings.getFillItem()));
         }
      }

      this.renderDynamicAmountButtons(this.getItemAmount(), this.getMaxStackSize());
      this.handleAmountChange(this.getItemAmount());
   }

   private void renderPersistentButtons(MenuWithItemSettings settings, Inventory inventory) {
      this.renderButtonIfAllowed(settings.getButton("confirm"), inventory);
      this.renderButtonIfAllowed(settings.getButton("cancel"), inventory);
      if (this.actionType == ShopManager.ShopAction.BUY && (this.shopItem.getType() == ShopItemType.ITEM || this.shopItem.getType() == ShopItemType.COMMAND)) {
         if (Settings.enableBuyMoreGUI && this.shopItem.isEnableBuyMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.buymore")) {
            this.renderButtonIfAllowed(settings.getButton("buyMore"), inventory);
         }
      } else if (this.actionType == ShopManager.ShopAction.SELL && this.shopItem.getType() != ShopItemType.COMMAND) {
         if (Settings.enableSellMoreGUI && this.shopItem.isEnableSellMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.sellmore")) {
            this.renderButtonIfAllowed(settings.getButton("sellMore"), inventory);
         }

         if (Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll()) {
            this.renderButtonIfAllowed(settings.getButton("sellAll"), inventory);
         }
      }
   }

   private void renderDynamicAmountButtons(int amount, int maxStackSize) {
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("set1"), amount > 1);
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("remove1"), amount > 1);
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("remove10"), amount > 10);
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("add1"), amount < maxStackSize);
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("add10"), amount <= maxStackSize - 10);
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("set16"), maxStackSize == 16 && amount < 16);
      this.renderControlButton(Settings.amountSelectionGUISettings.getButton("set64"), maxStackSize == 64 && amount < 64);
   }

   private void renderControlButton(GuiButton button, boolean active) {
      if (active && this.canRenderButton(button)) {
         this.renderButton(button, this.inventory);
      }
   }

   private void handleAmountChange(int amount) {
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
               sellAllLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(this.player, sellAllLore.get(index), Collections.singletonMap("%sell%", "-"))));
            } else {
               sellAllLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(this.player, sellAllLore.get(index), Collections.singletonMap("%sell%", ChatUtils.formatCurrencyString(this.shop, sellAllPrice)))));
            }
         }

         sellAllMeta.setLore(sellAllLore);
         this.inventory.getItem(Settings.amountSelectionGUISettings.getButton("sellAll").getSlot()).setItemMeta(sellAllMeta);
      }

      this.refreshSlotActions();
   }

   private boolean canRenderButton(GuiButton button) {
      if (button == null) {
         return false;
      }

      for(int slot : button.getSlots()) {
         Integer customPriority = Settings.amountSelectionGUISettings.getCustomItemPriority(slot);
         if (customPriority != null && Settings.amountSelectionGUISettings.hasCustomItemAt(slot) && customPriority <= button.getPriority()) {
            return false;
         }
      }

      return true;
   }

   private void renderButtonIfAllowed(GuiButton button, Inventory inventory) {
      if (this.canRenderButton(button)) {
         this.renderButton(button, inventory);
      }
   }

   /** @deprecated */
   @Deprecated
   public int getMaxStackSize() {
      return this.shopItem.getMaxStackSize();
   }

   private void refreshSlotActions() {
      int amount = this.getItemAmount();
      int maxStackSize = this.getMaxStackSize();
      this.resetActions();
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("confirm"), "confirm", true);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("cancel"), "cancel", true);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("set1"), "set1", amount > 1);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("remove10"), "remove10", amount > 10);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("remove1"), "remove1", amount > 1);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("add1"), "add1", amount < maxStackSize);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("add10"), "add10", amount <= maxStackSize - 10);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("set16"), "set16", maxStackSize == 16 && amount < 16);
      this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("set64"), "set64", maxStackSize == 64 && amount < 64);
      if (Settings.amountSelectionGUISettings.getButton("sellAll") != null) {
         this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("sellAll"), "sellAll", this.actionType == ShopManager.ShopAction.SELL && Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll());
      }

      if (Settings.amountSelectionGUISettings.getButton("buyMore") != null) {
         this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("buyMore"), "buyMore", this.actionType == ShopManager.ShopAction.BUY && Settings.enableBuyMoreGUI && this.shopItem.isEnableBuyMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.buymore"));
      }

      if (Settings.amountSelectionGUISettings.getButton("sellMore") != null) {
         this.registerButtonActionIfVisible(Settings.amountSelectionGUISettings.getButton("sellMore"), "sellMore", this.actionType == ShopManager.ShopAction.SELL && Settings.enableSellMoreGUI && this.shopItem.isEnableSellMoreGUI() && this.shopItem.getType() != ShopItemType.COMMAND && PermissionManager.hasPermission(this.player, "zaminshop.sellmore"));
      }

      for(Map.Entry<Integer, ItemStack> entry : Settings.amountSelectionGUISettings.getCustomItemsBySlot().entrySet()) {
         if (this.hasAction(entry.getKey())) {
            continue;
         }

         this.registerAction(entry.getKey(), "configured:" + entry.getKey());
         Map<String, List<String>> actions = Settings.amountSelectionGUISettings.getCustomClickActions(entry.getKey());
         if (actions != null && !actions.isEmpty()) {
            this.registerConfiguredClickActions(entry.getKey(), actions);
         }
      }
   }

   private void registerButtonActionIfVisible(GuiButton button, String actionId, boolean active) {
      if (active && button != null && this.canRenderButton(button)) {
         this.registerAction(button.getSlot(), actionId);
      }
   }

   private void renderConfiguredStaticItems(MenuWithItemSettings settings, Inventory inventory) {
      for(Map.Entry<Integer, ItemStack> entry : settings.getCustomItemsBySlot().entrySet()) {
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

      return ItemUtils.applyViewerPlaceholders(this.player, itemStack.clone(), this.createAmountPlaceholders(this.getItemAmount()));
   }

   private Map<String, String> createAmountPlaceholders(int amount) {
      Map<String, String> placeholders = new HashMap<>();
      placeholders.put("%amount%", String.valueOf(Math.max(1, amount)));
      placeholders.put("%quantity%", String.valueOf(Math.max(1, amount)));
      if (this.shopItem != null && this.shop != null) {
         placeholders.put("%buy%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getBuyPriceForAmount(this.player, Math.max(1, amount))));
         placeholders.put("%sell%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, Math.max(1, amount))));
      }

      return placeholders;
   }

   private void updateAmountSelectorPlaceholderContext() {
      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getPlaceholderContextService() != null) {
         plugin.getPlaceholderContextService().updateAmountSelectorContext(this.player, this.shopItem, this.getItemAmount());
      }
   }
}


