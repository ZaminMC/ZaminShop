package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.inventory.ConfiguredMenuInventoryHolder;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfiguredStaticMenu {
   private static final Set<String> WARNED_INVALID_GUI_ITEMS = Collections.synchronizedSet(new HashSet<>());
   private static final Set<String> WARNED_INVALID_CATEGORY_TARGETS = Collections.synchronizedSet(new HashSet<>());
   private final ZaminShopPlugin plugin;
   private final ZMenuDefinition definition;
   private final ZMenuRequirementEvaluator requirementEvaluator;

   public ConfiguredStaticMenu(ZaminShopPlugin plugin, ZMenuDefinition definition) {
      this.plugin = plugin;
      this.definition = definition;
      this.requirementEvaluator = new ZMenuRequirementEvaluator(plugin);
   }

   public Inventory render(Player player, MenuSession session) {
      Map<String, String> placeholders = this.createCommonPlaceholders(player);
      String title = ChatUtils.fixColors(PlaceholderUtils.apply(player, this.definition.getTitle(), placeholders));
      Inventory inventory = (new ConfiguredMenuInventoryHolder(this.definition.getSize(), title)).getInventory();
      session.resetActions();
      session.setMenuId(this.definition.getId());
      session.setCloseActions(this.definition.getCloseActions());
      Map<Integer, Integer> priorities = new HashMap<>();

      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         if (item.getItemSpec() == null || item.getSlots().isEmpty()) {
            continue;
         }

         if (!item.isVisibleOnPage(1)) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), new ZMenuContext(this.plugin, player, null, null, null, placeholders))) {
            continue;
         }

         ItemStack rendered = this.compileConfiguredItem(player, item, placeholders);
         if (rendered == null) {
            continue;
         }

         Map<String, List<String>> actions = this.resolveActions(player, item, session);
         rendered = this.applyCategoryAccessLore(player, rendered, item, session, placeholders, actions);
         for(int slot : item.getSlots()) {
            if (slot < 0 || slot >= inventory.getSize()) {
               continue;
            }

            Integer existingPriority = priorities.get(slot);
            if (existingPriority != null && existingPriority <= item.getPriority()) {
               continue;
            }

            priorities.put(slot, item.getPriority());
            inventory.setItem(slot, rendered.clone());
            session.registerAction(slot, "configured:" + slot);
            if (!actions.isEmpty()) {
               session.registerConfiguredClickActions(slot, deepCopy(actions));
            }
            if (!item.getClickRequirements().isEmpty()) {
               session.registerConfiguredClickRequirements(slot, new LinkedHashMap<>(item.getClickRequirements()));
            }
         }
      }

      return inventory;
   }

   private Map<String, String> createCommonPlaceholders(Player player) {
      Map<String, String> placeholders = new LinkedHashMap<>();
      placeholders.put("%player_name%", player == null ? "" : player.getName());
      if (this.plugin != null && this.plugin.getEconomyManager() != null && this.plugin.getEconomyManager().getDefaultEconomyProvider() != null && player != null) {
         EconomyProvider provider = this.plugin.getEconomyManager().getDefaultEconomyProvider();
         String balance = ChatUtils.formatCurrencyString(provider, provider.getBalance(player));
         placeholders.put("%balance%", balance);
         placeholders.put("%zaminshop_balance%", balance);
      }

      return placeholders;
   }

   private ItemStack compileConfiguredItem(Player player, ZMenuItemDefinition item, Map<String, String> placeholders) {
      try {
         org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
         org.bukkit.configuration.ConfigurationSection section = yaml.createSection("item");
         copyConfiguredSection(item.getSourceSection(), section);
         configureMaterial(section, PlaceholderUtils.apply(player, item.getItemSpec().getMaterial(), placeholders));
         section.set("damage", PlaceholderUtils.apply(player, item.getItemSpec().getDamage(), placeholders));
         section.set("quantity", item.getItemSpec().getQuantity());
         section.set("name", item.getItemSpec().getName());

         ItemStack compiled = ItemUtils.loadItemStackFromConfig(yaml, "item");
         return ItemUtils.applyViewerPlaceholders(player, compiled, placeholders);
      } catch (RuntimeException exception) {
         String warningKey = this.definition.getId() + ":" + item.getId() + ":" + item.getItemSpec().getMaterial();
         if (WARNED_INVALID_GUI_ITEMS.add(warningKey)) {
            this.plugin.warning("[ZaminShop] GUI item skipped in " + this.definition.getId() + ": id=" + item.getId() + " material=" + item.getItemSpec().getMaterial() + " reason=" + exception.getMessage());
         }
         return null;
      }
   }

   static void configureMaterial(org.bukkit.configuration.ConfigurationSection item, String material) {
      if (material == null) {
         item.set("material", "STONE");
      } else if (material.regionMatches(true, 0, "head-", 0, 5)) {
         item.set("material", "PLAYER_HEAD");
         item.set("owner", material.substring(5));
      } else if (material.regionMatches(true, 0, "texture-", 0, 8)) {
         item.set("material", "PLAYER_HEAD");
         item.set("skin", material.substring(8));
      } else if (material.regionMatches(true, 0, "base64-", 0, 7)) {
         item.set("material", "PLAYER_HEAD");
         item.set("skin", material.substring(7));
      } else {
         item.set("material", material);
      }
   }

   public static void copyConfiguredSection(org.bukkit.configuration.ConfigurationSection source, org.bukkit.configuration.ConfigurationSection target) {
      if (source == null || target == null) {
         return;
      }

      for(String key : source.getKeys(false)) {
         Object value = source.get(key);
         if (value instanceof org.bukkit.configuration.ConfigurationSection) {
            org.bukkit.configuration.ConfigurationSection child = target.createSection(key);
            copyConfiguredSection((org.bukkit.configuration.ConfigurationSection)value, child);
         } else {
            target.set(key, value);
         }
      }
   }

   private Map<String, List<String>> resolveActions(Player player, ZMenuItemDefinition item, MenuSession session) {
      Map<String, List<String>> actions = new LinkedHashMap<>(item.getClickActions());
      String type = item.getType() == null ? "" : item.getType().toUpperCase(Locale.ROOT);
      if (actions.isEmpty()) {
         if ("SHOP_CATEGORY".equals(type)) {
            String shopId = firstNonBlank(item.getStringMetadata("shop"), item.getStringMetadata("category"));
            if (shopId != null) {
               String shopPackId = session == null ? null : session.getShopPackId();
               Shop targetShop = this.plugin.getShopManager().resolveShop(shopId, shopPackId);
               if (targetShop == null) {
                  String warningKey = this.definition.getId() + ":" + item.getId() + ":" + shopId + ":" + (shopPackId == null ? "" : shopPackId);
                  if (WARNED_INVALID_CATEGORY_TARGETS.add(warningKey)) {
                     this.plugin.warning("[ZaminShop] Menu item disabled in " + this.definition.getId() + ": id=" + item.getId() + " references missing shop/category '" + shopId + "'.");
                  }
               } else if (player != null && !targetShop.hasAccess(player)) {
                  return Collections.emptyMap();
               } else {
                  actions.put("left", Collections.singletonList("[shop] " + shopId));
               }
            }
         } else if ("BACK".equals(type)) {
            actions.put("left", Collections.singletonList("[back]"));
         } else if ("PREVIOUS_PAGE".equals(type)) {
            actions.put("left", Collections.singletonList("[previous_page]"));
         } else if ("NEXT_PAGE".equals(type)) {
            actions.put("left", Collections.singletonList("[next_page]"));
         }
      }

      return actions;
   }

   private ItemStack applyCategoryAccessLore(Player player, ItemStack rendered, ZMenuItemDefinition item, MenuSession session, Map<String, String> placeholders, Map<String, List<String>> actions) {
      if (!"SHOP_CATEGORY".equalsIgnoreCase(item.getType()) || !actions.isEmpty()) {
         return rendered;
      }

      String shopId = firstNonBlank(item.getStringMetadata("shop"), item.getStringMetadata("category"));
      if (shopId == null) {
         return rendered;
      }

      String shopPackId = session == null ? null : session.getShopPackId();
      Shop targetShop = this.plugin.getShopManager().resolveShop(shopId, shopPackId);
      if (targetShop == null || player == null || targetShop.hasAccess(player)) {
         return rendered;
      }

      ItemMeta meta = rendered.getItemMeta();
      if (meta == null) {
         return rendered;
      }

      List<String> denyLore = this.plugin.getLanguageManager() == null ? Collections.emptyList() : this.plugin.getLanguageManager().getStringList("SHOP.ITEM.NOACCESS.LORE");
      if (denyLore.isEmpty()) {
         denyLore = Collections.singletonList(com.zamin.zaminshop.config.Lang.MSG_ITEM_NOACCESS.toString());
      }

      List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
      lore.addAll(ChatUtils.fixColors(PlaceholderUtils.apply(player, denyLore, placeholders)));
      meta.setLore(lore);
      rendered.setItemMeta(meta);
      return rendered;
   }

   public boolean canOpen(Player player) {
      return this.requirementEvaluator.test(player, this.definition.getOpenRequirement(), new ZMenuContext(this.plugin, player, null, null, null, this.createCommonPlaceholders(player)));
   }

   public com.zamin.zaminshop.gui.menu.model.ZRequirementResult evaluateOpen(Player player) {
      return this.requirementEvaluator.evaluate(player, this.definition.getOpenRequirement(), new ZMenuContext(this.plugin, player, null, null, null, this.createCommonPlaceholders(player)));
   }

   private static Map<String, List<String>> deepCopy(Map<String, List<String>> input) {
      Map<String, List<String>> copy = new LinkedHashMap<>();
      for(Map.Entry<String, List<String>> entry : input.entrySet()) {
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

      return null;
   }
}
