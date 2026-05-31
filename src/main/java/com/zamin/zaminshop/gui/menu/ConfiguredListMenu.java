package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import com.zamin.zaminshop.gui.pagination.PaginationLayout;
import com.zamin.zaminshop.gui.pagination.PaginationLayout.PageWindow;
import com.zamin.zaminshop.inventory.FavoritesInventoryHolder;
import com.zamin.zaminshop.inventory.RecentTransactionsInventoryHolder;
import com.zamin.zaminshop.inventory.SearchResultsInventoryHolder;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.text.InventoryTitleResolver;
import com.zamin.zaminshop.service.favorite.FavoriteEntry;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.recent.RecentTransactionEntry;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfiguredListMenu {
   private static final Set<String> WARNED_INVALID_GUI_ITEMS = Collections.synchronizedSet(new HashSet<>());
   public enum Kind {
      RECENT,
      FAVORITES,
      SEARCH
   }

   public static final class Entry {
      private final ShopItem item;
      private final RecentTransactionEntry recentEntry;

      public Entry(ShopItem item, RecentTransactionEntry recentEntry) {
         this.item = item;
         this.recentEntry = recentEntry;
      }

      public ShopItem getItem() {
         return this.item;
      }

      public RecentTransactionEntry getRecentEntry() {
         return this.recentEntry;
      }
   }

   private final ZaminShopPlugin main;
   private final Kind kind;
   private final ZMenuDefinition definition;
   private final ZMenuRequirementEvaluator requirementEvaluator;

   public ConfiguredListMenu(ZaminShopPlugin main, Kind kind, ZMenuDefinition definition) {
      this.main = main;
      this.kind = kind;
      this.definition = definition == null ? new ZMenuDefinition(defaultMenuId(kind), "", 54, 0, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, Collections.emptyMap()) : definition;
      this.requirementEvaluator = new ZMenuRequirementEvaluator(main);
   }

   public static Kind detectKind(ZMenuDefinition definition) {
      if (definition == null) {
         return null;
      }

      // Future extension point: allow multiple registered list providers in one menu.
      // Current contract is intentionally narrower: static items plus one dynamic list family.
      for(ZMenuItemDefinition item : definition.getItems().values()) {
         if ("RECENT_ITEM".equalsIgnoreCase(item.getType())) {
            return Kind.RECENT;
         }

         if ("FAVORITE_ITEM".equalsIgnoreCase(item.getType())) {
            return Kind.FAVORITES;
         }

         if ("SEARCH_ITEM".equalsIgnoreCase(item.getType())) {
            return Kind.SEARCH;
         }
      }

      return null;
   }

   public String getDefaultSortMode() {
      ConfigurationSection section = this.getSortSection();
      return section == null ? (this.kind == Kind.RECENT ? "RECENT" : this.kind == Kind.SEARCH ? "RELEVANCE" : "FAVORITE_RECENT") : section.getString("default", this.kind == Kind.RECENT ? "RECENT" : this.kind == Kind.SEARCH ? "RELEVANCE" : "FAVORITE_RECENT");
   }

   public List<String> getSortModes() {
      ConfigurationSection section = this.getSortSection();
      List<String> modes = section == null ? Collections.emptyList() : section.getStringList("modes");
      if (!modes.isEmpty()) {
         return modes;
      }

      if (this.kind == Kind.RECENT) {
         return java.util.Arrays.asList("RECENT", "OLDEST", "MOST_BOUGHT", "USEFUL");
      }

      return this.kind == Kind.SEARCH ? java.util.Arrays.asList("RELEVANCE", "CHEAPEST", "MOST_EXPENSIVE", "SHOP_ORDER", "ALPHABETICAL") : java.util.Arrays.asList("FAVORITE_RECENT", "MOST_BOUGHT", "CHEAPEST", "MOST_EXPENSIVE", "SHOP_ORDER", "ALPHABETICAL");
   }

   public String cycleSortMode(String current, int direction) {
      return cycleMode(this.getSortModes(), current, this.getDefaultSortMode(), direction);
   }

   public Inventory render(Player player, MenuSession session, List<Entry> entries) {
      int size = normalizeSize(this.definition.getSize());
      PageState pageState = this.resolvePageState(session, entries);
      String rawTitle = PlaceholderUtils.apply(player, firstNonBlank(this.definition.getTitle(), this.kind == Kind.RECENT ? "&8Recent Items" : this.kind == Kind.SEARCH ? "&8Search Results" : "&8Favorite Items"), this.createMenuPlaceholders(session, entries.size(), pageState));
      String title = (new InventoryTitleResolver((new ServerCapabilityDetector()).detect())).resolve(rawTitle);
      Inventory inventory = this.kind == Kind.RECENT ? (new RecentTransactionsInventoryHolder(size, ChatUtils.fixColors(title))).getInventory() : this.kind == Kind.SEARCH ? (new SearchResultsInventoryHolder(size, ChatUtils.fixColors(title))).getInventory() : (new FavoritesInventoryHolder(size, ChatUtils.fixColors(title))).getInventory();
      String sortMode = this.resolveSortMode(session);
      session.resetActions();
      session.setMenuId(this.definition.getId());
      session.setCloseActions(this.definition.getCloseActions());
      this.renderConfiguredItems(player, session, inventory, entries.isEmpty(), sortMode, entries.size(), pageState);
      this.renderDynamicItems(player, session, inventory, entries, sortMode, pageState);
      return inventory;
   }

   private void renderConfiguredItems(Player player, MenuSession session, Inventory inventory, boolean empty, String sortMode, int resultCount, PageState pageState) {
      Map<Integer, Integer> priorities = new HashMap<>();
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         ConfigurationSection section = item.getSourceSection();
         if (section == null) {
            continue;
         }

         String type = item.getType().toUpperCase(Locale.ROOT);
         if (isDynamicType(type)) {
            continue;
         }

         if (!item.isVisibleOnPage(pageState.page + 1)) {
            continue;
         }

         if (!empty && item.isShowWhenEmpty()) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), null)) {
            continue;
         }

         if (!this.shouldRenderPageControl(type, item, pageState)) {
            continue;
         }

         if ("SORT_CYCLE".equals(type)) {
            this.renderSortItem(player, session, inventory, item, sortMode, priorities);
         } else {
            this.renderCustomItem(player, session, inventory, item, this.createMenuPlaceholders(session, resultCount, pageState), priorities);
         }
      }
   }

   private void renderSortItem(Player player, MenuSession session, Inventory inventory, ZMenuItemDefinition definition, String sortMode, Map<Integer, Integer> priorities) {
      ConfigurationSection section = definition.getSourceSection();
      if (section == null) {
         return;
      }

      ConfigurationSection current = section.getConfigurationSection("current." + sortMode);
      if (current == null) {
         current = section;
      }

      int priority = definition.getPriority();
      ItemStack rendered = this.createConfiguredItem(player, current, Collections.singletonMap("%zaminshop_sort_mode%", sortMode));
      if (rendered == null) {
         return;
      }

      Map<String, List<String>> actions = new HashMap<>();
      actions.put("left", Collections.singletonList("[sort_next]"));
      actions.put("right", Collections.singletonList("[sort_previous]"));
      actions.put("shift_left", Collections.singletonList("[sort_reset]"));
      actions.put("shift_right", Collections.singletonList("[sort_reset]"));

      for(int slot : definition.getSlots()) {
         if (slot < 0 || slot >= inventory.getSize()) {
            continue;
         }

         if (priorities.containsKey(slot) && priorities.get(slot) <= priority) {
            continue;
         }

         inventory.setItem(slot, rendered.clone());
         session.registerConfiguredClickActions(slot, new HashMap<>(actions));
         session.registerAction(slot, "sort-cycle:" + slot);
         priorities.put(slot, priority);
      }
   }

   private void renderCustomItem(Player player, MenuSession session, Inventory inventory, ZMenuItemDefinition definition, Map<String, String> placeholders, Map<Integer, Integer> priorities) {
      ConfigurationSection section = definition.getSourceSection();
      if (section == null) {
         return;
      }

      ItemStack item = this.createConfiguredItem(player, section, placeholders);
      if (item == null) {
         return;
      }

      int priority = definition.getPriority();
      for(int slot : definition.getSlots()) {
         if (slot >= 0 && slot < inventory.getSize() && (!priorities.containsKey(slot) || priorities.get(slot) > priority)) {
            inventory.setItem(slot, item.clone());
            Map<String, List<String>> actions = definition.getClickActions();
            if (!actions.isEmpty()) {
               session.registerConfiguredClickActions(slot, new LinkedHashMap<>(actions));
            }
            session.registerAction(slot, "custom:" + slot);
            priorities.put(slot, priority);
         }
      }
   }

   private void renderDynamicItems(Player player, MenuSession session, Inventory inventory, List<Entry> rawEntries, String sortMode, PageState pageState) {
      ZMenuItemDefinition dynamicDefinition = this.findDynamicItemDefinition();
      if (dynamicDefinition == null || dynamicDefinition.getSourceSection() == null) {
         return;
      }

      ConfigurationSection section = dynamicDefinition.getSourceSection();
      List<Integer> slots = pageState.slots;
      if (slots.isEmpty()) {
         return;
      }

      List<Entry> entries = new ArrayList<>(rawEntries);
      this.sortEntries(player, entries, sortMode);
      int start = pageState.start;
      int end = Math.min(entries.size(), pageState.end);
      if (session instanceof RecentTransactionsSession) {
         ((RecentTransactionsSession)session).clearDynamicItems();
      } else if (session instanceof FavoritesSession) {
         ((FavoritesSession)session).clearDynamicItems();
      } else if (session instanceof SearchResultsSession) {
         ((SearchResultsSession)session).clearResults();
      }

      for(int index = start; index < end; ++index) {
         int slot = slots.get(index - start);
         Entry entry = entries.get(index);
         if (slot < 0 || slot >= inventory.getSize()) {
            continue;
         }

         ItemStack item = this.createDynamicItem(player, session, section, entry);
         inventory.setItem(slot, item);
         session.registerContextShopItem(slot, entry.getItem());
         if (entry.getRecentEntry() != null) {
            session.registerContextRecentAction(slot, entry.getRecentEntry().getAction());
         }
         session.registerContextDynamicType(slot, this.kind.name());

         if (session instanceof RecentTransactionsSession) {
            ((RecentTransactionsSession)session).registerItem(slot, entry.getRecentEntry(), entry.getItem());
         } else if (session instanceof FavoritesSession) {
            ((FavoritesSession)session).registerItem(slot, entry.getItem());
         } else if (session instanceof SearchResultsSession) {
            ((SearchResultsSession)session).registerResult(slot, entry.getItem());
         }
         session.registerAction(slot, this.dynamicActionKey(entry));
         Map<String, List<String>> actions = dynamicDefinition.getClickActions();
         if (!actions.isEmpty()) {
            session.registerConfiguredClickActions(slot, new LinkedHashMap<>(actions));
         }
      }
   }

   private ItemStack createDynamicItem(Player player, MenuSession session, ConfigurationSection section, Entry entry) {
      ItemStack display = entry.getItem().getPlaceholder() == null ? entry.getItem().getItem().clone() : entry.getItem().getPlaceholder().clone();
      ItemMeta meta = display.getItemMeta();
      if (meta != null) {
        Map<String, String> placeholders = this.createEntryPlaceholders(player, entry);
         String displayName = firstNonBlank(section.getString("display-name"), section.getString("display_name"));
         if (displayName != null && !displayName.isEmpty()) {
            meta.setDisplayName(ChatUtils.fixColors(PlaceholderUtils.apply(player, displayName, placeholders)));
         }

         if (section.isList("lore")) {
            List<String> lore = section.getStringList("lore");
            if (this.isCompactMode(session)) {
               lore = compactLore(lore);
            }

            meta.setLore(ChatUtils.fixColors(PlaceholderUtils.apply(player, lore, placeholders)));
         }

         display.setItemMeta(meta);
      }

      return ItemUtils.applyViewerPlaceholders(player, display, this.createEntryPlaceholders(player, entry));
   }

   private ItemStack createConfiguredItem(Player player, ConfigurationSection section, Map<String, String> placeholders) {
      String material = PlaceholderUtils.apply(player, section.getString("material", "STONE"), placeholders);
      try {
         ItemStack stack = this.compileConfiguredItem(section, material);
         return ItemUtils.applyViewerPlaceholders(player, stack, placeholders);
      } catch (RuntimeException exception) {
         String warningKey = this.definition.getId() + ":" + section.getCurrentPath() + ":" + material;
         if (WARNED_INVALID_GUI_ITEMS.add(warningKey)) {
            this.main.warning("Warning: invalid " + this.kind.name().toLowerCase(Locale.ROOT) + " GUI item material '" + material + "'. Item was skipped.");
         }
         return null;
      }
   }

   private ItemStack compileConfiguredItem(ConfigurationSection section, String resolvedMaterial) {
      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection item = yaml.createSection("item");
      configureMaterial(item, resolvedMaterial);
      item.set("quantity", section.getInt("amount", section.getInt("quantity", 1)));
      if (section.isString("data")) {
         item.set("damage", section.getString("data"));
      } else if (section.isString("damage")) {
         item.set("damage", section.getString("damage"));
      }
      String displayName = firstNonBlank(section.getString("display-name"), section.getString("display_name"));
      if (displayName != null && !displayName.isEmpty()) {
         item.set("name", displayName);
      }
      if (section.isList("lore")) {
         item.set("lore", section.getStringList("lore"));
      }
      if (section.isBoolean("glow")) {
         item.set("glow", section.getBoolean("glow"));
      }
      if (section.isList("item-flags")) {
         item.set("item_flags", section.getStringList("item-flags"));
      } else if (section.isList("item_flags")) {
         item.set("item_flags", section.getStringList("item_flags"));
      } else if (section.isList("flags")) {
         item.set("flags", section.getStringList("flags"));
      }

      if (section.isSet("custom-model-data")) {
         item.set("custom-model-data", section.get("custom-model-data"));
      } else if (section.isSet("custom_model_data")) {
         item.set("custom-model-data", section.get("custom_model_data"));
      } else if (section.isSet("model")) {
         item.set("model", section.get("model"));
      }

      return ItemUtils.loadItemStackFromConfig(yaml, "item");
   }

   private static void configureMaterial(ConfigurationSection item, String material) {
      if (material == null) {
         item.set("material", "STONE");
         return;
      }

      if (material.regionMatches(true, 0, "head-", 0, 5)) {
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

   private Map<String, String> createEntryPlaceholders(Player player, Entry entry) {
      Map<String, String> placeholders = new LinkedHashMap<>();
      ShopItem item = entry.getItem();
      Shop shop = item.getShop();
      String itemName = ItemUtils.formatItemName(item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder(), player);
      placeholders.put("%zaminshop_item%", itemName);
      placeholders.put("%zaminshop_shop_name%", shop == null ? "" : ChatColor.stripColor(ChatUtils.fixColors(shop.getName(item.getPage()))));
      placeholders.put("%zaminshop_buyprice%", shop == null ? String.valueOf(item.getBuyPrice(player)) : ChatUtils.formatCurrencyString(shop, item.getBuyPrice(player)));
      placeholders.put("%zaminshop_sellprice%", shop == null ? String.valueOf(item.getSellPrice(player)) : ChatUtils.formatCurrencyString(shop, item.getSellPrice(player)));
      placeholders.put("%zaminshop_favorites%", String.valueOf(this.main.getFavoriteService().getCount(player.getUniqueId())));
      placeholders.put("%zaminshop_favorite_limit%", "-");
      placeholders.put("%zaminshop_recent_count%", String.valueOf(this.main.getRecentTransactionService().getEntries(player.getUniqueId()).size()));
      placeholders.put("%zaminshop_buy_count%", String.valueOf(this.main.getRecentTransactionService().getBoughtCount(player.getUniqueId())));
      placeholders.put("%zaminshop_favorited_since%", "-");
      if (entry.getRecentEntry() != null) {
         placeholders.put("%zaminshop_last_used%", (new SimpleDateFormat("yyyy-MM-dd HH:mm")).format(new java.util.Date(entry.getRecentEntry().getTimestamp())));
      } else {
         placeholders.put("%zaminshop_last_used%", "-");
      }

      return placeholders;
   }

   private Map<String, String> createMenuPlaceholders(MenuSession session, int resultCount, PageState pageState) {
      Map<String, String> placeholders = new LinkedHashMap<>();
      placeholders.put("%page%", String.valueOf(pageState.page + 1));
      placeholders.put("%max_page%", String.valueOf(pageState.maxPage + 1));
      placeholders.put("%zaminshop_page%", String.valueOf(pageState.page + 1));
      placeholders.put("%zaminshop_max_page%", String.valueOf(pageState.maxPage + 1));
      String query = this.getQuery(session);
      if (query != null) {
         placeholders.put("%query%", query);
         placeholders.put("%zaminshop_search_query%", query);
         placeholders.put("%zaminshop_search_count%", String.valueOf(resultCount));
      }

      return placeholders;
   }

   private void sortEntries(Player player, List<Entry> entries, String sortMode) {
      if ("RELEVANCE".equalsIgnoreCase(sortMode)) {
         return;
      } else if ("OLDEST".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparingLong((entry) -> entry.getRecentEntry() == null ? 0L : entry.getRecentEntry().getTimestamp()));
      } else if ("MOST_BOUGHT".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparingInt((Entry entry) -> this.countRecentBuys(player.getUniqueId(), entry)).reversed().thenComparing((entry) -> this.displayName(player, entry), String.CASE_INSENSITIVE_ORDER));
      } else if ("USEFUL".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparing((Entry entry) -> !this.isAffordable(player, entry)).thenComparing(java.util.Comparator.comparingInt((Entry entry) -> this.countRecentBuys(player.getUniqueId(), entry)).reversed()).thenComparing((entry) -> this.displayName(player, entry), String.CASE_INSENSITIVE_ORDER));
      } else if ("CHEAPEST".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparingDouble((entry) -> entry.getItem().getBuyPrice(player)));
      } else if ("MOST_EXPENSIVE".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparingDouble((Entry entry) -> entry.getItem().getBuyPrice(player)).reversed());
      } else if ("ALPHABETICAL".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparing((entry) -> ItemUtils.formatItemName(entry.getItem().getPlaceholder() == null ? entry.getItem().getItem() : entry.getItem().getPlaceholder(), player), String.CASE_INSENSITIVE_ORDER));
      } else if ("SHOP_ORDER".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparing((Entry entry) -> entry.getItem().getShop().getId() + ":" + entry.getItem().getSlot() + ":" + entry.getItem().getId(), String.CASE_INSENSITIVE_ORDER));
      }
   }

   private int countRecentBuys(UUID playerId, Entry entry) {
      if (this.main == null || this.main.getRecentTransactionService() == null || playerId == null || entry == null || entry.getItem() == null || entry.getItem().getShop() == null) {
         return 0;
      }

      String shopId = entry.getItem().getShop().getId();
      String itemId = entry.getItem().getId();
      int count = 0;
      for(RecentTransactionEntry recentEntry : this.main.getRecentTransactionService().getEntries(playerId)) {
         if (recentEntry.getAction() == com.zamin.zaminshop.service.recent.RecentTransactionAction.BUY && shopId.equalsIgnoreCase(recentEntry.getShopId()) && itemId.equalsIgnoreCase(recentEntry.getItemId())) {
            ++count;
         }
      }

      return count;
   }

   private boolean isAffordable(Player player, Entry entry) {
      if (player == null || entry == null || entry.getItem() == null || entry.getItem().getShop() == null) {
         return false;
      }

      double price = entry.getItem().getBuyPrice(player);
      if (price <= 0.0D || !Double.isFinite(price)) {
         return false;
      }

      try {
         return entry.getItem().getShop().getEconomyProvider().has(player, price);
      } catch (RuntimeException ignored) {
         return false;
      }
   }

   private String displayName(Player player, Entry entry) {
      if (entry == null || entry.getItem() == null) {
         return "";
      }

      ShopItem item = entry.getItem();
      return ChatColor.stripColor(ChatUtils.fixColors(ItemUtils.formatItemName(item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder(), player)));
   }

   private boolean isCompactMode(MenuSession session) {
      if (session instanceof RecentTransactionsSession) {
         return ((RecentTransactionsSession)session).isCompactMode();
      }

      if (session instanceof FavoritesSession) {
         return ((FavoritesSession)session).isCompactMode();
      }

      return session instanceof CustomMenuSession && ((CustomMenuSession)session).isCompactMode();
   }

   private static List<String> compactLore(List<String> lore) {
      List<String> compact = new ArrayList<>();
      for(String line : lore) {
         if (line == null || line.trim().isEmpty()) {
            continue;
         }

         String lower = ChatColor.stripColor(ChatUtils.fixColors(line)).toLowerCase(Locale.ROOT);
         if (lower.contains("left-click") || lower.contains("right-click") || lower.contains("shift-click")) {
            continue;
         }

         compact.add(line);
         if (compact.size() >= 4) {
            break;
         }
      }

      return compact.isEmpty() ? lore : compact;
   }

   private String resolveSortMode(MenuSession session) {
      String mode = this.getSortMode(session);
      if (mode == null || !this.getSortModes().contains(mode)) {
         mode = this.getDefaultSortMode();
      }

      if (session instanceof RecentTransactionsSession) {
         ((RecentTransactionsSession)session).setSortMode(mode);
      } else if (session instanceof SearchResultsSession) {
         ((SearchResultsSession)session).setSortMode(mode);
      } else if (session instanceof FavoritesSession) {
         ((FavoritesSession)session).setSortMode(mode);
      } else if (session instanceof CustomMenuSession) {
         ((CustomMenuSession)session).setSortMode(mode);
      }

      return mode;
   }

   private int getPage(MenuSession session) {
      if (session instanceof RecentTransactionsSession) {
         return ((RecentTransactionsSession)session).getPage();
      }

      if (session instanceof SearchResultsSession) {
         return ((SearchResultsSession)session).getPage();
      }

      if (session instanceof FavoritesSession) {
         return ((FavoritesSession)session).getPage();
      }

      return session instanceof CustomMenuSession ? ((CustomMenuSession)session).getPage() : 0;
   }

   private PageState resolvePageState(MenuSession session, List<Entry> entries) {
      ZMenuItemDefinition dynamicSection = this.findDynamicItemDefinition();
      List<Integer> fallbackSlots = dynamicSection == null ? Collections.emptyList() : dynamicSection.getSlots();
      PaginationLayout layout = this.definition.getPaginationLayout();
      String familyKey = this.kind == Kind.RECENT ? "recent-item-slots" : this.kind == Kind.SEARCH ? "search-item-slots" : "favorite-item-slots";
      PageWindow window = layout.windowFor(familyKey, this.getPage(session), Math.max(0, entries.size()), fallbackSlots);
      int page = window.getPage();
      int maxPage = window.getMaxPage();
      this.setPage(session, page);
      return new PageState(page, maxPage, window.getStart(), window.getEnd(), window.getSlots(), page > 0, page < maxPage);
   }

   private void setPage(MenuSession session, int page) {
      if (session instanceof RecentTransactionsSession) {
         ((RecentTransactionsSession)session).setPage(page);
      } else if (session instanceof SearchResultsSession) {
         ((SearchResultsSession)session).setPage(page);
      } else if (session instanceof FavoritesSession) {
         ((FavoritesSession)session).setPage(page);
      } else if (session instanceof CustomMenuSession) {
         ((CustomMenuSession)session).setPage(page);
      }
   }

   private boolean shouldRenderPageControl(String type, ZMenuItemDefinition item, PageState pageState) {
      ConfigurationSection section = item.getSourceSection();
      boolean showWhenUnavailable = section != null && section.getBoolean("show-when-unavailable", false);
      if ("PREVIOUS_PAGE".equals(type)) {
         return pageState.hasPrevious || showWhenUnavailable;
      }

      if ("NEXT_PAGE".equals(type)) {
         return pageState.hasNext || showWhenUnavailable;
      }

      return true;
   }

   private ConfigurationSection getSortSection() {
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         if ("SORT_CYCLE".equalsIgnoreCase(item.getType())) {
            return item.getSourceSection();
         }
      }

      return null;
   }

   private ZMenuItemDefinition findDynamicItemDefinition() {
      String expected = this.kind == Kind.RECENT ? "RECENT_ITEM" : this.kind == Kind.SEARCH ? "SEARCH_ITEM" : "FAVORITE_ITEM";
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         if (expected.equalsIgnoreCase(item.getType())) {
            return item;
         }
      }

      return null;
   }

   private String getSortMode(MenuSession session) {
      if (session instanceof RecentTransactionsSession) {
         return ((RecentTransactionsSession)session).getSortMode();
      }

      if (session instanceof SearchResultsSession) {
         return ((SearchResultsSession)session).getSortMode();
      }

      if (session instanceof FavoritesSession) {
         return ((FavoritesSession)session).getSortMode();
      }

      return session instanceof CustomMenuSession ? ((CustomMenuSession)session).getSortMode() : null;
   }

   private String getQuery(MenuSession session) {
      if (session instanceof SearchResultsSession) {
         return ((SearchResultsSession)session).getQuery();
      }

      return session instanceof CustomMenuSession ? ((CustomMenuSession)session).getQuery() : null;
   }

   private String dynamicActionKey(Entry entry) {
      if (this.kind == Kind.RECENT && entry.getRecentEntry() != null) {
         return "recent-item:" + entry.getRecentEntry().getShopId() + ":" + entry.getRecentEntry().getItemId() + ":" + entry.getRecentEntry().getAction().name();
      }

      if (this.kind == Kind.SEARCH) {
         return "search-item:" + entry.getItem().getShop().getId() + ":" + entry.getItem().getId();
      }

      return "favorite-item:" + entry.getItem().getShop().getId() + ":" + entry.getItem().getId();
   }

   public static List<Entry> resolveEntries(ZaminShopPlugin plugin, Kind kind, Player player, String query) {
      if (plugin == null || player == null) {
         return Collections.emptyList();
      }

      switch (kind) {
         case SEARCH:
            return resolveSearchEntries(plugin, player, query);
         case RECENT:
            return resolveRecentEntries(plugin, player);
         case FAVORITES:
            return resolveFavoriteEntries(plugin, player);
         default:
            return Collections.emptyList();
      }
   }

   private static List<Entry> resolveSearchEntries(ZaminShopPlugin plugin, Player player, String query) {
      if (query == null || query.trim().isEmpty()) {
         return Collections.emptyList();
      }

      List<Entry> entries = new ArrayList<>();
      for(ShopItem result : plugin.getShopManager().searchShopItems(player, query)) {
         entries.add(new Entry(result, null));
      }

      return entries;
   }

   private static List<Entry> resolveRecentEntries(ZaminShopPlugin plugin, Player player) {
      List<Entry> entries = new ArrayList<>();
      List<RecentTransactionEntry> recentEntries = plugin.getRecentTransactionService().getEntries(player.getUniqueId());

      for(RecentTransactionEntry recentEntry : recentEntries) {
         Shop shop = plugin.getShopManager().getShopById(recentEntry.getShopId());
         if (shop == null || !shop.hasAccess(player) || plugin.getShopManager().isShopWorldBlocked(player, shop)) {
            continue;
         }

         ShopItem item = shop.getShopItem(recentEntry.getItemId());
         if (item == null || !plugin.getShopManager().isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
            continue;
         }

         entries.add(new Entry(item, recentEntry));
         if (entries.size() >= Settings.recentMenuMaxRecordsPerPlayer) {
            break;
         }
      }

      return entries;
   }

   private static List<Entry> resolveFavoriteEntries(ZaminShopPlugin plugin, Player player) {
      List<Entry> entries = new ArrayList<>();
      for(FavoriteEntry favoriteEntry : plugin.getFavoriteService().getEntries(player.getUniqueId())) {
         Shop shop = plugin.getShopManager().getShopById(favoriteEntry.getShopId());
         if (shop == null || !shop.hasAccess(player) || plugin.getShopManager().isShopWorldBlocked(player, shop)) {
            continue;
         }

         ShopItem item = shop.getShopItem(favoriteEntry.getItemId());
         if (item == null || !plugin.getShopManager().isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
            continue;
         }

         entries.add(new Entry(item, null));
      }

      return entries;
   }

   private static boolean isDynamicType(String type) {
      return "RECENT_ITEM".equals(type) || "FAVORITE_ITEM".equals(type) || "SEARCH_ITEM".equals(type);
   }

   private static String defaultMenuId(Kind kind) {
      return kind == Kind.RECENT ? "recent" : kind == Kind.SEARCH ? "search" : "favorites";
   }

   public static List<Integer> parseSlots(ConfigurationSection section) {
      return ZMenuLoader.parseSlots(section);
   }

   public static List<Integer> parseSlotTokens(List<String> tokens) {
      return ZMenuLoader.parseSlotTokens(new ArrayList<>(tokens));
   }

   public static String cycleMode(List<String> modes, String current, String defaultMode, int direction) {
      if (modes == null || modes.isEmpty()) {
         return defaultMode;
      }

      int index = modes.indexOf(current);
      if (index < 0) {
         index = modes.indexOf(defaultMode);
      }

      if (index < 0) {
         index = 0;
      }

      int next = (index + direction) % modes.size();
      if (next < 0) {
         next += modes.size();
      }

      return modes.get(next);
   }

   public static Map<String, List<String>> parseClickActions(ConfigurationSection section) {
      return ZMenuLoader.parseClickActions(section);
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private static int normalizeSize(int size) {
      int normalized = Math.max(9, Math.min(54, size));
      return normalized % 9 == 0 ? normalized : ((normalized / 9) + 1) * 9;
   }

   private static final class PageState {
      private final int page;
      private final int maxPage;
      private final int start;
      private final int end;
      private final List<Integer> slots;
      private final boolean hasPrevious;
      private final boolean hasNext;

      private PageState(int page, int maxPage, int start, int end, List<Integer> slots, boolean hasPrevious, boolean hasNext) {
         this.page = page;
         this.maxPage = maxPage;
         this.start = start;
         this.end = end;
         this.slots = slots;
         this.hasPrevious = hasPrevious;
         this.hasNext = hasNext;
      }
   }
}
