package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import net.zaminmc.zaminshop.gui.pagination.MenuPageState;
import net.zaminmc.zaminshop.gui.pagination.MenuPaginationService;
import net.zaminmc.zaminshop.gui.pagination.PaginationLayout;
import net.zaminmc.zaminshop.inventory.FavoritesInventoryHolder;
import net.zaminmc.zaminshop.inventory.RecentTransactionsInventoryHolder;
import net.zaminmc.zaminshop.inventory.SearchResultsInventoryHolder;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.text.InventoryTitleResolver;
import net.zaminmc.zaminshop.service.favorite.FavoriteEntry;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfiguredListMenu {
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
   private final MenuPlaceholderContextBuilder placeholderContextBuilder;
   private final MenuPaginationService paginationService;
   private final MenuDiagnostics diagnostics;

   public ConfiguredListMenu(ZaminShopPlugin main, Kind kind, ZMenuDefinition definition) {
      this.main = main;
      this.kind = kind;
      this.definition = definition == null ? new ZMenuDefinition(defaultMenuId(kind), "", 54, 0, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, Collections.emptyMap()) : definition;
      this.requirementEvaluator = new ZMenuRequirementEvaluator(main);
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(main);
      this.paginationService = new MenuPaginationService();
      this.diagnostics = new MenuDiagnostics(main);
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
      MenuPageState pageState = this.resolvePageState(session, entries);
      int size = this.resolveInventorySize(player, session, entries.isEmpty(), pageState);
      String rawTitle = PlaceholderUtils.apply(player, firstNonBlank(this.definition.getTitle(), this.kind == Kind.RECENT ? "&8Recent Items" : this.kind == Kind.SEARCH ? "&8Search Results" : "&8Favorite Items"), this.createMenuPlaceholders(player, session, entries.size(), pageState));
      String title = (new InventoryTitleResolver((new ServerCapabilityDetector()).detect())).resolve(rawTitle);
      Inventory inventory = this.kind == Kind.RECENT ? (new RecentTransactionsInventoryHolder(size, ChatUtils.fixColors(title))).getInventory() : this.kind == Kind.SEARCH ? (new SearchResultsInventoryHolder(size, ChatUtils.fixColors(title))).getInventory() : (new FavoritesInventoryHolder(size, ChatUtils.fixColors(title))).getInventory();
      String sortMode = this.resolveSortMode(session);
      MenuSlotBindingService slotBinder = new MenuSlotBindingService();
      session.resetActions();
      session.setMenuId(this.definition.getId());
      session.setCloseActions(this.definition.getCloseActions());
      this.renderConfiguredItems(player, session, inventory, entries.isEmpty(), sortMode, entries.size(), pageState, slotBinder);
      this.renderDynamicItems(player, session, inventory, entries, sortMode, pageState, slotBinder);
      return inventory;
   }

   private int resolveInventorySize(Player player, MenuSession session, boolean empty, MenuPageState pageState) {
      if (!this.definition.isDynamicSize()) {
         return normalizeSize(this.definition.getSize());
      }

      int highestSlot = 8;
      Map<String, String> placeholders = this.createMenuPlaceholders(player, session, pageState.getEnd(), pageState);
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         if (!item.isVisibleOnPage(pageState.getPage() + 1)) {
            continue;
         }

         String type = item.getType().toUpperCase(Locale.ROOT);
         if (isDynamicType(type)) {
            continue;
         }

         if (!empty && item.isShowWhenEmpty()) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), this.placeholderContextBuilder.createContext(player, session, null, null, placeholders))) {
            continue;
         }

         if (!this.shouldRenderPageControl(type, item, pageState)) {
            continue;
         }

         for(int slot : ZMenuLoader.resolveSlotsForPage(item.getSourceSection(), pageState)) {
            highestSlot = Math.max(highestSlot, slot);
         }
      }

      for(int slot : pageState.getSlots()) {
         highestSlot = Math.max(highestSlot, slot);
      }

      // Dynamic list menus stay aligned to full inventory rows while still
      // shrinking when only a compact slot layout is needed.
      return normalizeSize(highestSlot + 1);
   }

   private void renderConfiguredItems(Player player, MenuSession session, Inventory inventory, boolean empty, String sortMode, int resultCount, MenuPageState pageState, MenuSlotBindingService slotBinder) {
      Map<String, String> menuPlaceholders = this.createMenuPlaceholders(player, session, resultCount, pageState);
      for(ZMenuItemDefinition item : this.definition.getItems().values()) {
         ConfigurationSection section = item.getSourceSection();
         if (section == null) {
            continue;
         }

         String type = item.getType().toUpperCase(Locale.ROOT);
         if (isDynamicType(type)) {
            continue;
         }

         if (!item.isVisibleOnPage(pageState.getPage() + 1)) {
            continue;
         }

         if (!empty && item.isShowWhenEmpty()) {
            continue;
         }

         if (!this.requirementEvaluator.test(player, item.getViewRequirement(), this.placeholderContextBuilder.createContext(player, session, null, null, menuPlaceholders))) {
            continue;
         }

         if (!this.shouldRenderPageControl(type, item, pageState)) {
            continue;
         }

         if ("SORT_CYCLE".equals(type)) {
            this.renderSortItem(player, session, inventory, item, sortMode, pageState, slotBinder);
         } else {
            this.renderCustomItem(player, session, inventory, item, menuPlaceholders, pageState, slotBinder);
         }
      }
   }

   private void renderSortItem(Player player, MenuSession session, Inventory inventory, ZMenuItemDefinition definition, String sortMode, MenuPageState pageState, MenuSlotBindingService slotBinder) {
      ConfigurationSection section = definition.getSourceSection();
      if (section == null) {
         return;
      }

      ConfigurationSection current = section.getConfigurationSection("current." + sortMode);
      if (current == null) {
         current = section;
      }

      int priority = definition.getPriority();
      ItemStack rendered = this.createConfiguredItem(player, current, Collections.singletonMap("%zaminshop-sort-mode%", sortMode));
      if (rendered == null) {
         return;
      }

      Map<String, List<String>> actions = new HashMap<>();
      actions.put("left", Collections.singletonList("[sort_next]"));
      actions.put("right", Collections.singletonList("[sort_previous]"));
      actions.put("shift_left", Collections.singletonList("[sort_reset]"));
      actions.put("shift_right", Collections.singletonList("[sort_reset]"));

      for(int slot : ZMenuLoader.resolveSlotsForPage(definition.getSourceSection(), pageState)) {
         if (slotBinder.place(inventory, slot, priority, rendered)) {
            slotBinder.bindConfigured(session, slot, "sort-cycle:" + slot, actions, Collections.emptyMap(), definition.getMetadata());
         }
      }
   }

   private void renderCustomItem(Player player, MenuSession session, Inventory inventory, ZMenuItemDefinition definition, Map<String, String> placeholders, MenuPageState pageState, MenuSlotBindingService slotBinder) {
      ConfigurationSection section = definition.getSourceSection();
      if (section == null) {
         return;
      }

      ItemStack item = this.createConfiguredItem(player, section, placeholders);
      if (item == null) {
         return;
      }

      int priority = definition.getPriority();
      for(int slot : ZMenuLoader.resolveSlotsForPage(definition.getSourceSection(), pageState)) {
         if (slotBinder.place(inventory, slot, priority, item)) {
            slotBinder.bindConfigured(session, slot, "custom:" + slot, definition.getClickActions(), definition.getClickRequirements(), definition.getMetadata());
         }
      }
   }

   private void renderDynamicItems(Player player, MenuSession session, Inventory inventory, List<Entry> rawEntries, String sortMode, MenuPageState pageState, MenuSlotBindingService slotBinder) {
      ZMenuItemDefinition dynamicDefinition = this.findDynamicItemDefinition();
      ConfigurationSection section = this.resolveDynamicItemSection(dynamicDefinition);
      if (section == null) {
         return;
      }

      List<Integer> slots = pageState.getSlots();
      if (slots.isEmpty()) {
         return;
      }
      int priority = dynamicDefinition == null ? 0 : dynamicDefinition.getPriority();

      List<Entry> entries = new ArrayList<>(rawEntries);
      this.sortEntries(player, entries, sortMode);
      int start = pageState.getStart();
      int end = Math.min(entries.size(), pageState.getEnd());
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
         if (!slotBinder.canPlace(slot, priority)) {
            continue;
         }

         ItemStack item = this.createDynamicItem(player, section, entry);
         if (item == null) {
            continue;
         }
         inventory.setItem(slot, item);
         slotBinder.reserve(slot, priority);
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

         slotBinder.bindDynamic(session, slot, this.dynamicActionKey(entry), entry.getItem(), this.kind.name(), entry.getRecentEntry() == null ? null : entry.getRecentEntry().getAction(), dynamicDefinition == null ? Collections.emptyMap() : dynamicDefinition.getClickActions(), dynamicDefinition == null ? Collections.emptyMap() : dynamicDefinition.getClickRequirements(), dynamicDefinition == null ? Collections.emptyMap() : dynamicDefinition.getMetadata());
      }
   }

   private ItemStack createDynamicItem(Player player, ConfigurationSection section, Entry entry) {
      ItemStack display = entry.getItem().getPlaceholder() == null ? entry.getItem().getItem().clone() : entry.getItem().getPlaceholder().clone();
      Map<String, String> placeholders = this.createEntryPlaceholders(player, entry);
      ItemMeta meta = display.getItemMeta();
      if (meta != null) {
         String displayName = firstNonBlank(section.getString("display-name"), section.getString("display_name"));
         if (displayName != null && !displayName.isEmpty()) {
            meta.setDisplayName(ChatUtils.fixColors(PlaceholderUtils.apply(player, displayName, placeholders)));
         }

         if (section.isList("lore")) {
            meta.setLore(ChatUtils.fixColors(PlaceholderUtils.apply(player, section.getStringList("lore"), placeholders)));
         }

         display.setItemMeta(meta);
      }

      return ItemUtils.applyViewerPlaceholders(player, display, placeholders);
   }

   private ItemStack createConfiguredItem(Player player, ConfigurationSection section, Map<String, String> placeholders) {
      String material = PlaceholderUtils.apply(player, section.getString("material", "STONE"), placeholders);
      try {
         return ConfiguredItemRenderer.render(player, section, material, placeholders);
      } catch (RuntimeException exception) {
         String warningKey = this.definition.getId() + ":" + section.getCurrentPath() + ":" + material;
         this.diagnostics.warningOnce(warningKey, Lang.WARN_GUI_ITEM_SKIPPED.format("%menu%", this.definition.getId(), "%item%", itemKey(section), "%material%", material, "%reason%", exception.getMessage()));
         return null;
      }
   }

   private Map<String, String> createEntryPlaceholders(Player player, Entry entry) {
      return this.placeholderContextBuilder.createListEntry(player, entry);
   }

   private Map<String, String> createMenuPlaceholders(Player player, MenuSession session, int resultCount, MenuPageState pageState) {
      return this.placeholderContextBuilder.createMenu(player, pageState.getPage() + 1, pageState.getMaxPage() + 1, this.getQuery(session), resultCount);
   }

   private void sortEntries(Player player, List<Entry> entries, String sortMode) {
      if ("RELEVANCE".equalsIgnoreCase(sortMode)) {
         return;
      } else if ("OLDEST".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparingLong((entry) -> entry.getRecentEntry() == null ? 0L : entry.getRecentEntry().getTimestamp()));
      } else if ("MOST_BOUGHT".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparingInt((Entry entry) -> this.countRecentBuys(player, entry)).reversed().thenComparing((entry) -> this.displayName(player, entry), String.CASE_INSENSITIVE_ORDER));
      } else if ("USEFUL".equalsIgnoreCase(sortMode)) {
         entries.sort(java.util.Comparator.comparing((Entry entry) -> !this.isAffordable(player, entry)).thenComparing(java.util.Comparator.comparingInt((Entry entry) -> this.countRecentBuys(player, entry)).reversed()).thenComparing((entry) -> this.displayName(player, entry), String.CASE_INSENSITIVE_ORDER));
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

   private int countRecentBuys(Player player, Entry entry) {
      if (this.main == null || this.main.getRecentTransactionService() == null || player == null || entry == null || entry.getItem() == null || entry.getItem().getShop() == null) {
         return 0;
      }

      String shopId = entry.getItem().getShop().getId();
      String itemId = entry.getItem().getId();
      int count = 0;
      for(RecentTransactionEntry recentEntry : this.main.getRecentTransactionService().getEntries(player)) {
         if (recentEntry.getAction() == net.zaminmc.zaminshop.service.recent.RecentTransactionAction.BUY && shopId.equalsIgnoreCase(recentEntry.getShopId()) && itemId.equalsIgnoreCase(recentEntry.getItemId())) {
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

   private MenuPageState resolvePageState(MenuSession session, List<Entry> entries) {
      ZMenuItemDefinition dynamicSection = this.findDynamicItemDefinition();
      List<Integer> fallbackSlots = dynamicSection == null ? Collections.emptyList() : dynamicSection.getSlots();
      PaginationLayout layout = this.definition.getPaginationLayout();
      String familyKey = this.kind == Kind.RECENT ? "recent-item-slots" : this.kind == Kind.SEARCH ? "search-item-slots" : "favorite-item-slots";
      return this.paginationService.resolveListPage(session, layout, familyKey, fallbackSlots, Math.max(0, entries.size()));
   }

   private boolean shouldRenderPageControl(String type, ZMenuItemDefinition item, MenuPageState pageState) {
      ConfigurationSection section = item.getSourceSection();
      boolean showWhenUnavailable = section != null && section.getBoolean("show-when-unavailable", false);
      return this.paginationService.shouldRenderControl(item, showWhenUnavailable, pageState);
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

   private ConfigurationSection resolveDynamicItemSection(ZMenuItemDefinition dynamicDefinition) {
      if (dynamicDefinition != null && dynamicDefinition.getSourceSection() != null) {
         return dynamicDefinition.getSourceSection();
      }

      YamlConfiguration synthetic = new YamlConfiguration();
      ConfigurationSection section = synthetic.createSection("item");
      if (this.kind == Kind.RECENT) {
         section.set("display-name", firstNonBlank(Settings.recentMenuItemDisplayName, "&e%zaminshop-item%"));
         section.set("lore", Settings.recentMenuItemLore == null ? Collections.emptyList() : new ArrayList<String>(Settings.recentMenuItemLore));
      } else if (this.kind == Kind.FAVORITES) {
         section.set("display-name", firstNonBlank(Settings.favoriteMenuItemDisplayName, "&e%zaminshop-item%"));
         section.set("lore", Settings.favoriteMenuItemLore == null ? Collections.emptyList() : new ArrayList<String>(Settings.favoriteMenuItemLore));
      } else {
         return null;
      }

      return section;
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
      List<RecentTransactionEntry> recentEntries = plugin.getRecentTransactionService().getEntries(player);
      int limit = Settings.resolveRecentMenuLimit(player);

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
         if (limit != Integer.MAX_VALUE && entries.size() >= limit) {
            break;
         }
      }

      return entries;
   }

   private static List<Entry> resolveFavoriteEntries(ZaminShopPlugin plugin, Player player) {
      List<Entry> entries = new ArrayList<>();
      for(FavoriteEntry favoriteEntry : plugin.getFavoriteService().getEntries(player)) {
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

   private static String itemKey(ConfigurationSection section) {
      if (section == null || section.getCurrentPath() == null) {
         return "unknown";
      }

      String path = section.getCurrentPath();
      int separator = Math.max(path.lastIndexOf('.'), path.lastIndexOf('/'));
      return separator >= 0 ? path.substring(separator + 1) : path;
   }

   private static int normalizeSize(int size) {
      int normalized = Math.max(9, Math.min(54, size));
      return normalized % 9 == 0 ? normalized : ((normalized / 9) + 1) * 9;
   }
}
