package com.zamin.zaminshop.feature.shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.exception.item.ItemLoadException;
import com.zamin.zaminshop.gui.menu.ConfiguredStaticMenu;
import com.zamin.zaminshop.gui.menu.ShopDirectorySession;
import com.zamin.zaminshop.gui.menu.ZMenuRequirementEvaluator;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElement;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElementType;
import com.zamin.zaminshop.inventory.ShopDirectoryInventoryHolder;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.CollectionUtils;
import com.zamin.zaminshop.util.ConfigLog;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.ListUtils;
import com.zamin.zaminshop.util.collection.ValidatedListsPair;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class ShopDirectoryMenu {
   private List<ShopDirectoryEntry> items = new ArrayList<ShopDirectoryEntry>();
   private final List<ZMenuItemDefinition> configuredDefinitions = new ArrayList<>();
   private List<String> closeActions = Collections.emptyList();
   private int size;
   private String name;
   private ItemStack fillItem;

   public List<ShopDirectoryEntry> getItems() {
      return this.items;
   }

   public void setItems(List<ShopDirectoryEntry> items) {
      this.items = items == null ? new ArrayList<ShopDirectoryEntry>() : items;
   }

   public int getSize() {
      return this.size;
   }

   public void setSize(int size) {
      this.size = size;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public ItemStack getFillItem() {
      return this.fillItem;
   }

   public void setFillItem(ItemStack fillItem) {
      this.fillItem = fillItem;
   }

   public List<String> getCloseActions() {
      return this.closeActions;
   }

   public ShopDirectoryMenu load() {
      this.items.clear();
      this.configuredDefinitions.clear();
      this.closeActions = Collections.emptyList();
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      return this.loadModern(plugin == null || plugin.getMenuRegistry() == null ? null : plugin.getMenuRegistry().get("shop-directory"));
   }

   private ShopDirectoryMenu loadModern(ZMenuDefinition definition) {
      if (definition == null) {
         this.name = Settings.shopMenuName;
         this.size = Settings.shopMenuSize;
         this.fillItem = new ItemStack(Material.AIR);
         return this;
      }

      this.name = definition.getTitle();
      this.size = definition.getSize();
      this.closeActions = definition.getCloseActions();
      this.fillItem = new ItemStack(Material.AIR);

      for(ZMenuItemDefinition item : definition.getItems().values()) {
         if (!item.getSlots().isEmpty()) {
            this.configuredDefinitions.add(item);
         }
      }

      return this;
   }

   public ShopDirectoryEntry getDirectoryEntryBySlot(int slot) {
      for(ShopDirectoryEntry entry : this.items) {
         if (entry.getSlots().contains(slot)) {
            return entry;
         }
      }

      return null;
   }

   public String getShopIdBySlot(int slot) {
      for(ShopDirectoryEntry entry : this.items) {
         if (entry.getSlots().contains(slot)) {
            return entry.getShopId();
         }
      }

      return "";
   }

   public Inventory getInventory(Player player) {
      Map<String, String> commonPlaceholders = this.createCommonPlaceholders(player);
      Inventory inventory = (new ShopDirectoryInventoryHolder(this.size, ChatUtils.fixColors(com.zamin.zaminshop.util.PlaceholderUtils.apply(player, this.name, commonPlaceholders)))).getInventory();
      if (!this.configuredDefinitions.isEmpty()) {
         for(Map.Entry<Integer, ResolvedConfiguredItem> entry : this.resolveConfiguredItems(player, inventory.getSize()).entrySet()) {
            if (entry.getKey() >= 0 && entry.getKey() < inventory.getSize() && entry.getValue().item != null) {
               inventory.setItem(entry.getKey(), entry.getValue().item.clone());
            }
         }
      }

      for(ShopDirectoryEntry entry : this.items) {
         if (entry.getType() == ShopManager.DirectoryEntryType.SPECIAL) {
            GuiSpecialElement specialElement = entry.getSpecialElement();
            Map<String, String> placeholders = Collections.emptyMap();
            if (specialElement.getType() == GuiSpecialElementType.BALANCE) {
               EconomyProvider economyProvider = ZaminShopPlugin.getInstance().getEconomyManager().getDefaultEconomyProvider();
               Map<String, String> balancePlaceholders = new HashMap<String, String>();
               balancePlaceholders.put("%balance%", ChatUtils.formatCurrencyString(economyProvider, economyProvider.getBalance(player)));
               placeholders = balancePlaceholders;
            }

            ItemStack renderedItem = ItemUtils.applyViewerPlaceholders(player, specialElement.getItemStack(), placeholders);
            if (renderedItem == null) {
               continue;
            }

            for(int slot : entry.getSlots()) {
               if (slot >= 0 && slot < inventory.getSize()) {
                  inventory.setItem(slot, renderedItem.clone());
               }
            }
         } else {
            ItemStack renderedItem = ItemUtils.applyViewerPlaceholders(player, entry.getItem());
            if (renderedItem == null) {
               continue;
            }

            for(int slot : entry.getSlots()) {
               if (slot >= 0 && slot < inventory.getSize()) {
                  inventory.setItem(slot, renderedItem.clone());
               }
            }
         }
      }

      return inventory;
   }

   public void applySession(ShopDirectorySession session) {
      session.resetActions();
      session.setMenuId("shop-directory");
      session.setCloseActions(this.closeActions);
      if (!this.configuredDefinitions.isEmpty()) {
         for(Map.Entry<Integer, ResolvedConfiguredItem> entry : this.resolveConfiguredItems(session.getPlayer(), this.size).entrySet()) {
            session.registerAction(entry.getKey(), "directory-slot:" + entry.getKey());
            if (!entry.getValue().actions.isEmpty()) {
               session.registerConfiguredClickActions(entry.getKey(), deepCopyActions(entry.getValue().actions));
            }
         }
         return;
      }

      session.registerDirectoryActions(this.items);
   }

   private static ItemStack compileConfiguredItem(Player player, ZMenuItemDefinition item, Map<String, String> placeholders) {
      org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
      org.bukkit.configuration.ConfigurationSection section = yaml.createSection("item");
      ConfiguredStaticMenu.copyConfiguredSection(item.getSourceSection(), section);
      configureMaterial(section, com.zamin.zaminshop.util.PlaceholderUtils.apply(player, item.getItemSpec().getMaterial(), placeholders));
      section.set("damage", com.zamin.zaminshop.util.PlaceholderUtils.apply(player, item.getItemSpec().getDamage(), placeholders));
      section.set("quantity", item.getItemSpec().getQuantity());
      section.set("name", item.getItemSpec().getName());

      return ItemUtils.loadItemStackFromConfig(yaml, "item");
   }

   private static void configureMaterial(org.bukkit.configuration.ConfigurationSection item, String material) {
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

   private Map<Integer, ResolvedConfiguredItem> resolveConfiguredItems(Player player, int inventorySize) {
      Map<Integer, ResolvedConfiguredItem> resolved = new LinkedHashMap<>();
      Map<Integer, Integer> priorities = new HashMap<>();
      Map<String, String> commonPlaceholders = this.createCommonPlaceholders(player);

      ZMenuRequirementEvaluator requirementEvaluator = ZaminShopPlugin.getInstance() == null ? null : new ZMenuRequirementEvaluator(ZaminShopPlugin.getInstance());
      for(ZMenuItemDefinition item : this.configuredDefinitions) {
         if (item.getItemSpec() == null) {
            continue;
         }

         if (requirementEvaluator != null && !requirementEvaluator.test(player, item.getViewRequirement(), new ZMenuContext(ZaminShopPlugin.getInstance(), player, null, null, null, commonPlaceholders))) {
            continue;
         }

         ItemStack compiled;
         try {
            compiled = compileConfiguredItem(player, item, commonPlaceholders);
         } catch (RuntimeException exception) {
            ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
            if (plugin != null) {
               plugin.warning("[ZaminShop] GUI item skipped in shop-directory: id=" + item.getId() + " material=" + item.getItemSpec().getMaterial() + " reason=" + exception.getMessage());
            }
            continue;
         }

         ItemStack rendered = ItemUtils.applyViewerPlaceholders(player, compiled, commonPlaceholders);
         if (rendered == null) {
            continue;
         }

         Map<String, List<String>> actions = new LinkedHashMap<>(item.getClickActions());
         Shop targetShop = null;
         if (actions.isEmpty()) {
            String shopId = firstNonBlank(item.getStringMetadata("shop"), item.getStringMetadata("category"));
            if ("SHOP_CATEGORY".equalsIgnoreCase(item.getType()) && shopId != null) {
               targetShop = ZaminShopPlugin.getInstance() == null ? null : ZaminShopPlugin.getInstance().getShopManager().resolveShop(shopId, null);
               if (targetShop != null && targetShop.hasAccess(player)) {
                  actions.put("left", Collections.singletonList("[shop] " + shopId));
               }
            }
         }

         rendered = this.applyCategoryAccessLore(player, rendered, item, commonPlaceholders, actions, targetShop);

         List<String> playerCommands = castStringList(item.getMetadata().get("commandsOnClick"));
         if (!playerCommands.isEmpty()) {
            actions.computeIfAbsent("left", (ignored) -> new ArrayList<>()).addAll(prefixActions("[player] ", playerCommands));
         }

         List<String> consoleCommands = castStringList(item.getMetadata().get("commandsOnClickConsole"));
         if (!consoleCommands.isEmpty()) {
            actions.computeIfAbsent("left", (ignored) -> new ArrayList<>()).addAll(prefixActions("[console] ", consoleCommands));
         }

         if (Boolean.parseBoolean(String.valueOf(item.getMetadata().getOrDefault("closeGuiOnClick", false)))) {
            actions.computeIfAbsent("left", (ignored) -> new ArrayList<>()).add("[close]");
         }

         int priority = item.getPriority();
         for(int slot : item.getSlots()) {
            if (slot < 0 || slot >= inventorySize) {
               continue;
            }

            Integer existingPriority = priorities.get(slot);
            if (existingPriority != null && existingPriority <= priority) {
               continue;
            }

            priorities.put(slot, priority);
            resolved.put(slot, new ResolvedConfiguredItem(rendered.clone(), actions, priority));
         }
      }

      return resolved;
   }

   private static Map<String, List<String>> deepCopyActions(Map<String, List<String>> actions) {
      Map<String, List<String>> copy = new LinkedHashMap<>();
      for(Map.Entry<String, List<String>> entry : actions.entrySet()) {
         copy.put(entry.getKey(), new ArrayList<>(entry.getValue()));
      }

      return copy;
   }

   private static List<String> castStringList(Object value) {
      if (!(value instanceof List)) {
         return Collections.emptyList();
      }

      List<String> result = new ArrayList<>();
      for(Object entry : (List<?>)value) {
         if (entry != null) {
            result.add(String.valueOf(entry));
         }
      }

      return result;
   }

   private static List<String> prefixActions(String prefix, List<String> values) {
      List<String> actions = new ArrayList<>();
      for(String value : values) {
         actions.add(prefix + value);
      }

      return actions;
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private Map<String, String> createCommonPlaceholders(Player player) {
      Map<String, String> placeholders = new LinkedHashMap<>();
      placeholders.put("%player_name%", player == null ? "" : player.getName());
      if (ZaminShopPlugin.getInstance() != null && ZaminShopPlugin.getInstance().getEconomyManager() != null && ZaminShopPlugin.getInstance().getEconomyManager().getDefaultEconomyProvider() != null && player != null) {
         EconomyProvider provider = ZaminShopPlugin.getInstance().getEconomyManager().getDefaultEconomyProvider();
         String balance = ChatUtils.formatCurrencyString(provider, provider.getBalance(player));
         placeholders.put("%balance%", balance);
         placeholders.put("%zaminshop_balance%", balance);
      }

      return placeholders;
   }

   private ItemStack applyCategoryAccessLore(Player player, ItemStack rendered, ZMenuItemDefinition item, Map<String, String> placeholders, Map<String, List<String>> actions, Shop targetShop) {
      if (!"SHOP_CATEGORY".equalsIgnoreCase(item.getType()) || !actions.isEmpty()) {
         return rendered;
      }

      if (targetShop == null) {
         String shopId = firstNonBlank(item.getStringMetadata("shop"), item.getStringMetadata("category"));
         if (shopId != null && ZaminShopPlugin.getInstance() != null) {
            targetShop = ZaminShopPlugin.getInstance().getShopManager().resolveShop(shopId, null);
         }
      }

      if (targetShop == null || player == null || targetShop.hasAccess(player)) {
         return rendered;
      }

      org.bukkit.inventory.meta.ItemMeta meta = rendered.getItemMeta();
      if (meta == null) {
         return rendered;
      }

      List<String> denyLore = ZaminShopPlugin.getInstance() != null && ZaminShopPlugin.getInstance().getLanguageManager() != null ? ZaminShopPlugin.getInstance().getLanguageManager().getStringList("SHOP.ITEM.NOACCESS.LORE") : Collections.emptyList();
      if (denyLore.isEmpty()) {
         denyLore = Collections.singletonList(com.zamin.zaminshop.config.Lang.MSG_ITEM_NOACCESS.toString());
      }

      List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
      lore.addAll(ChatUtils.fixColors(com.zamin.zaminshop.util.PlaceholderUtils.apply(player, denyLore, placeholders)));
      meta.setLore(lore);
      rendered.setItemMeta(meta);
      return rendered;
   }

   private static final class ResolvedConfiguredItem {
      private final ItemStack item;
      private final Map<String, List<String>> actions;
      private final int priority;

      private ResolvedConfiguredItem(ItemStack item, Map<String, List<String>> actions, int priority) {
         this.item = item;
         this.actions = actions == null ? Collections.emptyMap() : actions;
         this.priority = priority;
      }
   }
}


