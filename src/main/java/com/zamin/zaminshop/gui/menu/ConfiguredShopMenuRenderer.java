package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElement;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElementType;
import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.inventory.ConfiguredMenuInventoryHolder;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.text.InventoryTitleResolver;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfiguredShopMenuRenderer {
   private final ZaminShopPlugin plugin;
   private final Shop shop;
   private final ZMenuDefinition definition;
   private final ZMenuRequirementEvaluator requirementEvaluator;

   public ConfiguredShopMenuRenderer(ZaminShopPlugin plugin, Shop shop) {
      this.plugin = plugin;
      this.shop = shop;
      this.definition = shop == null ? null : shop.getMenuDefinition();
      this.requirementEvaluator = new ZMenuRequirementEvaluator(plugin);
   }

   public Inventory render(Player player, ShopMenuSession session) {
      int page = session == null ? 1 : Math.max(1, session.getCurrentPage());
      int size = this.definition == null ? (this.shop == null ? 54 : this.shop.getSize()) : this.definition.getSize();
      Map<String, String> placeholders = this.createCommonPlaceholders(player, page);
      String rawTitle = this.definition == null ? this.shop.getName(page) : firstNonBlank(this.definition.getTitle(), this.shop.getName(page));
      String title = (new InventoryTitleResolver((new ServerCapabilityDetector()).detect())).resolve(PlaceholderUtils.apply(player, rawTitle, placeholders));
      Inventory inventory = (new ConfiguredMenuInventoryHolder(size, ChatUtils.fixColors(title))).getInventory();
      session.resetActions();
      session.setMenuId(this.shop.getId());
      session.setCloseActions(this.definition == null ? Collections.emptyList() : this.definition.getCloseActions());
      this.renderStaticItems(player, session, inventory, page, placeholders);
      this.renderShopItems(player, session, inventory, page, placeholders);
      return inventory;
   }

   private void renderStaticItems(Player player, ShopMenuSession session, Inventory inventory, int page, Map<String, String> placeholders) {
      if (this.definition == null) {
         return;
      }

      Map<Integer, Integer> priorities = new HashMap<>();
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         String type = item.getType().toUpperCase(Locale.ROOT);
         if ("SHOP_ITEM".equals(type)) {
            continue;
         }

         if (!item.isVisibleOnPage(page)) {
            continue;
         }

         boolean showWhenUnavailable = item.getSourceSection() != null && item.getSourceSection().getBoolean("show-when-unavailable", false);
         if ("NEXT_PAGE".equals(type) && page >= this.shop.getPages() && !showWhenUnavailable) {
            continue;
         }

         if ("PREVIOUS_PAGE".equals(type) && page <= 1 && !showWhenUnavailable) {
            continue;
         }

         if (item.getItemSpec() == null) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), new ZMenuContext(this.plugin, player, session, this.shop, null, placeholders))) {
            continue;
         }

         ItemStack rendered = this.compileConfiguredItem(player, item, placeholders);
         if (rendered == null) {
            continue;
         }

         for(int slot : item.getSlots()) {
            if (slot < 0 || slot >= inventory.getSize()) {
               continue;
            }

            Integer existingPriority = priorities.get(slot);
            if (existingPriority != null && existingPriority <= item.getPriority()) {
               continue;
            }

            inventory.setItem(slot, rendered.clone());
            priorities.put(slot, item.getPriority());
            session.registerAction(slot, this.resolveStaticActionId(type, slot));
            if (!item.getClickActions().isEmpty()) {
               session.registerConfiguredClickActions(slot, deepCopy(item.getClickActions()));
            }
         }
      }
   }

   private void renderShopItems(Player player, ShopMenuSession session, Inventory inventory, int page, Map<String, String> placeholders) {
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

         inventory.setItem(shopItem.getSlot(), rendered);
         if (!accessible) {
            continue;
         }

         session.registerContextShopItem(shopItem.getSlot(), shopItem);
         session.registerContextDynamicType(shopItem.getSlot(), "SHOP");
         session.registerAction(shopItem.getSlot(), "shop-item:" + shopItem.getId());
         ZMenuItemDefinition definitionItem = configuredItems.get(shopItem.getId());
         if (definitionItem != null && !definitionItem.getClickActions().isEmpty()) {
            session.registerConfiguredClickActions(shopItem.getSlot(), deepCopy(definitionItem.getClickActions()));
         }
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

      List<String> denyLore = this.resolvePermissionDeniedLore(shopItem);
      if (denyLore.isEmpty()) {
         return display;
      }

      List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
      lore.addAll(ChatUtils.fixColors(PlaceholderUtils.apply(player, denyLore, placeholders)));
      meta.setLore(lore);
      display.setItemMeta(meta);
      return display;
   }

   private List<String> resolvePermissionDeniedLore(ShopItem shopItem) {
      if (shopItem.getPermissionDeniedLore() != null && !shopItem.getPermissionDeniedLore().isEmpty()) {
         return shopItem.getPermissionDeniedLore();
      }

      if (this.plugin.getLanguageManager() != null) {
         List<String> configuredLore = this.plugin.getLanguageManager().getStringList("SHOP.ITEM.NOACCESS.LORE");
         if (!configuredLore.isEmpty()) {
            return configuredLore;
         }
      }

      return Collections.singletonList(com.zamin.zaminshop.config.Lang.MSG_ITEM_NOACCESS.toString());
   }

   private ItemStack compileConfiguredItem(Player player, ZMenuItemDefinition item, Map<String, String> placeholders) {
      org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
      org.bukkit.configuration.ConfigurationSection section = yaml.createSection("item");
      copyConfiguredSection(item.getSourceSection(), section);
      ConfiguredStaticMenu.configureMaterial(section, PlaceholderUtils.apply(player, item.getItemSpec().getMaterial(), placeholders));
      section.set("damage", PlaceholderUtils.apply(player, item.getItemSpec().getDamage(), placeholders));
      section.set("quantity", item.getItemSpec().getQuantity());
      section.set("name", item.getItemSpec().getName());

      return ItemUtils.applyViewerPlaceholders(player, ItemUtils.loadItemStackFromConfig(yaml, "item"), placeholders);
   }

   private static void copyConfiguredSection(ConfigurationSection source, ConfigurationSection target) {
      if (source == null || target == null) {
         return;
      }

      for(String key : source.getKeys(false)) {
         Object value = source.get(key);
         if (value instanceof ConfigurationSection) {
            ConfigurationSection child = target.createSection(key);
            copyConfiguredSection((ConfigurationSection)value, child);
         } else {
            target.set(key, value);
         }
      }
   }

   private Map<String, String> createCommonPlaceholders(Player player, int page) {
      Map<String, String> placeholders = new LinkedHashMap<>();
      placeholders.put("%page%", String.valueOf(page));
      placeholders.put("%max_page%", String.valueOf(Math.max(1, this.shop.getPages())));
      placeholders.put("%zaminshop_page%", String.valueOf(page));
      placeholders.put("%zaminshop_max_page%", String.valueOf(Math.max(1, this.shop.getPages())));
      placeholders.put("%player_name%", player.getName());
      EconomyProvider provider = this.shop.getEconomyProvider();
      String balance = ChatUtils.formatCurrencyString(provider, provider.getBalance(player));
      placeholders.put("%balance%", balance);
      placeholders.put("%zaminshop_balance%", balance);
      return placeholders;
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

   private static Map<String, List<String>> deepCopy(Map<String, List<String>> actions) {
      Map<String, List<String>> copy = new LinkedHashMap<>();
      for(Map.Entry<String, List<String>> entry : actions.entrySet()) {
         copy.put(entry.getKey(), new ArrayList<>(entry.getValue()));
      }

      return copy;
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
