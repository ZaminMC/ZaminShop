package net.zaminmc.zaminshop.gui.menu;

import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.gui.element.button.GuiButton;
import net.zaminmc.zaminshop.inventory.BulkAmountSelectorMenuInventoryHolder;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.config.menu.MenuSettings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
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
   private final ConfiguredStatefulMenuItemRenderer statefulItemRenderer;
   private final MenuDiagnostics diagnostics;
   private final ZMenuRequirementEvaluator requirementEvaluator;
   private final MenuPlaceholderContextBuilder placeholderContextBuilder;

   public BulkAmountSelectorMenu(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop, ShopManager.ShopAction shopAction, ShopItem shopItem, ItemStack itemStack, MenuSettings menuSettings, String menuId) {
      super(player, playerData, type, shop);
      this.shopAction = shopAction;
      this.shopItem = shopItem;
      this.itemStack = itemStack == null ? null : itemStack.clone();
      this.menuSettings = menuSettings;
      this.statefulItemRenderer = new ConfiguredStatefulMenuItemRenderer(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.diagnostics = new MenuDiagnostics(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.requirementEvaluator = new ZMenuRequirementEvaluator(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance());
      this.resolvedMenuId = menuId == null || menuId.trim().isEmpty() ? (type == MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL ? "bulk-sell" : "bulk-buy") : menuId;
      this.setPrimaryContextShopItem(shopItem);
      this.setPrimaryContextAmount(this.itemStack == null ? 1 : Math.max(1, this.itemStack.getAmount()));
      this.setPrimaryContextAction(shopAction);
      this.setMenuId(this.resolvedMenuId);
      if (net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance() != null && net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry() != null) {
         net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition definition = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance().getMenuRegistry().get(this.resolvedMenuId);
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
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();
      this.renderConfiguredStaticItems(inventory, slotBinder);
      this.renderSelectedItem(inventory, slotBinder);
      this.renderButton(this.menuSettings.getButton("cancel"), inventory, slotBinder);
      if (this.shopAction == ShopManager.ShopAction.BUY) {
         for(GuiButton button : this.menuSettings.getButtons("buy")) {
            if (this.menuSettings.isReplaceButtonsType()) {
               button.replaceFromItem(this.itemStack);
            }

            button.replacePlaceholder("%buy%", ChatUtils.formatCurrencyString(this.shopItem.getShop(), this.shopItem.getBuyPriceForAmount(this.player, button.getItemQuantityValue(Settings.getMaxStackSize(this.itemStack)))));
            this.renderButton(button, inventory, slotBinder);
         }
      } else if (this.shopAction == ShopManager.ShopAction.SELL) {
         for(GuiButton button : this.menuSettings.getButtons("sell")) {
            if (this.menuSettings.isReplaceButtonsType()) {
               button.replaceFromItem(this.itemStack);
            }

            button.replacePlaceholder("%sell%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, button.getItemQuantityValue(Settings.getMaxStackSize(this.itemStack)))));
            this.renderButton(button, inventory, slotBinder);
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
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();
      if (this.menuSettings.getButton("cancel") != null) {
         int slot = this.menuSettings.getButton("cancel").getSlot();
         this.registerAction(slot, "cancel");
         slotBinder.reserve(slot, this.menuSettings.getButton("cancel").getPriority());
      }

      for(GuiButton button : this.shopAction == ShopManager.ShopAction.BUY ? this.menuSettings.getButtons("buy") : this.menuSettings.getButtons("sell")) {
         int slot = button.getSlot();
         if (slotBinder.canPlace(slot, button.getPriority())) {
            this.registerAction(slot, button.getId());
            slotBinder.reserve(slot, button.getPriority());
         }
      }

      for (Map.Entry<Integer, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition> entry : this.resolveVisibleConfiguredDefinitions().entrySet()) {
         int slot = entry.getKey();
         net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition = entry.getValue();
         if (definition == null || !slotBinder.canPlace(slot, definition.getPriority())) {
            continue;
         }

         this.registerAction(slot, "configured:" + slot);
         Map<String, List<String>> actions = this.resolveDefinitionActions(slot, definition);
         if (actions != null && !actions.isEmpty()) {
            this.registerConfiguredClickActions(slot, new java.util.LinkedHashMap<String, List<String>>(actions));
         }
         if (!definition.getClickRequirements().isEmpty()) {
            this.registerConfiguredClickRequirements(slot, definition.getClickRequirements());
         }
         if (!definition.getMetadata().isEmpty()) {
            this.registerConfiguredSlotMetadata(slot, definition.getMetadata());
         }
         slotBinder.reserve(slot, definition.getPriority());
      }
   }

   private void renderConfiguredStaticItems(Inventory inventory, MenuSlotBindingService slotBinder) {
      for (Map.Entry<Integer, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition> entry : this.resolveVisibleConfiguredDefinitions().entrySet()) {
         int slot = entry.getKey();
         if (slot < 0 || slot >= inventory.getSize()) {
            continue;
         }

         net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition = entry.getValue();
         ItemStack rendered = this.renderConfiguredDefinition(definition);
         if (rendered == null) {
            ItemStack configured = this.menuSettings.getCustomItemsBySlot().get(slot);
            if (configured != null) {
               rendered = this.applyViewerPlaceholders(configured);
            }
         }

         if (rendered != null) {
            slotBinder.place(inventory, slot, definition.getPriority(), rendered);
         }
      }
   }

   private void renderSelectedItem(Inventory inventory, MenuSlotBindingService slotBinder) {
      net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition = this.menuSettings.getSelectedItemDefinition();
      if (definition == null || definition.getSlots().isEmpty() || inventory == null) {
         return;
      }

      int slot = definition.getSlots().get(0);
      if (slot < 0 || slot >= inventory.getSize()) {
         return;
      }

      java.util.Map<String, String> placeholders = this.createBulkPlaceholders();
      ItemStack rendered = this.statefulItemRenderer.render(this.player, this, this.shop, definition, placeholders);
      if (rendered == null && definition.getSourceSection() != null && definition.getItemSpec() != null) {
         rendered = ConfiguredItemRenderer.render(this.player, definition.getSourceSection(), definition.getItemSpec(), placeholders);
      }

      if (rendered != null) {
         slotBinder.place(inventory, slot, definition.getPriority(), rendered);
      }
   }

   private void renderButton(GuiButton button, Inventory inventory, MenuSlotBindingService slotBinder) {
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
            slotBinder.place(inventory, slot, button.getPriority(), this.applyViewerPlaceholders(rendered));
         }
      }
   }

   private ItemStack renderConfiguredDefinition(net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition) {
      if (definition == null) {
         return null;
      }

      java.util.Map<String, String> placeholders = this.createBulkPlaceholders();
      ItemStack rendered = this.statefulItemRenderer.render(this.player, this, this.shop, definition, placeholders);
      if (rendered != null) {
         return rendered;
      }

      if (definition.getSourceSection() == null || definition.getItemSpec() == null) {
         return null;
      }

      return ConfiguredItemRenderer.render(this.player, definition.getSourceSection(), definition.getItemSpec(), placeholders);
   }

   private ItemStack applyViewerPlaceholders(ItemStack itemStack) {
      if (itemStack == null) {
         return null;
      }

      return ItemUtils.applyViewerPlaceholders(this.player, itemStack.clone());
   }

   private java.util.Map<String, String> createBulkPlaceholders() {
      java.util.Map<String, String> placeholders = new java.util.HashMap<String, String>();
      int stackSize = Math.max(1, this.itemStack == null ? this.shopItem == null ? 1 : this.shopItem.getMaxStackSize() : Settings.getMaxStackSize(this.itemStack));
      String menuMode = this.shopAction == ShopManager.ShopAction.SELL ? "sell" : "buy";
      if (this.shopItem != null) {
         placeholders.put("%buy%", ChatUtils.formatCurrencyString(this.shopItem.getShop(), this.shopItem.getBuyPriceForAmount(this.player, stackSize)));
         placeholders.put("%sell%", ChatUtils.formatCurrencyString(this.shop, this.shopItem.getSellPriceForAmount(this.player, stackSize)));
      }
      placeholders.put("%menu-mode%", menuMode);
      placeholders.put("%zaminshop-menu-mode%", menuMode);
      placeholders.put("%selected-item-max-stack%", String.valueOf(stackSize));
      placeholders.put("%zaminshop-selected-item-max-stack%", String.valueOf(stackSize));
      return placeholders;
   }

   private net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition resolveVisibleConditionalDefinition(List<net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition> definitions) {
      net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition selected = null;
      java.util.Map<String, String> placeholders = this.createBulkPlaceholders();
      for (net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition : definitions) {
         if (!this.isDefinitionVisible(definition, placeholders)) {
            continue;
         }
         ItemStack rendered = this.statefulItemRenderer.render(this.player, this, this.shop, definition, placeholders);
         if (rendered == null) {
            continue;
         }

         if (selected == null || definition.getPriority() < selected.getPriority()) {
            selected = definition;
         }
      }

      return selected;
   }

   private Map<Integer, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition> resolveVisibleConfiguredDefinitions() {
      Map<Integer, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition> visible = new java.util.LinkedHashMap<Integer, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition>();

      for (Map.Entry<Integer, ItemStack> entry : this.menuSettings.getCustomItemsBySlot().entrySet()) {
         net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition = this.menuSettings.getCustomDefinition(entry.getKey());
         if (!this.isDefinitionVisible(definition, this.createBulkPlaceholders())) {
            continue;
         }

         this.selectVisibleDefinition(visible, entry.getKey(), definition);
      }


      return visible;
   }

   private void selectVisibleDefinition(Map<Integer, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition> visible, int slot, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition candidate) {
      if (slot < 0 || candidate == null) {
         return;
      }

      net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition existing = visible.get(slot);
      if (existing == null || candidate.getPriority() < existing.getPriority()) {
         visible.put(slot, candidate);
      }
   }

   private Map<String, List<String>> resolveDefinitionActions(int slot, net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition) {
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

      Map<String, List<String>> customActions = this.menuSettings.getCustomClickActions(slot);
      return customActions == null ? java.util.Collections.<String, List<String>>emptyMap() : customActions;
   }

   private boolean isDefinitionVisible(net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition definition, java.util.Map<String, String> placeholders) {
      if (definition == null) {
         return true;
      }

      return this.requirementEvaluator.test(this.player, definition.getViewRequirement(), this.placeholderContextBuilder.createContext(this.player, this, this.shop, this.shopItem, placeholders));
   }
}
