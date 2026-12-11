package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElementType;
import net.zaminmc.zaminshop.gui.pagination.MenuPageState;
import net.zaminmc.zaminshop.gui.pagination.MenuPaginationService;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuContext;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.inventory.ConfiguredMenuInventoryHolder;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.text.InventoryTitleResolver;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfiguredShopMenuRenderer {
   private final ZaminShopPlugin plugin;
   private final Shop shop;
   private final ZMenuDefinition definition;
   private final ZMenuRequirementEvaluator requirementEvaluator;
   private final MenuPlaceholderContextBuilder placeholderContextBuilder;
   private final MenuPaginationService paginationService;
   private final MenuAccessPresentationService accessPresentationService;
   private final MenuDiagnostics diagnostics;
   private final ConfiguredStatefulMenuItemRenderer statefulItemRenderer;

   public ConfiguredShopMenuRenderer(ZaminShopPlugin plugin, Shop shop) {
      this.plugin = plugin;
      this.shop = shop;
      this.definition = shop == null ? null : shop.getMenuDefinition();
      this.requirementEvaluator = new ZMenuRequirementEvaluator(plugin);
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(plugin);
      this.paginationService = new MenuPaginationService();
      this.accessPresentationService = new MenuAccessPresentationService(plugin);
      this.diagnostics = new MenuDiagnostics(plugin);
      this.statefulItemRenderer = new ConfiguredStatefulMenuItemRenderer(plugin);
   }

   public Inventory render(Player player, ShopMenuSession session) {
      int page = session == null ? 1 : Math.max(1, session.getCurrentPage());
      int size = this.definition == null ? (this.shop == null ? 54 : this.shop.getSize()) : this.definition.getSize();
      Map<String, String> placeholders = this.placeholderContextBuilder.createShop(player, this.shop, page);
      String rawTitle = this.definition == null ? this.shop.getName() : firstNonBlank(this.definition.getTitle(), this.shop.getName());
      String title = (new InventoryTitleResolver((new ServerCapabilityDetector()).detect())).resolve(PlaceholderUtils.apply(player, rawTitle, placeholders));
      Inventory inventory = (new ConfiguredMenuInventoryHolder(size, ChatUtils.fixColors(title))).getInventory();
      session.resetActions();
      session.setMenuId(this.shop.getId());
      session.setCloseActions(this.definition == null ? Collections.emptyList() : this.definition.getCloseActions());
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();
      this.renderStaticItems(player, session, inventory, page, placeholders, slotBinder);
      this.renderShopItems(player, session, inventory, page, placeholders, slotBinder);
      return inventory;
   }

   private void renderStaticItems(Player player, ShopMenuSession session, Inventory inventory, int page, Map<String, String> placeholders, MenuSlotBindingService slotBinder) {
      if (this.definition == null) {
         return;
      }

      MenuPageState pageState = this.paginationService.resolveShopPage(page, this.shop.getPages());
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         String type = item.getType().toUpperCase(Locale.ROOT);
         if ("SHOP_ITEM".equals(type)) {
            continue;
         }

         if (!item.isVisibleOnPage(page)) {
            continue;
         }

         boolean showWhenUnavailable = item.getSourceSection() != null && item.getSourceSection().getBoolean("show-when-unavailable", false);
         if (!this.paginationService.shouldRenderControl(item, showWhenUnavailable, pageState)) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), this.placeholderContextBuilder.createContext(player, session, this.shop, null, placeholders))) {
            continue;
         }

         ItemStack rendered = this.compileMenuItem(player, session, item, placeholders);
         if (rendered == null) {
            continue;
         }

         Map<String, List<String>> actions = ConfiguredMenuActionResolver.resolve(this.plugin, player, this.definition.getId(), item, session, this.diagnostics);
         for(int slot : ZMenuLoader.resolveSlotsForPage(item.getSourceSection(), pageState)) {
            if (slotBinder.place(inventory, slot, item.getPriority(), rendered)) {
               slotBinder.bindConfigured(session, slot, this.resolveStaticActionId(type, slot), actions, item.getClickRequirements(), item.getMetadata());
            }
         }
      }
   }

   private void renderShopItems(Player player, ShopMenuSession session, Inventory inventory, int page, Map<String, String> placeholders, MenuSlotBindingService slotBinder) {
      Map<String, ZMenuItemDefinition> configuredItems = this.definition == null ? Collections.emptyMap() : this.definition.getItems();
      for(ShopItem shopItem : this.shop.getShopItems()) {
         if (shopItem.getPage() != page) {
            continue;
         }

         if (shopItem.getSlot() < 0 || shopItem.getSlot() >= inventory.getSize()) {
            continue;
         }

         boolean accessible = this.shop.hasAccessToItem(player, shopItem, false);
         ItemStack rendered = accessible ? this.createShopItem(player, shopItem, placeholders) : this.createLockedShopItem(player, shopItem, placeholders);
         if (rendered == null) {
            continue;
         }

         ZMenuItemDefinition definitionItem = configuredItems.get(shopItem.getId());
         int priority = definitionItem == null ? 0 : definitionItem.getPriority();
         if (!slotBinder.place(inventory, shopItem.getSlot(), priority, rendered)) {
            continue;
         }
         if (!accessible) {
            continue;
         }

         slotBinder.bindDynamic(session, shopItem.getSlot(), "shop-item:" + shopItem.getId(), shopItem, "SHOP", null, definitionItem == null ? Collections.emptyMap() : definitionItem.getClickActions(), definitionItem == null ? Collections.emptyMap() : definitionItem.getClickRequirements(), definitionItem == null ? Collections.emptyMap() : definitionItem.getMetadata());
      }
   }

   private ItemStack createShopItem(Player player, ShopItem shopItem, Map<String, String> placeholders) {
      if (shopItem.getType() == ShopItemType.SPECIAL) {
         return this.createSpecialItem(player, shopItem.getSpecialElement(), placeholders);
      }

      ItemStack display = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      display = ItemUtils.applyViewerPlaceholders(player, display, placeholders);
      this.plugin.getShopManager().applyShopLore(display, player, this.shop, shopItem, shopItem.getBuyPrice(player), shopItem.getSellPrice(player));
      return display;
   }

   private ItemStack createSpecialItem(Player player, GuiSpecialElement specialElement, Map<String, String> placeholders) {
      if (specialElement == null) {
         return null;
      }

      Map<String, String> merged = new LinkedHashMap<>(placeholders);
      if (specialElement.getType() == GuiSpecialElementType.BALANCE) {
         EconomyProvider provider = this.shop.getEconomyProvider();
         merged.put("%balance%", ChatUtils.formatCurrencyString(provider, provider.getBalance(player)));
      }

      return ItemUtils.applyViewerPlaceholders(player, specialElement.getItemStack().clone(), merged);
   }

   private ItemStack createLockedShopItem(Player player, ShopItem shopItem, Map<String, String> placeholders) {
      ItemStack display = this.createShopItem(player, shopItem, placeholders);
      if (display == null) {
         return null;
      }

      ItemMeta meta = display.getItemMeta();
      if (meta == null) {
         return display;
      }

      return this.accessPresentationService.applyLockedShopItemState(player, display, shopItem, placeholders);
   }

   private ItemStack compileConfiguredItem(Player player, ZMenuItemDefinition item, Map<String, String> placeholders) {
      return ConfiguredItemRenderer.render(player, item.getSourceSection(), item.getItemSpec(), placeholders);
   }

   private ItemStack compileMenuItem(Player player, MenuSession session, ZMenuItemDefinition item, Map<String, String> placeholders) {
      ItemStack stateful = this.statefulItemRenderer.render(player, session, this.shop, item, placeholders);
      if (stateful != null) {
         return stateful;
      }

      if (item.getItemSpec() == null) {
         return null;
      }

      return this.compileConfiguredItem(player, item, placeholders);
   }

   private static String resolveStaticActionId(String type, int slot) {
      if ("BACK".equals(type)) {
         return "back";
      }

      if ("PREVIOUS_PAGE".equals(type)) {
         return "previous-page";
      }

      if ("NEXT_PAGE".equals(type)) {
         return "next-page";
      }

      return "shop-static:" + slot;
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return "";
   }
}
