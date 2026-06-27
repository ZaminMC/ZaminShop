package com.zamin.zaminshop.gui.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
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
   private int selectedAmount;
   private List<String> originalLore;
   private final MenuWithItemSettings menuSettings;
   private final ConfiguredStatefulMenuItemRenderer statefulItemRenderer;

   public AmountSelectorMenu(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop, ShopManager.ShopAction actionType, ShopItem shopItem, ItemStack itemStack, MenuWithItemSettings menuSettings) {
      super(player, playerData, type, shop);
      this.actionType = actionType;
      this.shopItem = shopItem;
      this.itemStack = itemStack == null ? null : itemStack.clone();
      this.menuSettings = menuSettings == null ? new MenuWithItemSettings("amount-selector") : menuSettings;
      this.statefulItemRenderer = new ConfiguredStatefulMenuItemRenderer(com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      if (this.itemStack != null) {
         this.selectedAmount = Math.max(1, shopItem.getOriginalStackSize());
         this.itemStack.setAmount(Math.min(this.selectedAmount, shopItem.getMaxStackSize()));
      } else {
         this.selectedAmount = 1;
      }
      String resolvedMenuId = shop == null || com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance() == null ? "amount-selector" : com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getShopManager().getAmountSelectorMenuId(shop);
      this.setMenuId(resolvedMenuId);
      if (com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance() != null && com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry() != null && com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get(resolvedMenuId) != null) {
         this.setCloseActions(com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get(resolvedMenuId).getCloseActions());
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
      MenuWithItemSettings settings = this.menuSettings;
      this.updateAmountSelectorPlaceholderContext();
      String inventoryTitle = "";
      String configuredName = settings.getName();
      String displayName = this.resolveDisplayItemName();
      if (this.actionType == ShopManager.ShopAction.BUY) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_BUY_NAME.toString() : configuredName).replace("%item%", displayName);
      } else if (this.actionType == ShopManager.ShopAction.SELL) {
         inventoryTitle = (configuredName == null || configuredName.trim().isEmpty() ? Lang.DIALOG_AMOUNTSELECTION_SELL_NAME.toString() : configuredName).replace("%item%", displayName);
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
      this.selectedAmount = Math.max(1, amount);
      this.itemStack = this.itemStack.clone();
      this.itemStack.setAmount(Math.min(this.selectedAmount, Math.max(1, this.itemStack.getMaxStackSize())));
      this.updateAmountSelectorPlaceholderContext();
      this.rebuildInventoryLayout();
      this.player.updateInventory();
   }

   public void refreshDisplay() {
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
      return this.selectedAmount;
   }

   private void rebuildInventoryLayout() {
      if (this.inventory == null) {
         return;
      }

      this.inventory.clear();
      MenuWithItemSettings settings = this.menuSettings;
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
         if (Settings.enableBuyMoreGUI && this.shopItem.isEnableBuyMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.player.buy-more")) {
            this.renderButtonIfAllowed(settings.getButton("buyMore"), inventory);
         }
      } else if (this.actionType == ShopManager.ShopAction.SELL && this.shopItem.getType() != ShopItemType.COMMAND) {
         if (Settings.enableSellMoreGUI && this.shopItem.isEnableSellMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.player.sell-more")) {
            this.renderButtonIfAllowed(settings.getButton("sellMore"), inventory);
         }

         if (Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll()) {
            this.renderButtonIfAllowed(settings.getButton("sellAll"), inventory);
         }
      }
   }

   private void renderDynamicAmountButtons(int amount, int maxStackSize) {
      int allowedMax = this.resolveSelectableMaxAmount(maxStackSize);
      this.renderControlButton(this.menuSettings.getButton("set1"), amount > 1);
      this.renderControlButton(this.menuSettings.getButton("remove1"), amount > 1);
      this.renderControlButton(this.menuSettings.getButton("remove10"), amount > 10);
      this.renderControlButton(this.menuSettings.getButton("add1"), amount < allowedMax);
      this.renderControlButton(this.menuSettings.getButton("add10"), amount <= allowedMax - 10);
      this.renderControlButton(this.menuSettings.getButton("set16"), allowedMax >= 16 && amount < 16);
      this.renderControlButton(this.menuSettings.getButton("set64"), allowedMax >= 64 && amount < 64);

      for(Map.Entry<Integer, ItemStack> entry : this.menuSettings.getCustomItemsBySlot().entrySet()) {
         ZMenuItemDefinition definition = this.menuSettings.getCustomDefinition(entry.getKey());
         if (!isAmountControlDefinition(definition)) {
            continue;
         }

         if (this.isAmountControlVisible(definition, amount, maxStackSize)) {
            this.inventory.setItem(entry.getKey(), this.applyViewerPlaceholders(entry.getValue()));
         }
      }
   }

   private void renderControlButton(GuiButton button, boolean active) {
      if (active && this.canRenderButton(button)) {
         this.renderButton(button, this.inventory);
      }
   }

   private void handleAmountChange(int amount) {
      if (this.actionType == ShopManager.ShopAction.BUY || this.actionType == ShopManager.ShopAction.SELL) {
         boolean buyAction = this.actionType == ShopManager.ShopAction.BUY;
         ItemStack selectedItem = this.inventory.getItem(this.menuSettings.getItemSlot());
         if (selectedItem == null || selectedItem.getType() == Material.AIR) {
            selectedItem = this.itemStack.clone();
            this.inventory.setItem(this.menuSettings.getItemSlot(), selectedItem);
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
         this.inventory.setItem(this.menuSettings.getItemSlot(), selectedItem);
         GuiButton confirmButton = this.menuSettings.getButton("confirm");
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

      if (this.actionType == ShopManager.ShopAction.SELL && Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll() && this.menuSettings.getButton("sellAll") != null && this.menuSettings.getButton("sellAll").getSlot() > 0) {
         int sellableStacks = 0;
         double sellAllPrice;
         if (Settings.allowAllSellAllStackSizes) {
            sellAllPrice = this.shopItem.getSellPrice(this.player) / (double)this.shopItem.getOriginalStackSize() * (double)InventoryUtils.getPlayersItemAmount(this.player, this.getItemStack(), this.shopItem.isCompareMeta(), this.shopItem.isCompareModel(), this.shopItem.isCompareDamage(), this.shopItem.isCompareNbt(), this.shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9));
         } else {
            sellableStacks = InventoryUtils.getPlayersItemAmount(this.player, this.getItemStack(), this.shopItem.isCompareMeta(), this.shopItem.isCompareModel(), this.shopItem.isCompareDamage(), this.shopItem.isCompareNbt(), this.shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) / this.getItemStack().getAmount();
            sellAllPrice = this.shopItem.getSellPrice(this.player) * (double)this.getItemStack().getAmount() / (double)this.shopItem.getOriginalStackSize() * (double)sellableStacks;
         }

         ItemMeta sellAllMeta = this.inventory.getItem(this.menuSettings.getButton("sellAll").getSlot()).getItemMeta();
         List<String> sellAllLore = new ArrayList<>(Settings.shopItemLoreFormatItemSellGUISellAll);

         for(int index = 0; index < sellAllLore.size(); ++index) {
            if (!Settings.allowAllSellAllStackSizes && sellableStacks <= 0) {
               sellAllLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(this.player, sellAllLore.get(index), Collections.singletonMap("%sell%", "-"))));
            } else {
               sellAllLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(this.player, sellAllLore.get(index), Collections.singletonMap("%sell%", ChatUtils.formatCurrencyString(this.shop, sellAllPrice)))));
            }
         }

         sellAllMeta.setLore(sellAllLore);
         this.inventory.getItem(this.menuSettings.getButton("sellAll").getSlot()).setItemMeta(sellAllMeta);
      }

      this.refreshSlotActions();
   }

   private boolean canRenderButton(GuiButton button) {
      if (button == null) {
         return false;
      }

      for(int slot : button.getSlots()) {
         Integer customPriority = this.menuSettings.getCustomItemPriority(slot);
         if (customPriority != null && this.menuSettings.hasCustomItemAt(slot) && customPriority <= button.getPriority()) {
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

   private int getMaxStackSize() {
      return this.shopItem.getMaxStackSize();
   }

   private void refreshSlotActions() {
      int amount = this.getItemAmount();
      int maxStackSize = this.resolveSelectableMaxAmount(this.getMaxStackSize());
      this.resetActions();
      this.registerButtonActionIfVisible(this.menuSettings.getButton("confirm"), "confirm", true);
      this.registerButtonActionIfVisible(this.menuSettings.getButton("cancel"), "cancel", true);
      if (this.menuSettings.getButton("sellAll") != null) {
         this.registerButtonActionIfVisible(this.menuSettings.getButton("sellAll"), "sellAll", this.actionType == ShopManager.ShopAction.SELL && Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll());
      }

      if (this.menuSettings.getButton("buyMore") != null) {
         this.registerButtonActionIfVisible(this.menuSettings.getButton("buyMore"), "buyMore", this.actionType == ShopManager.ShopAction.BUY && Settings.enableBuyMoreGUI && this.shopItem.isEnableBuyMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.player.buy-more"));
      }

      if (this.menuSettings.getButton("sellMore") != null) {
         this.registerButtonActionIfVisible(this.menuSettings.getButton("sellMore"), "sellMore", this.actionType == ShopManager.ShopAction.SELL && Settings.enableSellMoreGUI && this.shopItem.isEnableSellMoreGUI() && this.shopItem.getType() != ShopItemType.COMMAND && PermissionManager.hasPermission(this.player, "zaminshop.player.sell-more"));
      }

      for(Map.Entry<Integer, ItemStack> entry : this.menuSettings.getCustomItemsBySlot().entrySet()) {
         ZMenuItemDefinition definition = this.menuSettings.getCustomDefinition(entry.getKey());
         if (isAmountControlDefinition(definition)) {
            if (this.isAmountControlVisible(definition, amount, maxStackSize)) {
               this.registerAction(entry.getKey(), "amount-control:" + entry.getKey());
            }
            continue;
         }

         if (this.hasAction(entry.getKey())) {
            continue;
         }

         this.registerAction(entry.getKey(), "configured:" + entry.getKey());
         Map<String, List<String>> actions = this.menuSettings.getCustomClickActions(entry.getKey());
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
            com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition definition = settings.getCustomDefinition(slot);
            if (isAmountControlDefinition(definition)) {
               continue;
            }

            ItemStack rendered = definition == null ? null : this.statefulItemRenderer.render(this.player, this, this.shop, definition, this.createAmountPlaceholders(this.resolveDisplayedAmount()));
            inventory.setItem(slot, rendered == null ? this.applyViewerPlaceholders(entry.getValue()) : rendered);
         }
      }
   }

   private boolean isAmountControlVisible(ZMenuItemDefinition definition, int currentAmount, int maxStackSize) {
      if (!isAmountControlDefinition(definition)) {
         return false;
      }

      String action = normalizeAmountControlAction(definition.getStringMetadata("amount-action"));
      int value = resolveAmountControlValue(definition);
      if (value < 1) {
         return false;
      }

      if ("SET".equals(action)) {
         return value <= maxStackSize && value != currentAmount;
      }
      if ("ADD".equals(action)) {
         return currentAmount + value <= maxStackSize;
      }
      if ("REMOVE".equals(action)) {
         return currentAmount - value >= 1;
      }

      return false;
   }

   public ZMenuItemDefinition getAmountControlDefinition(int slot) {
      ZMenuItemDefinition definition = this.menuSettings.getCustomDefinition(slot);
      return isAmountControlDefinition(definition) ? definition : null;
   }

   public static boolean isAmountControlDefinition(ZMenuItemDefinition definition) {
      return definition != null && "AMOUNT_CONTROL".equalsIgnoreCase(definition.getType());
   }

   public static String normalizeAmountControlAction(String action) {
      return action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
   }

   public static int resolveAmountControlValue(ZMenuItemDefinition definition) {
      if (definition == null) {
         return -1;
      }

      Object rawValue = definition.getMetadata().get("amount-value");
      if (rawValue instanceof Number) {
         return ((Number)rawValue).intValue();
      }

      String configuredValue = definition.getStringMetadata("amount-value");
      if (configuredValue == null || configuredValue.trim().isEmpty()) {
         configuredValue = definition.getStringMetadata("amount");
      }

      if (configuredValue == null || configuredValue.trim().isEmpty()) {
         return -1;
      }

      try {
         return Integer.parseInt(configuredValue.trim());
      } catch (NumberFormatException ignored) {
         return -1;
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
      com.zamin.zaminshop.service.input.MenuInputService inputService = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance() == null ? null : com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuInputService();
      com.zamin.zaminshop.service.input.MenuInputService.AmountInputView inputView = inputService == null
         ? com.zamin.zaminshop.service.input.MenuInputService.AmountInputView.empty("&7None", "&c-1", "&cLimit exceeded", "REDSTONE_BLOCK", "REDSTONE_BLOCK", true, 1)
         : inputService.describeAmountInput(this.player, this.shop, this.shopItem, this.actionType);
      int displayAmount = this.resolveDisplayedAmount();
      placeholders.put("%amount%", String.valueOf(Math.max(1, amount)));
      placeholders.put("%quantity%", String.valueOf(Math.max(1, amount)));
      placeholders.put("%input%", inputView.getDisplayValue());
      placeholders.put("%amount_input%", inputView.getDisplayValue());
      placeholders.put("%max%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%max_buyable%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%amount_max%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%zaminshop_max_buyable%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%currency%", this.resolveCurrencyDisplayName());
      if (this.shopItem != null && this.shop != null) {
         placeholders.put("%buy%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getBuyPriceForAmount(this.player, Math.max(1, displayAmount))));
         placeholders.put("%sell%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, Math.max(1, displayAmount))));
         placeholders.put("%cost%", this.resolveActionPrice(displayAmount));
      }

      return placeholders;
   }

   private void updateAmountSelectorPlaceholderContext() {
      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getPlaceholderContextService() != null) {
         plugin.getPlaceholderContextService().updateAmountSelectorContext(this.player, this.shopItem, this.getItemAmount());
         if (plugin.getMenuInputService() != null) {
            com.zamin.zaminshop.service.input.MenuInputService.AmountInputView inputView = plugin.getMenuInputService().describeAmountInput(this.player, this.shop, this.shopItem, this.actionType);
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "amount_input", inputView.getDisplayValue());
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "max", String.valueOf(inputView.getMaxAllowed()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "max_buyable", String.valueOf(inputView.getMaxAllowed()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "amount_max", String.valueOf(inputView.getMaxAllowed()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "currency", this.resolveCurrencyDisplayName());
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "cost", this.resolveActionPrice(this.resolveDisplayedAmount()));
         }
      }
   }

   public MenuWithItemSettings getMenuSettings() {
      return this.menuSettings;
   }

   public ItemStack getDisplayItem() {
      return this.shopItem == null ? this.itemStack : this.shopItem.getPlaceholder() == null ? this.shopItem.getItem() : this.shopItem.getPlaceholder();
   }

   public int resolveSelectableMaxAmount() {
      return this.resolveSelectableMaxAmount(this.getMaxStackSize());
   }

   public int resolveDisplayedAmount() {
      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin == null || plugin.getMenuInputService() == null) {
         return this.getItemAmount();
      }

      Integer selectedAmount = plugin.getMenuInputService().getSelectedAmount(this.player, this.shop, this.shopItem, this.actionType);
      return selectedAmount == null ? this.getItemAmount() : Math.max(1, selectedAmount.intValue());
   }

   public String resolveCurrencyDisplayName() {
      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin == null || plugin.getCurrencySelectionTemplate() == null || this.shopItem == null || plugin.getCurrencySelectionService() == null) {
         return this.shop == null || this.shop.getEconomyProvider() == null ? "" : this.shop.getEconomyProvider().getName();
      }

      String providerId = plugin.getCurrencySelectionService().getSelectedProvider(this.player, this.shopItem, this.actionType);
      if ((providerId == null || providerId.trim().isEmpty()) && this.shopItem.getCurrencyProviderId() != null && !this.shopItem.getCurrencyProviderId().trim().isEmpty()) {
         providerId = this.shopItem.getCurrencyProviderId();
      }
      if ((providerId == null || providerId.trim().isEmpty()) && this.shop != null && !this.shop.getCurrencyProviderIds().isEmpty()) {
         providerId = this.shop.getCurrencyProviderIds().get(0);
      }

      if (providerId == null || providerId.trim().isEmpty()) {
         return this.shop == null || this.shop.getEconomyProvider() == null ? "" : this.shop.getEconomyProvider().getName();
      }

      String displayName = plugin.getCurrencySelectionTemplate().getProviderStyle(providerId).getDisplayName();
      return displayName == null || displayName.trim().isEmpty() ? providerId : displayName;
   }

   public String resolveActionPrice(int amount) {
      if (this.shop == null || this.shopItem == null) {
         return "";
      }

      int resolvedAmount = Math.max(1, amount);
      double price = this.actionType == ShopManager.ShopAction.SELL
         ? this.shopItem.getSellPriceForAmount(this.player, resolvedAmount)
         : this.shopItem.getBuyPriceForAmount(this.player, resolvedAmount);
      return ChatUtils.formatCurrencyString(this.shop, price);
   }

   private int resolveSelectableMaxAmount(int stackMax) {
      com.zamin.zaminshop.bootstrap.ZaminShopPlugin plugin = com.zamin.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      int allowedMax = Math.max(1, stackMax);
      if (plugin != null && plugin.getMenuInputService() != null) {
         allowedMax = plugin.getMenuInputService().getMaxAllowedAmount(this.player, this.shop, this.shopItem, this.actionType);
      }
      return Math.max(1, allowedMax);
   }

   private String resolveDisplayItemName() {
      String displayName = this.resolveDisplayName(this.itemStack);
      if (displayName != null) {
         return displayName;
      }

      if (this.shopItem != null) {
         displayName = this.resolveDisplayName(this.shopItem.getPlaceholder());
         if (displayName != null) {
            return displayName;
         }

         displayName = this.resolveDisplayName(this.shopItem.getItem());
         if (displayName != null) {
            return displayName;
         }
      }

      return ItemUtils.formatItemName(this.itemStack, this.player);
   }

   private String resolveDisplayName(ItemStack stack) {
      if (stack == null) {
         return null;
      }

      ItemMeta itemMeta = stack.getItemMeta();
      if (itemMeta != null && itemMeta.hasDisplayName()) {
         String name = ChatUtils.fixColors(itemMeta.getDisplayName());
         if (name != null) {
            String plain = org.bukkit.ChatColor.stripColor(name);
            return plain == null || plain.trim().isEmpty() ? " " : name;
         }
      }

      String formatted = ItemUtils.formatItemName(stack, this.player);
      return formatted == null || formatted.trim().isEmpty() ? null : formatted;
   }
}
