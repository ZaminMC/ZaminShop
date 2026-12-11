package net.zaminmc.zaminshop.feature.shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.gui.menu.ConfiguredItemRenderer;
import net.zaminmc.zaminshop.gui.menu.MenuAccessPresentationService;
import net.zaminmc.zaminshop.gui.menu.ConfiguredStaticMenu;
import net.zaminmc.zaminshop.gui.menu.MenuPlaceholderContextBuilder;
import net.zaminmc.zaminshop.gui.menu.MenuSlotBindingService;
import net.zaminmc.zaminshop.gui.menu.ShopDirectorySession;
import net.zaminmc.zaminshop.gui.menu.ZMenuRequirementEvaluator;
import net.zaminmc.zaminshop.gui.menu.ZMenuLoader;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuContext;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElementType;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.inventory.ShopDirectoryInventoryHolder;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.CollectionUtils;
import net.zaminmc.zaminshop.util.ConfigLog;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.ListUtils;
import net.zaminmc.zaminshop.util.collection.ValidatedListsPair;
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
      Inventory inventory = (new ShopDirectoryInventoryHolder(this.size, ChatUtils.fixColors(net.zaminmc.zaminshop.util.PlaceholderUtils.apply(player, this.name, commonPlaceholders)))).getInventory();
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
         MenuSlotBindingService slotBinder = new MenuSlotBindingService();
         for(Map.Entry<Integer, ResolvedConfiguredItem> entry : this.resolveConfiguredItems(session.getPlayer(), this.size).entrySet()) {
            slotBinder.bindConfigured(session, entry.getKey(), "directory-slot:" + entry.getKey(), entry.getValue().actions, Collections.emptyMap(), Collections.emptyMap());
         }
         return;
      }

      session.registerDirectoryActions(this.items);
   }

   private Map<Integer, ResolvedConfiguredItem> resolveConfiguredItems(Player player, int inventorySize) {
      Map<Integer, ResolvedConfiguredItem> resolved = new LinkedHashMap<>();
      Map<String, String> commonPlaceholders = this.createCommonPlaceholders(player);
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();
      MenuPlaceholderContextBuilder contextBuilder = ZaminShopPlugin.getInstance() == null ? null : new MenuPlaceholderContextBuilder(ZaminShopPlugin.getInstance());

      ZMenuRequirementEvaluator requirementEvaluator = ZaminShopPlugin.getInstance() == null ? null : new ZMenuRequirementEvaluator(ZaminShopPlugin.getInstance());
      MenuAccessPresentationService accessPresentationService = ZaminShopPlugin.getInstance() == null ? null : new MenuAccessPresentationService(ZaminShopPlugin.getInstance());
      for(ZMenuItemDefinition item : this.configuredDefinitions) {
         if (item.getItemSpec() == null) {
            continue;
         }

         if (requirementEvaluator != null && !requirementEvaluator.test(player, item.getViewRequirement(), contextBuilder == null ? new ZMenuContext(ZaminShopPlugin.getInstance(), player, null, null, null, commonPlaceholders) : contextBuilder.createContext(player, null, null, null, commonPlaceholders))) {
            continue;
         }

         ItemStack compiled;
         try {
            compiled = ConfiguredItemRenderer.render(player, item.getSourceSection(), item.getItemSpec(), commonPlaceholders);
         } catch (RuntimeException exception) {
            ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
            if (plugin != null) {
               plugin.warning(Lang.WARN_GUI_ITEM_SKIPPED.format("%menu%", "shop-directory", "%item%", item.getId(), "%material%", item.getItemSpec().getMaterial(), "%reason%", exception.getMessage()));
            }
            continue;
         }

         ItemStack rendered = compiled;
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

         rendered = accessPresentationService == null ? rendered : accessPresentationService.applyCategoryAccessState(player, rendered, item, null, commonPlaceholders, actions);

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
            if (slot < 0 || slot >= inventorySize || !slotBinder.canPlace(slot, priority)) {
               continue;
            }

            resolved.put(slot, new ResolvedConfiguredItem(rendered.clone(), actions, priority));
         }
      }

      return resolved;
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
      return ZaminShopPlugin.getInstance() == null ? Collections.emptyMap() : (new MenuPlaceholderContextBuilder(ZaminShopPlugin.getInstance())).createBase(player);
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


