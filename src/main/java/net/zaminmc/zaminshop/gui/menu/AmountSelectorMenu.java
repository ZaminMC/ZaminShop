package net.zaminmc.zaminshop.gui.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.gui.element.button.GuiButton;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.inventory.AmountSelectorMenuInventoryHolder;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.config.menu.MenuWithItemSettings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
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
   private final MenuDiagnostics diagnostics;
   private final ZMenuRequirementEvaluator requirementEvaluator;
   private final MenuPlaceholderContextBuilder placeholderContextBuilder;

   public AmountSelectorMenu(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop, ShopManager.ShopAction actionType, ShopItem shopItem, ItemStack itemStack, MenuWithItemSettings menuSettings) {
      super(player, playerData, type, shop);
      this.actionType = actionType;
      this.shopItem = shopItem;
      this.itemStack = this.resolvePreviewStack(itemStack, shopItem);
      this.menuSettings = menuSettings == null ? new MenuWithItemSettings("amount-selector") : menuSettings;
      this.statefulItemRenderer = new ConfiguredStatefulMenuItemRenderer(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.diagnostics = new MenuDiagnostics(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.requirementEvaluator = new ZMenuRequirementEvaluator(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.setPrimaryContextShopItem(shopItem);
      this.setPrimaryContextAction(actionType);
      if (this.itemStack != null) {
         this.selectedAmount = Math.max(1, shopItem.getOriginalStackSize());
         this.itemStack.setAmount(Math.min(this.selectedAmount, this.resolvePreviewStackCap()));
      } else {
         this.selectedAmount = 1;
      }
      this.setPrimaryContextAmount(this.selectedAmount);
      String resolvedMenuId = shop == null || net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance() == null ? "amount-selector" : net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getShopManager().getAmountSelectorMenuId(shop);
      this.setMenuId(resolvedMenuId);
      if (net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance() != null && net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry() != null && net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get(resolvedMenuId) != null) {
         this.setCloseActions(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get(resolvedMenuId).getCloseActions());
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
      this.setPrimaryContextAmount(this.selectedAmount);
      this.itemStack = this.itemStack.clone();
      this.itemStack.setAmount(Math.min(this.selectedAmount, this.resolvePreviewStackCap()));
      net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getMenuInputService() != null) {
         plugin.getMenuInputService().setSelectedAmount(this.player, this.shop, this.shopItem, this.actionType, this.selectedAmount);
      }
      this.updateAmountSelectorPlaceholderContext();
      this.rebuildInventoryLayout();
      this.player.updateInventory();
   }

   public void refreshDisplay() {
      if (this.player == null || this.inventory == null || this.playerData == null || this.closed) {
         return;
      }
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
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();
      this.renderConfiguredStaticItems(settings, this.inventory, slotBinder);
      this.renderSelectedItem(settings, slotBinder);

      for(int slot = 0; slot < this.inventory.getSize(); ++slot) {
         if (this.inventory.getItem(slot) == null || this.inventory.getItem(slot).getType() == Material.AIR) {
            this.inventory.setItem(slot, this.applyViewerPlaceholders(settings.getFillItem()));
         }
      }

      int quickControlMax = this.resolveAmountControlMaxAmount();
      this.renderDynamicAmountButtons(this.getItemAmount(), quickControlMax, slotBinder);
      this.handleAmountChange(this.getItemAmount());
   }

   private void renderPersistentButtons(MenuWithItemSettings settings, Inventory inventory, MenuSlotBindingService slotBinder) {
      this.renderButtonIfAllowed(settings.getButton("confirm"), inventory, slotBinder);
      this.renderButtonIfAllowed(settings.getButton("cancel"), inventory, slotBinder);
      if (this.actionType == ShopManager.ShopAction.BUY && (this.shopItem.getType() == ShopItemType.ITEM || this.shopItem.getType() == ShopItemType.COMMAND)) {
         if (Settings.enableBuyMoreGUI && this.shopItem.isEnableBuyMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.player.buy-more")) {
            this.renderButtonIfAllowed(settings.getButton("buyMore"), inventory, slotBinder);
         }
      } else if (this.actionType == ShopManager.ShopAction.SELL && this.shopItem.getType() != ShopItemType.COMMAND) {
         if (Settings.enableSellMoreGUI && this.shopItem.isEnableSellMoreGUI() && PermissionManager.hasPermission(this.player, "zaminshop.player.sell-more")) {
            this.renderButtonIfAllowed(settings.getButton("sellMore"), inventory, slotBinder);
         }

         if (Settings.enableSellGUISellAll && this.shop.isEnableSellGUISellAll()) {
            this.renderButtonIfAllowed(settings.getButton("sellAll"), inventory, slotBinder);
         }
      }
   }

   private void renderDynamicAmountButtons(int amount, int maxStackSize, MenuSlotBindingService slotBinder) {
      Map<Integer, ZMenuItemDefinition> controlsBySlot = new java.util.LinkedHashMap<Integer, ZMenuItemDefinition>();
      for (Map.Entry<Integer, List<net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl>> entry : this.menuSettings.getAmountControlsBySlot().entrySet()) {
         this.selectConfiguredAmountControl(controlsBySlot, entry.getKey(), this.resolveVisibleAmountControl(entry.getValue(), amount, maxStackSize));
      }

      for (Map.Entry<Integer, ZMenuItemDefinition> control : controlsBySlot.entrySet()) {
         net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl configured = this.resolveAmountControlConfig(control.getKey(), control.getValue());
         if (configured != null) {
            ItemStack rendered = this.renderConfiguredDefinition(control.getValue());
            slotBinder.place(this.inventory, control.getKey(), control.getValue().getPriority(), rendered == null ? this.applyViewerPlaceholders(configured.getItemStack()) : rendered);
         }
      }
   }

   private void renderControlButton(GuiButton button, boolean active, MenuSlotBindingService slotBinder) {
      if (active && this.canRenderButton(button)) {
         this.renderButton(button, this.inventory, slotBinder);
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

   private void renderButtonIfAllowed(GuiButton button, Inventory inventory, MenuSlotBindingService slotBinder) {
      if (this.canRenderButton(button)) {
         this.renderButton(button, inventory, slotBinder);
      }
   }

   private int getMaxStackSize() {
      return this.shopItem.getMaxStackSize();
   }

   private void refreshSlotActions() {
      int amount = this.getItemAmount();
      int maxStackSize = this.resolveAmountControlMaxAmount();
      this.resetActions();
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();

      for (Map.Entry<Integer, ZMenuItemDefinition> entry : this.resolveVisibleConfiguredDefinitions().entrySet()) {
         int slot = entry.getKey();
         ZMenuItemDefinition definition = entry.getValue();
         if (definition == null || !slotBinder.canPlace(slot, definition.getPriority())) {
            continue;
         }

         slotBinder.bindConfigured(
            this,
            slot,
            "configured:" + slot,
            this.resolveDefinitionActions(slot, definition),
            definition.getClickRequirements(),
            definition.getMetadata()
         );
         slotBinder.reserve(slot, definition.getPriority());
      }

      Map<Integer, ZMenuItemDefinition> controlsBySlot = new java.util.LinkedHashMap<Integer, ZMenuItemDefinition>();
      for (Map.Entry<Integer, List<net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl>> entry : this.menuSettings.getAmountControlsBySlot().entrySet()) {
         this.selectConfiguredAmountControl(controlsBySlot, entry.getKey(), this.resolveVisibleAmountControl(entry.getValue(), amount, maxStackSize));
      }

      for (Map.Entry<Integer, ZMenuItemDefinition> control : controlsBySlot.entrySet()) {
         int slot = control.getKey();
         ZMenuItemDefinition definition = control.getValue();
         if (definition == null || !slotBinder.canPlace(slot, definition.getPriority())) {
            continue;
         }

         // Amount controls are clicked like any other configured item; their
         // [amount] click actions drive the behavior.
         slotBinder.bindConfigured(
            this,
            slot,
            "configured:" + slot,
            this.resolveDefinitionActions(slot, definition),
            definition.getClickRequirements(),
            definition.getMetadata()
         );
         slotBinder.reserve(slot, definition.getPriority());
      }
   }

   private void renderConfiguredStaticItems(MenuWithItemSettings settings, Inventory inventory, MenuSlotBindingService slotBinder) {
      for(Map.Entry<Integer, ItemStack> entry : settings.getCustomItemsBySlot().entrySet()) {
         int slot = entry.getKey();
         if (slot >= 0 && slot < inventory.getSize()) {
            net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition = settings.getCustomDefinition(slot);
            if (!this.isDefinitionVisible(definition, this.createAmountPlaceholders(this.resolveDisplayedAmount()))) {
               continue;
            }

            ItemStack rendered = this.renderConfiguredDefinition(definition);
            slotBinder.place(inventory, slot, definition == null ? Integer.MAX_VALUE : definition.getPriority(), rendered == null ? this.applyViewerPlaceholders(entry.getValue()) : rendered);
         }
      }

   }

   private ItemStack renderConfiguredDefinition(ZMenuItemDefinition definition) {
      if (definition == null) {
         return null;
      }

      Map<String, String> placeholders = this.createAmountPlaceholders(this.resolveDisplayedAmount());
      ItemStack stateful = this.statefulItemRenderer.render(this.player, this, this.shop, definition, placeholders);
      if (stateful != null) {
         return stateful;
      }

      if (definition.getSourceSection() == null || definition.getItemSpec() == null) {
         return null;
      }

      return ConfiguredItemRenderer.render(this.player, definition.getSourceSection(), definition.getItemSpec(), placeholders);
   }

   private boolean isAmountControlVisible(ZMenuItemDefinition definition, int currentAmount, int maxStackSize) {
      net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective directive = findAmountDirective(definition);
      if (directive == null) {
         return false;
      }
      if (!this.isDefinitionVisible(definition, this.createAmountPlaceholders(currentAmount))) {
         return false;
      }

      String action = directive.getVerb();
      int value = directive.getValue();
      if (value < 1) {
         return false;
      }

      boolean visible;
      if ("SET".equals(action)) {
         visible = value <= maxStackSize && value != currentAmount;
      } else if ("ADD".equals(action)) {
         visible = currentAmount < maxStackSize;
      } else if ("REMOVE".equals(action)) {
         visible = currentAmount - value >= 1;
      } else {
         visible = false;
      }

      net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin != null) {
         plugin.debug(
            "Amount selector control visibility | item="
               + (this.shopItem == null ? "unknown" : this.shopItem.getId())
               + " control="
               + definition.getId()
               + " action="
               + action
               + " value="
               + value
               + " amount="
               + currentAmount
               + " amount_max="
               + this.resolveSelectableMaxAmount()
               + " selected-item-max-stack="
               + this.resolvePreviewStackCap()
               + " amount_control_max="
               + maxStackSize
               + " visible="
               + visible
         );
      }

      return visible;
   }

   public ZMenuItemDefinition getAmountControlDefinition(int slot) {
      return this.resolveVisibleAmountControl(this.menuSettings.getAmountControls(slot), this.getItemAmount(), this.resolveAmountControlMaxAmount());
   }

   public static boolean isAmountControlDefinition(ZMenuItemDefinition definition) {
      return definition != null && "AMOUNT_CONTROL".equalsIgnoreCase(definition.getType());
   }

   /**
    * Returns the {@code [amount]} directive configured on this item's click
    * actions, or null when the item is not an amount control.
    */
   public static net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective findAmountDirective(ZMenuItemDefinition definition) {
      return net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective.fromDefinition(definition);
   }

   public static int resolveAmountControlValue(ZMenuItemDefinition definition) {
      net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective directive = findAmountDirective(definition);
      return directive == null ? -1 : directive.getValue();
   }

   private void selectConfiguredAmountControl(Map<Integer, ZMenuItemDefinition> controlsBySlot, int slot, ZMenuItemDefinition candidate) {
      if (candidate == null) {
         return;
      }

      ZMenuItemDefinition existing = controlsBySlot.get(slot);
      if (existing == null || this.preferConfiguredAmountControl(candidate, existing)) {
         controlsBySlot.put(slot, candidate);
      }
   }

   private boolean preferConfiguredAmountControl(ZMenuItemDefinition candidate, ZMenuItemDefinition existing) {
      if (candidate == null) {
         return false;
      }
      if (existing == null) {
         return true;
      }
      if (candidate.getPriority() != existing.getPriority()) {
         return candidate.getPriority() < existing.getPriority();
      }
      return this.amountControlWeight(candidate) > this.amountControlWeight(existing);
   }

   private int amountControlWeight(ZMenuItemDefinition definition) {
      net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective directive = findAmountDirective(definition);
      if (directive == null) {
         return 0;
      }

      String action = directive.getVerb();
      int value = Math.max(0, directive.getValue());
      if ("SET".equals(action)) {
         return 5000 + value;
      }
      if ("ADD".equals(action)) {
         return 3000 + value;
      }
      if ("REMOVE".equals(action)) {
         return 1000 + value;
      }
      return value;
   }

   private ZMenuItemDefinition resolveVisibleAmountControl(List<net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl> configuredControls, int currentAmount, int maxStackSize) {
      ZMenuItemDefinition selected = null;
      for (net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl configured : configuredControls) {
         ZMenuItemDefinition definition = configured.getDefinition();
         if (this.isAmountControlVisible(definition, currentAmount, maxStackSize)) {
            if (selected == null || this.preferConfiguredAmountControl(definition, selected)) {
               selected = definition;
            }
         }
      }
      return selected;
   }

   private Map<Integer, ZMenuItemDefinition> resolveVisibleConfiguredDefinitions() {
      Map<Integer, ZMenuItemDefinition> visible = new java.util.LinkedHashMap<Integer, ZMenuItemDefinition>();

      for (Map.Entry<Integer, ItemStack> entry : this.menuSettings.getCustomItemsBySlot().entrySet()) {
         int slot = entry.getKey();
         ZMenuItemDefinition definition = this.menuSettings.getCustomDefinition(slot);
         if (!this.isDefinitionVisible(definition, this.createAmountPlaceholders(this.resolveDisplayedAmount()))) {
            continue;
         }

         this.selectVisibleDefinition(visible, slot, definition);
      }

      return visible;
   }

   private void selectVisibleDefinition(Map<Integer, ZMenuItemDefinition> visible, int slot, ZMenuItemDefinition candidate) {
      if (slot < 0 || candidate == null) {
         return;
      }

      ZMenuItemDefinition existing = visible.get(slot);
      if (existing == null || candidate.getPriority() < existing.getPriority()) {
         visible.put(slot, candidate);
      }
   }

   private Map<String, List<String>> resolveDefinitionActions(int slot, ZMenuItemDefinition definition) {
      Map<String, List<String>> actions = ConfiguredMenuActionResolver.resolve(
         net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance(),
         this.player,
         this.getMenuId(),
         definition,
         this,
         this.diagnostics
      );
      if (actions != null && !actions.isEmpty()) {
         return actions;
      }

      Map<String, List<String>> configured = this.menuSettings.getCustomClickActions(slot);
      return configured == null ? Collections.emptyMap() : new java.util.LinkedHashMap<String, List<String>>(configured);
   }

   private net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl resolveAmountControlConfig(int slot, ZMenuItemDefinition definition) {
      if (definition == null) {
         return null;
      }

      for (net.zaminmc.zaminshop.config.menu.MenuSettings.ConfiguredAmountControl configured : this.menuSettings.getAmountControls(slot)) {
         if (configured.getDefinition() == definition) {
            return configured;
         }
      }

      return null;
   }

   private void renderSelectedItem(MenuWithItemSettings settings, MenuSlotBindingService slotBinder) {
      if (this.itemStack == null) {
         return;
      }

      ItemStack rendered = null;
      ZMenuItemDefinition definition = settings.getSelectedItemDefinition();
      if (definition != null && this.isDefinitionVisible(definition, this.createAmountPlaceholders(this.resolveDisplayedAmount()))) {
         rendered = this.renderConfiguredDefinition(definition);
      }

      slotBinder.place(this.inventory, settings.getItemSlot(), settings.getItemPriority(), rendered == null ? this.itemStack.clone() : rendered);
   }

   private void renderButton(GuiButton button, Inventory inventory, MenuSlotBindingService slotBinder) {
      if (button == null || inventory == null) {
         return;
      }

      for(int slot : button.getSlots()) {
         if (slot < 0 || slot >= inventory.getSize()) {
            continue;
         }

         ItemStack rendered = button.getPlaceholderItemStack();
         if (rendered != null && rendered.getType() != Material.AIR) {
            slotBinder.place(inventory, slot, button.getPriority(), this.applyViewerPlaceholders(rendered));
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
      String menuMode = this.resolveMenuMode();
      int stackCap = this.resolvePreviewStackCap();
      int amountControlMax = this.resolveAmountControlMaxAmount();
      net.zaminmc.zaminshop.service.input.MenuInputService inputService = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance() == null ? null : net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuInputService();
      net.zaminmc.zaminshop.service.input.MenuInputService.AmountInputView inputView = inputService == null
         ? net.zaminmc.zaminshop.service.input.MenuInputService.AmountInputView.empty("&7None", "&c-1", "&cLimit exceeded", "REDSTONE_BLOCK", "REDSTONE_BLOCK", true, 1)
         : inputService.describeAmountInput(this.player, this.shop, this.shopItem, this.actionType);
      int displayAmount = this.resolveDisplayedAmount();
      int storageBuyable = this.resolveStorageBuyableAmount();
      placeholders.put("%amount%", String.valueOf(Math.max(1, amount)));
      placeholders.put("%quantity%", String.valueOf(Math.max(1, amount)));
      placeholders.put("%zaminshop-amount%", String.valueOf(Math.max(1, amount)));
      placeholders.put("%input%", inputView.getDisplayValue());
      placeholders.put("%amount-input%", inputView.getDisplayValue());
      placeholders.put("%max%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%max-buyable%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%amount-max%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%zaminshop-max-buyable%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%zaminshop-max-amount%", String.valueOf(inputView.getMaxAllowed()));
      placeholders.put("%storage-buyable%", String.valueOf(storageBuyable));
      placeholders.put("%zaminshop-storage-buyable%", String.valueOf(storageBuyable));
      placeholders.put("%amount-control-max%", String.valueOf(amountControlMax));
      placeholders.put("%zaminshop-amount-control-max%", String.valueOf(amountControlMax));
      placeholders.put("%menu-mode%", menuMode);
      placeholders.put("%zaminshop-menu-mode%", menuMode);
      placeholders.put("%selected-item-max-stack%", String.valueOf(stackCap));
      placeholders.put("%zaminshop-selected-item-max-stack%", String.valueOf(stackCap));
      placeholders.put("%currency%", this.resolveCurrencyDisplayName());
      if (this.shopItem != null && this.shop != null) {
         placeholders.put("%buy%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getBuyPriceForAmount(this.player, Math.max(1, displayAmount))));
         placeholders.put("%sell%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, Math.max(1, displayAmount))));
         placeholders.put("%cost%", this.resolveActionPrice(displayAmount));
      }

      return placeholders;
   }

   private void updateAmountSelectorPlaceholderContext() {
      net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getPlaceholderContextService() != null) {
         plugin.getPlaceholderContextService().updateAmountSelectorContext(this.player, this.shopItem, this.getItemAmount());
         // Register the selected item so %storage-buyable% and
         // %zaminshop_storage_buyable% compute live from the player's inventory
         // instead of a number captured during the last render.
         plugin.getPlaceholderContextService().setSelectedItemAt(this.player, this.resolveStorageReferenceItem(), this.resolvePreviewStackCap());
         if (plugin.getMenuInputService() != null) {
            net.zaminmc.zaminshop.service.input.MenuInputService.AmountInputView inputView = plugin.getMenuInputService().describeAmountInput(this.player, this.shop, this.shopItem, this.actionType);
            int amountControlMax = this.resolveAmountControlMaxAmount();
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "amount-input", inputView.getDisplayValue());
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "max", String.valueOf(inputView.getMaxAllowed()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "max-buyable", String.valueOf(inputView.getMaxAllowed()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "amount-max", String.valueOf(inputView.getMaxAllowed()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "amount-control-max", String.valueOf(amountControlMax));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "currency", this.resolveCurrencyDisplayName());
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "cost", this.resolveActionPrice(this.resolveDisplayedAmount()));
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "menu-mode", this.resolveMenuMode());
            plugin.getPlaceholderContextService().setPlayerValue(this.player, "selected-item-max-stack", String.valueOf(this.resolvePreviewStackCap()));
         }
      }
   }

   private boolean isDefinitionVisible(ZMenuItemDefinition definition, Map<String, String> placeholders) {
      if (definition == null) {
         return true;
      }

      return this.requirementEvaluator.test(this.player, definition.getViewRequirement(), this.placeholderContextBuilder.createContext(this.player, this, this.shop, this.shopItem, placeholders));
   }

   private String resolveMenuMode() {
      return this.actionType == ShopManager.ShopAction.SELL ? "sell" : "buy";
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

   public int resolveAmountControlMaxAmount() {
      return this.resolveQuickControlMaxAmount(this.resolveSelectableMaxAmount(this.getMaxStackSize()));
   }

   public int resolveDisplayedAmount() {
      return this.getItemAmount();
   }

   public String resolveCurrencyDisplayName() {
      net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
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
      net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
      int allowedMax = Math.max(1, stackMax);
      if (plugin != null && plugin.getMenuInputService() != null) {
         allowedMax = plugin.getMenuInputService().getMaxAllowedAmount(this.player, this.shop, this.shopItem, this.actionType);
      }
      return Math.max(1, allowedMax);
   }

   private int resolveQuickControlMaxAmount(int allowedMax) {
      return Math.max(1, Math.min(Math.max(1, allowedMax), this.resolvePreviewStackCap()));
   }

   private int resolveStorageBuyableAmount() {
      ItemStack storageReference = this.resolveStorageReferenceItem();
      if (this.player == null || storageReference == null || storageReference.getType() == null || storageReference.getType() == Material.AIR) {
         return 0;
      }

      return InventoryUtils.getCarryCapacity(this.player, storageReference, this.resolvePreviewStackCap());
   }

   private ItemStack resolveStorageReferenceItem() {
      if (this.shopItem != null && this.shopItem.getType() == ShopItemType.ITEM && this.shopItem.getItem() != null) {
         return this.shopItem.getItem().clone();
      }

      if (this.itemStack != null) {
         return this.itemStack.clone();
      }

      if (this.shopItem != null) {
         ItemStack placeholder = this.shopItem.getPlaceholder();
         if (placeholder != null) {
            return placeholder.clone();
         }
      }

      return null;
   }

   private ItemStack resolvePreviewStack(ItemStack clickedStack, ShopItem shopItem) {
      ItemStack resolved = clickedStack == null ? null : clickedStack.clone();
      ItemStack shopDisplay = null;
      if (shopItem != null) {
         ItemStack placeholder = shopItem.getPlaceholder();
         shopDisplay = placeholder == null ? shopItem.getItem() : placeholder;
         if (shopDisplay != null) {
            shopDisplay = shopDisplay.clone();
         }
      }

      if (resolved == null) {
         return shopDisplay;
      }

      // Menu renderers may clone decorative preview items with an effective stack cap of 1.
      // The amount selector must follow the underlying shop item stack rules instead.
      if (shopItem != null && resolved.getMaxStackSize() < Math.max(1, shopItem.getMaxStackSize()) && shopDisplay != null) {
         return shopDisplay;
      }

      return resolved;
   }

   private int resolvePreviewStackCap() {
      if (this.shopItem != null) {
         return Math.max(1, this.shopItem.getMaxStackSize());
      }

      return this.itemStack == null ? 64 : Math.max(1, this.itemStack.getMaxStackSize());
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
