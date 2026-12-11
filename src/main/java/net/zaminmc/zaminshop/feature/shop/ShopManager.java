package net.zaminmc.zaminshop.feature.shop;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.Set;
import java.util.Locale;
import java.util.logging.Logger;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadResult;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadScope;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.model.enchantment.EnchantmentNames;
import net.zaminmc.zaminshop.event.ShopsPostLoadEvent;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.exception.shop.ShopsNotLoadedException;
import net.zaminmc.zaminshop.gui.click.GuiClickActions;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService.ListKind;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService.PendingTrade;
import net.zaminmc.zaminshop.service.favorite.FavoriteEntry;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.feature.shop.item.ShopLink;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.feature.shop.runtime.ShopRegistry;
import net.zaminmc.zaminshop.feature.shop.runtime.ShopRuntime;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.ListUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import net.zaminmc.zaminshop.util.collection.ValidatedListsPair;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * The single shop facade. Every menu is an embedded DeluxeMenus engine menu;
 * this class prepares the per-player menu data snapshot ({@link EngineMenuDataService}),
 * runs the open checks (access, world block, page bounds, deny-direct-access)
 * and opens the engine menu. Transactions always flow through the same
 * {@code handle*} methods the menu action bridge uses.
 */
public class ShopManager {
   public Set<Shop> shops;
   private ZaminShopPlugin main;
   private PlatformScheduler scheduler;
   private ShopPermissionService permissionService;
   private ShopPriceService priceService;
   private ShopOpenService openService;
   private ShopSearchService searchService;
   private FavoriteShopService favoriteShopService;
   private RecentPurchaseService recentPurchaseService;
   private ShopItemLookupService itemLookupService;
   private ShopCloseService closeService;
   private ShopTransactionActionService transactionActionService;
   private ShopReloadService reloadService;
   private final ShopRuntime runtime;
   private final ShopRegistry registry;

   public ShopManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.runtime = new ShopRuntime();
      this.registry = new ShopRegistry(plugin);
      this.shops = this.runtime.getShops();
      this.scheduler = ZaminShopPlugin.scheduler();
      this.permissionService = new ShopPermissionService();
      this.priceService = new ShopPriceService(plugin);
      this.openService = new ShopOpenService(plugin, this, this.permissionService);
      this.searchService = new ShopSearchService(plugin, this.permissionService);
      this.favoriteShopService = new FavoriteShopService(plugin, this);
      this.recentPurchaseService = new RecentPurchaseService(plugin, this);
      this.itemLookupService = new ShopItemLookupService();
      this.closeService = new ShopCloseService(plugin);
      this.transactionActionService = new ShopTransactionActionService(plugin);
      this.reloadService = new ShopReloadService(plugin, this);
   }

   public Set<Shop> getShops() throws ShopsNotLoadedException {
      if (!this.areShopsLoaded()) {
         throw new ShopsNotLoadedException();
      }

      return this.shops;
   }

   public boolean areShopsLoaded() {
      return this.runtime.isShopsLoaded();
   }

   public ShopLoadReport getLastLoadReport() {
      return this.runtime.getLastLoadReport();
   }

   public ShopReloadService getReloadService() {
      return this.reloadService;
   }

   public ShopLoadReport reloadCategory(String categoryId) {
      ReloadResult result = this.main.getLifecycle().reloadScoped(ReloadScope.category(categoryId));
      return result == null ? new ShopLoadReport() : result.getShopLoadReport();
   }

   /**
    * Reloads the whole single-shop catalog (main menu plus categories) without
    * re-reading the global configuration files.
    */
   public ShopLoadReport reloadShop() {
      ReloadResult result = this.main.getLifecycle().reloadScoped(ReloadScope.shop());
      return result == null ? new ShopLoadReport() : result.getShopLoadReport();
   }

   void updateLastLoadReport(ShopLoadReport report) {
      if (report != null) {
         this.runtime.setLastLoadReport(report);
      }
   }

   public void setShopCatalog(ShopCatalog catalog) {
      this.runtime.replaceCatalog(catalog);
      this.refreshCommandMappings();
   }

   void applyPreparedRuntime(ShopCatalog catalog, Set<Shop> shops, ShopLoadReport report) {
      this.runtime.replaceAll(catalog, shops, report);
      this.searchService.rebuildIndex(this.shops);
   }

   void replaceShops(Set<Shop> shops) {
      this.runtime.replaceShops(shops);
   }

   private void refreshCommandMappings() {
      this.registry.refreshCommandMappings(this.runtime);
   }

   public ShopCatalog getShopCatalog() {
      return this.runtime.getCatalog();
   }

   public Map<String, String> getShopCommands() {
      return Collections.unmodifiableMap(this.runtime.getShopByCommand());
   }

   void refreshCommandMappingsInternal() {
      this.refreshCommandMappings();
   }

   public Shop resolveShopByCommand(String label, String[] args) {
      String normalizedCommand = normalizeOpenCommand(label, args);
      if (normalizedCommand.isEmpty()) {
         return null;
      }

      String shopId = this.runtime.getShopByCommand().get(normalizedCommand);
      return shopId == null ? null : this.resolveShop(shopId);
   }

   public void load() {
      this.runtime.setLastLoadReport(this.reloadService.loadInto(this.shops));
      this.refreshCommandMappings();
      this.searchService.rebuildIndex(this.shops);
      this.runtime.setShopsLoaded(true);
   }

   // ------------------------------------------------------------------
   // Menu ids (engine menu + serialized back-chain target)
   // ------------------------------------------------------------------

   /** Engine menu id of the shop main menu. */
   public static final String MAIN_MENU_ID = ShopCatalog.MAIN_MENU_ID;
   public static final String CATEGORY_MENU_ID = "category";
   public static final String AMOUNT_SELECTOR_MENU_ID = ShopCatalog.AMOUNT_SELECTOR;
   public static final String BULK_BUY_MENU_ID = ShopCatalog.BULK_BUY;
   public static final String BULK_SELL_MENU_ID = ShopCatalog.BULK_SELL;
   public static final String PURCHASE_CONFIRMATION_MENU_ID = ShopCatalog.PURCHASE_CONFIRMATION;
   public static final String CURRENCY_SELECTION_MENU_ID = "currency-selection";

   private static String mainTarget() {
      return MAIN_MENU_ID;
   }

   private static String categoryTarget(Shop shop, int page) {
      return CATEGORY_MENU_ID + ":" + shop.getId() + ":" + Math.max(1, page);
   }

   private static String listTarget(ListKind kind, int page, String sortMode) {
      return kind.id + ":" + Math.max(1, page) + ":" + (sortMode == null ? "" : sortMode.trim());
   }

   private static boolean isPendingMenuTarget(String target) {
      return AMOUNT_SELECTOR_MENU_ID.equals(target) || BULK_BUY_MENU_ID.equals(target)
         || BULK_SELL_MENU_ID.equals(target) || PURCHASE_CONFIRMATION_MENU_ID.equals(target);
   }

   // ------------------------------------------------------------------
   // Engine menu opening
   // ------------------------------------------------------------------

   /**
    * Opens an engine menu and records the tracking state: the full serialized
    * target becomes {@code openMenuId}, the previous menu becomes the back
    * chain target and {@code switchingGui} guards the internal transition.
    *
    * @return true when the engine menu exists and was opened
    */
   private boolean openEngineMenu(Player player, PlayerData playerData, String menuId, String fullTarget, Map<String, String> args) {
      Menu menu = Menu.getMenuByName(menuId).orElse(null);
      if (menu == null) {
         return false;
      }

      if (playerData == null) {
         playerData = this.tryLoadPlayerData(player);
      }

      if (playerData != null) {
         playerData.setSwitchingGui(true);
         if (this.main.getMenuNavigationService() != null) {
            this.main.getMenuNavigationService().prepareTransition(playerData, fullTarget);
         }
      }

      menu.openMenu(player, args, null);

      if (playerData != null) {
         playerData.setOpenMenuId(fullTarget);
         ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> {
            PlayerData data = this.tryLoadPlayerData(player);
            if (data != null && fullTarget.equals(data.getOpenMenuId())) {
               data.setSwitchingGui(false);
            }
         }, 3L);
      }
      return true;
   }

   private PlayerData tryLoadPlayerData(Player player) {
      if (player == null || this.main.getPlayerManager() == null || !this.main.getPlayerManager().isPlayerLoaded(player)) {
         return null;
      }

      try {
         return this.main.getPlayerManager().getPlayerData(player);
      } catch (PlayerDataNotLoadedException ignored) {
         return null;
      }
   }

   // ------------------------------------------------------------------
   // Shop main menu
   // ------------------------------------------------------------------

   public void openShopDirectory(Player player) {
      this.openShopDirectory(player, false);
   }

   public void openShopDirectory(final Player player, final boolean bypassShopAccess) {
      this.openShopMain(player, bypassShopAccess, null);
   }

   /**
    * Opens the shop main menu of the one global shop.
    */
   public void openShopMain(final Player player, final boolean bypassShopAccess, final String previousMenuId) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }

      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      PlayerData playerData = this.tryLoadPlayerData(player);
      if (menuData == null || playerData == null) {
         this.notice(player, NotificationKey.INVALID_SHOP, Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", "main-menu"));
         return;
      }

      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().updateMenuContext(player, "MAIN", (Shop) null, 0, (String) null);
      }

      playerData.setBypassShopAccessForCurrentMenu(bypassShopAccess);
      menuData.prepareMainMenu(player);
      if (!this.openEngineMenu(player, playerData, MAIN_MENU_ID, mainTarget(), null)) {
         this.notice(player, NotificationKey.INVALID_SHOP, Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", "main-menu"));
      }
   }

   // ------------------------------------------------------------------
   // Category menus
   // ------------------------------------------------------------------

   public void openShopMenu(Player player, String shopId, boolean directAccess) {
      this.openService.openShopMenu(player, shopId, directAccess);
   }

   public void openShopMenu(Player player, String shopId, int page, boolean directAccess) {
      this.openService.openShopMenu(player, shopId, page, directAccess);
   }

   public void openShopMenu(Player player, Shop shop, boolean directAccess) {
      this.openService.openShopMenu(player, shop, directAccess);
   }

   public void openShopMenu(Player player, Shop shop, int page, boolean directAccess) {
      this.openService.openShopMenu(player, shop, page, directAccess);
   }

   /**
    * Re-opens the engine category menu for the given shop page after refreshing
    * the slot snapshot. The open checks (access, world block, deny-direct-access)
    * always run through {@link ShopOpenService}.
    */
   public void reopenShopMenu(Player player, Shop shop, int page) {
      if (shop == null || !this.runtime.isShopsLoaded()) {
         return;
      }

      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      if (menuData == null) {
         return;
      }

      menuData.prepareCategory(player, shop, page);
      PlayerData playerData = this.tryLoadPlayerData(player);
      java.util.Map<String, String> args = new LinkedHashMap<String, String>();
      args.put("category", shop.getId());
      args.put("page", String.valueOf(Math.max(1, page)));
      if (!this.openEngineMenu(player, playerData, CATEGORY_MENU_ID, categoryTarget(shop, page), args) && playerData != null) {
         playerData.setSwitchingGui(false);
      }
   }

   // ------------------------------------------------------------------
   // List menus (favorites / recent / search results)
   // ------------------------------------------------------------------

   public void openRecentTransactions(final Player player) {
      this.openRecentTransactions(player, null, 0, false);
   }

   public void openRecentTransactions(final Player player, final String requestedSortMode, final int requestedPage) {
      this.openRecentTransactions(player, requestedSortMode, requestedPage, false);
   }

   public void openRecentTransactions(final Player player, final String requestedSortMode, final int requestedPage, final boolean compactMode) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }

      if (!Settings.recentMenuEnabled) {
         this.notice(player, NotificationKey.RECENT_DISABLED, Lang.MSG_RECENT_DISABLED.toMsg());
         return;
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            ShopManager.this.main.getRecentTransactionService().ensureLoaded(player, () -> {
               if (!player.isOnline() || !ShopManager.this.main.getPlayerManager().isPlayerLoaded(player)) {
                  return;
               }

               ShopManager.this.openListMenu(player, ListKind.RECENT, Math.max(1, requestedPage), requestedSortMode);
            });
         }

         public void onFailure(PlayerData playerData) {
            player.sendMessage(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   public void openFavorites(final Player player) {
      this.openFavorites(player, null, 0, false);
   }

   public void openFavorites(final Player player, final String requestedSortMode, final int requestedPage) {
      this.openFavorites(player, requestedSortMode, requestedPage, false);
   }

   public void openFavorites(final Player player, final String requestedSortMode, final int requestedPage, final boolean compactMode) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            ShopManager.this.main.getFavoriteService().ensureLoaded(player, () -> {
               if (!player.isOnline() || !ShopManager.this.main.getPlayerManager().isPlayerLoaded(player)) {
                  return;
               }

               ShopManager.this.openListMenu(player, ListKind.FAVORITES, Math.max(1, requestedPage), requestedSortMode);
            });
         }

         public void onFailure(PlayerData playerData) {
            player.sendMessage(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   /**
    * Prepares the list snapshot and opens the engine list menu.
    *
    * @return true when the engine menu exists and was opened
    */
   public boolean openListMenu(Player player, ListKind kind, int page, String sortMode) {
      if (player == null || kind == null || !this.runtime.isShopsLoaded()) {
         return false;
      }

      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      if (menuData == null) {
         return false;
      }

      if (kind == ListKind.SEARCH) {
         // The search list always re-opens from the stored query snapshot.
         String storedQuery = menuData.replaceZshopTokens(player, "%zshop_search_query%");
         if (storedQuery == null || storedQuery.trim().isEmpty()) {
            this.requestSearchInput(player, null, null);
            return true;
         }
         return this.openSearchListMenu(player, storedQuery, page, sortMode);
      }

      menuData.prepareList(player, kind, Math.max(1, page), sortMode, null);
      if (this.main.getPlaceholderContextService() != null) {
         String menuType = kind == ListKind.FAVORITES ? "FAVORITES" : "RECENT_TRANSACTIONS";
         this.main.getPlaceholderContextService().updateMenuContext(player, menuType, (Shop) null, 0, null);
      }

      PlayerData playerData = this.tryLoadPlayerData(player);
      java.util.Map<String, String> args = new LinkedHashMap<String, String>();
      args.put("page", String.valueOf(Math.max(1, page)));
      if (sortMode != null && !sortMode.trim().isEmpty()) {
         args.put("sort", sortMode.trim());
      }

      boolean opened = this.openEngineMenu(player, playerData, kind.id, listTarget(kind, page, sortMode), args);
      if (!opened && playerData != null) {
         playerData.setSwitchingGui(false);
      }
      return opened;
   }

   /**
    * Opens the engine search results menu for an already resolved query.
    */
   private boolean openSearchListMenu(Player player, String query, int page, String sortMode) {
      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      PlayerData playerData = this.tryLoadPlayerData(player);
      if (menuData == null || playerData == null) {
         return false;
      }

      menuData.prepareList(player, ListKind.SEARCH, Math.max(1, page), sortMode, query);
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().updateMenuContext(player, "SEARCH_RESULTS", (Shop) null, 0, query);
      }

      java.util.Map<String, String> args = new LinkedHashMap<String, String>();
      args.put("page", String.valueOf(Math.max(1, page)));
      if (sortMode != null && !sortMode.trim().isEmpty()) {
         args.put("sort", sortMode.trim());
      }
      args.put("query", query == null ? "" : query);

      boolean opened = this.openEngineMenu(player, playerData, ListKind.SEARCH.id, listTarget(ListKind.SEARCH, page, sortMode), args);
      if (!opened) {
         playerData.setSwitchingGui(false);
      }
      return opened;
   }

   // ------------------------------------------------------------------
   // Search
   // ------------------------------------------------------------------

   public void openSearchResults(final Player player, final String query) {
      this.openSearchResults(player, query, null, 0, false, null, null);
   }

   public void requestSearchInput(final Player player, final String previousMenuId, final String forcedMode) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }
      if (!Settings.searchEnabled) {
         this.notice(player, NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
         return;
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         @Override
         public void onSuccess(PlayerData playerData) {
            if (ShopManager.this.main.getMenuInputService() != null) {
               ShopManager.this.main.getMenuInputService().requestSearch(player, playerData, previousMenuId == null ? "" : previousMenuId, forcedMode);
            }
         }

         @Override
         public void onFailure(PlayerData playerData) {
            player.sendMessage(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, false, null, null);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final String previousMenuId) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, false, previousMenuId, null);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final boolean compactMode, final String previousMenuId) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, compactMode, previousMenuId, null);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final boolean compactMode, final String previousMenuId, final String scopeShopId) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }

      if (!Settings.searchEnabled) {
         this.notice(player, NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
         return;
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            ShopSearchService.SearchResponse response = ShopManager.this.searchShopItems(player, query, scopeShopId);
            List<ShopItem> results = response.getResults();
            if (ShopManager.this.main.getPlaceholderContextService() != null) {
               ShopManager.this.main.getPlaceholderContextService().updateMenuContext(player, "SEARCH_RESULTS", (Shop) null, 0, response.getQuery());
               ShopManager.this.main.getPlaceholderContextService().setPlayerValue(player, "search-input", response.getQuery());
               ShopManager.this.main.getPlaceholderContextService().setPlayerValue(player, "search-count", String.valueOf(results.size()));
            }
            if (results.isEmpty()) {
               ShopManager.this.notice(player, NotificationKey.SEARCH_NO_RESULTS, response.getMessage(ShopManager.this.main));
               return;
            }

            ShopManager.this.openSearchListMenu(player, response.getQuery(), requestedPage, requestedSortMode);
         }

         public void onFailure(PlayerData playerData) {
            player.sendMessage(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   // ------------------------------------------------------------------
   // Back navigation
   // ------------------------------------------------------------------

   /**
    * Reopens the menu the player came from. The back chain target is the
    * serialized target recorded by {@code PlayerData#advanceBackTarget};
    * without one the shop main menu opens.
    */
   public void openPreviousMenu(Player player) {
      PlayerData playerData = this.tryLoadPlayerData(player);
      String target = playerData == null ? null : playerData.getPreviousMenuTarget();
      if (target == null || target.trim().isEmpty()) {
         this.openShopMain(player, false, null);
         return;
      }

      this.reopenMenuById(player, target);
   }

   /**
    * Re-opens an engine menu by serialized target or plain menu id. Used by the
    * input service to restore the menu a search or amount input was opened
    * from.
    *
    * @return true when a known menu was reopened
    */
   public boolean reopenMenuById(Player player, String target) {
      if (target == null || target.trim().isEmpty()) {
         this.openShopMain(player, false, null);
         return true;
      }

      PlayerData playerData = this.tryLoadPlayerData(player);
      if (playerData != null && this.reopenTarget(player, playerData, target.trim())) {
         return true;
      }

      String normalized = target.trim().toLowerCase(Locale.ROOT);
      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      if (isPendingMenuTarget(normalized) && menuData != null && menuData.getPendingTrade(player) != null) {
         playerData = playerData == null ? this.tryLoadPlayerData(player) : playerData;
         if (menuData.reopenPendingMenu(player, normalized)) {
            if (playerData != null) {
               playerData.setSwitchingGui(true);
               playerData.setOpenMenuId(normalized);
               ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> {
                  PlayerData data = this.tryLoadPlayerData(player);
                  if (data != null && normalized.equals(data.getOpenMenuId())) {
                     data.setSwitchingGui(false);
                  }
               }, 3L);
            }
            return true;
         }
      }

      if (MAIN_MENU_ID.equals(normalized) || "main".equals(normalized)) {
         this.openShopMain(player, false, null);
         return true;
      }

      ListKind kind = ListKind.byMenuId(normalized);
      if (kind != null) {
         return this.openListMenu(player, kind, 1, null);
      }

      this.openShopMain(player, false, null);
      return true;
   }

   /**
    * Parses a serialized back-chain target and reopens it.
    *
    * @return true when the target matched a known menu shape and was reopened
    */
   private boolean reopenTarget(Player player, PlayerData playerData, String target) {
      String[] parts = target.split(":");
      String menu = parts[0].trim().toLowerCase(Locale.ROOT);

      if (CATEGORY_MENU_ID.equals(menu) && parts.length >= 2) {
         Shop shop = this.resolveShop(parts[1]);
         if (shop == null) {
            return false;
         }

         int page = parts.length >= 3 ? parsePositiveInt(parts[2], 1) : 1;
         this.reopenShopMenu(player, shop, page);
         return true;
      }

      ListKind kind = ListKind.byMenuId(menu);
      if (kind != null) {
         int page = parts.length >= 2 ? parsePositiveInt(parts[1], 1) : 1;
         String sort = parts.length >= 3 && !parts[2].trim().isEmpty() ? parts[2].trim() : null;
         return this.openListMenu(player, kind, page, sort);
      }

      if (MAIN_MENU_ID.equals(menu)) {
         this.openShopMain(player, false, null);
         return true;
      }

      return false;
   }

   private static int parsePositiveInt(String value, int fallback) {
      try {
         return Math.max(1, Integer.parseInt(value.trim()));
      } catch (NumberFormatException ignored) {
         return fallback;
      }
   }

   // ------------------------------------------------------------------
   // Pending trade menus (amount selector / bulk / purchase confirmation)
   // ------------------------------------------------------------------

   /**
    * Registers the pending trade and opens the engine amount selector. The
    * currency-selection stage runs first when {@code currency-selection-before-amount-selector}
    * is enabled and more than one provider can serve the transaction.
    *
    * @return true when the trade flow was handled (menu opened or a terminal
    *         notice sent); false only when the engine amount selector is
    *         unavailable and the caller should fall back to a direct transaction
    */
   public boolean openAmountSelectorMenu(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action, int amount) {
      if (player == null || shop == null || item == null || action == null || !this.runtime.isShopsLoaded()) {
         return false;
      }

      PlayerData playerData = this.tryLoadPlayerData(player);
      if (playerData == null) {
         return false;
      }

      if (Settings.currencySelectionBeforeAmountSelector
            && this.main.getCurrencySelectionService().shouldSelect(player, item, action)
            && this.main.getCurrencySelectionService().open(player, playerData, item, action, amount, AMOUNT_SELECTOR_MENU_ID)) {
         return true;
      }

      if (!this.main.getCurrencySelectionService().canTransact(player, item, action)) {
         if (action == ShopManager.ShopAction.SELL) {
            this.notice(player, NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_ITEM_CANNOTSELL.toMsg());
         } else {
            this.notice(player, NotificationKey.ITEM_CANNOT_BUY, Lang.MSG_ITEM_CANNOTBUY.toMsg());
         }
         return true;
      }

      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      if (menuData == null) {
         return false;
      }

      menuData.preparePendingTrade(player, shop, item, action, amount);
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().updateMenuContext(player, "AMOUNT_SELECTION", shop, item.getPage(), null);
      }

      boolean opened = this.openEngineMenu(player, playerData, AMOUNT_SELECTOR_MENU_ID, AMOUNT_SELECTOR_MENU_ID, null);
      if (!opened) {
         playerData.setSwitchingGui(false);
      }
      return opened;
   }

   /**
    * Opens the engine bulk stacks menu for the pending trade.
    */
   public boolean openBulkMenu(Player player, boolean buy) {
      if (player == null || !this.runtime.isShopsLoaded()) {
         return false;
      }

      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      if (menuData == null || menuData.getPendingTrade(player) == null) {
         return false;
      }

      String menuId = buy ? BULK_BUY_MENU_ID : BULK_SELL_MENU_ID;
      PlayerData playerData = this.tryLoadPlayerData(player);
      if (playerData == null) {
         return false;
      }

      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().updateMenuContext(player,
            buy ? "AMOUNT_SELECTION_BULK_BUY" : "AMOUNT_SELECTION_BULK_SELL",
            menuData.getPendingTrade(player).shop, menuData.getPendingTrade(player).item.getPage(), null);
      }

      boolean opened = this.openEngineMenu(player, playerData, menuId, menuId, null);
      if (!opened) {
         playerData.setSwitchingGui(false);
      }
      return opened;
   }

   /**
    * Registers the pending trade and opens the engine purchase confirmation
    * menu. When the engine menu is unavailable the transaction executes
    * immediately so the confirmation semantics never silently drop.
    *
    * @param sourceMenuId the serialized target of the menu the confirmation was
    *        opened from (unused by the engine flow; kept for API stability)
    * @return true when the flow was handled
    */
   public boolean openPurchaseConfirmation(final Player player, final PlayerData playerData, final ShopItem shopItem, final int amount, final ShopManager.ShopAction action, final String sourceMenuId) {
      if (player == null || playerData == null || shopItem == null || !this.runtime.isShopsLoaded()) {
         return false;
      }

      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      if (menuData == null) {
         return false;
      }

      menuData.preparePendingTrade(player, shopItem.getShop(), shopItem, action, amount);
      if (this.main.getPlaceholderContextService() != null) {
         Shop shop = shopItem.getShop();
         double price = action == ShopManager.ShopAction.SELL ? shopItem.getSellPriceForAmount(player, amount) : shopItem.getBuyPriceForAmount(player, amount);
         this.main.getPlaceholderContextService().updateMenuContext(player, "CUSTOM", shop, shopItem.getPage(), null);
         this.main.getPlaceholderContextService().updateItemContext(player, shopItem, amount, price, null, null);
      }

      boolean opened = this.openEngineMenu(player, playerData, PURCHASE_CONFIRMATION_MENU_ID, PURCHASE_CONFIRMATION_MENU_ID, null);
      if (!opened) {
         // The engine confirmation menu is missing: keep the previous behavior
         // by executing the confirmed transaction immediately.
         if (action == ShopManager.ShopAction.SELL) {
            this.handleItemSell(player, shopItem, Math.max(1, amount), true, shouldNotifyTransactionFailure(), true);
         } else {
            this.executeEngineBuy(player, shopItem, Math.max(1, amount));
         }
         menuData.clearPendingContext(player);
      }
      return true;
   }

   /**
    * Closes the pending trade and returns to the serialized return target of
    * the pending trade (the category page the player started from), or the shop
    * main menu when nothing is recorded. Used by {@code [zshop_cancel_pending]}.
    */
   public void cancelPendingTrade(Player player) {
      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      PendingTrade trade = menuData == null ? null : menuData.clearPendingTrade(player);
      if (menuData != null) {
         menuData.clearPendingContext(player);
      }

      if (trade != null && trade.returnCategoryId != null && !trade.returnCategoryId.trim().isEmpty()) {
         Shop shop = this.resolveShop(trade.returnCategoryId);
         if (shop != null) {
            this.reopenShopMenu(player, shop, Math.max(1, trade.returnPage));
            return;
         }
      }

      this.openShopMain(player, false, null);
   }

   /**
    * Finishes a pending trade: clears the pending context and returns to the
    * source category page when the return-to-shop preference allows it,
    * otherwise closes the open engine menu.
    */
   public void finishPendingTrade(Player player, boolean returnToShop) {
      EngineMenuDataService menuData = this.main.getEngineMenuDataService();
      PendingTrade trade = menuData == null ? null : menuData.getPendingTrade(player);
      if (menuData != null) {
         menuData.clearPendingContext(player);
      }

      if (returnToShop && trade != null && trade.returnCategoryId != null && !trade.returnCategoryId.trim().isEmpty()) {
         Shop shop = this.resolveShop(trade.returnCategoryId);
         if (shop != null) {
            this.reopenShopMenu(player, shop, Math.max(1, trade.returnPage));
            return;
         }
      }

      // Nothing to return to: close the open engine menu.
      net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine engine = this.main.getDeluxeMenusEngine();
      if (engine != null && Menu.isInMenu(player)) {
         PlayerData playerData = this.tryLoadPlayerData(player);
         if (playerData != null && this.main.getMenuNavigationService() != null) {
            this.main.getMenuNavigationService().suppressCurrentClose(player, playerData);
         }
         Menu.closeMenu(engine, player, true, false);
      }
   }

   private static boolean shouldNotifyTransactionFailure() {
      return Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
   }

   /**
    * Runs the buy transaction through the same per-type dispatch the configured
    * {@code [buy]} action used (item, command, permission, enchantment).
    */
   public void executeEngineBuy(Player player, ShopItem item, int amount) {
      int safeAmount = Math.max(1, amount);
      boolean notifyFailure = shouldNotifyTransactionFailure();
      if (item.getType() == ShopItemType.ITEM) {
         this.handleItemBuy(player, item, safeAmount, true, notifyFailure);
      } else if (item.getType() == ShopItemType.COMMAND) {
         this.handleCommandBuy(player, item, safeAmount, true, notifyFailure);
      } else if (safeAmount == 1) {
         if (item.getType() == ShopItemType.PERMISSION) {
            this.handlePermissionBuy(player, item);
         } else if (item.getType() == ShopItemType.ENCHANTMENT) {
            this.handleEnchantmentBuy(player, item);
         }
      }
   }

   // ------------------------------------------------------------------
   // Transaction notifications for the engine click flows
   // ------------------------------------------------------------------

   /**
    * Sends the overwatcher blocked-item notice for the given action.
    *
    * @return true when the item is blocked and the notice was sent
    */
   public boolean notifyOverwatcherBlockedItem(Player player, ShopItem shopItem, ShopManager.ShopAction action) {
      if (this.main.getOverwatcherService() == null || !this.main.getOverwatcherService().isItemBlocked(shopItem)) {
         return false;
      }

      net.zaminmc.zaminshop.service.overwatcher.OverwatcherFinding finding = this.main.getOverwatcherService().getItemBlocker(shopItem);
      if (net.zaminmc.zaminshop.security.permission.PermissionManager.hasPermission(player, "zaminshop.admin.*")) {
         String findingId = finding == null ? "unknown" : finding.getFindingId();
         this.notice(player, NotificationKey.OVERWATCHER_BLOCKED, Lang.MSG_OVERWATCHER_BLOCKED_ITEM.toMsg().replace("%findingId%", findingId));
      } else if (action == ShopManager.ShopAction.SELL) {
         this.notice(player, NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_ITEM_CANNOTSELL.toMsg());
      } else {
         this.notice(player, NotificationKey.ITEM_CANNOT_BUY, Lang.MSG_ITEM_CANNOTBUY.toMsg());
      }

      return true;
   }

   // ------------------------------------------------------------------
   // Command mappings
   // ------------------------------------------------------------------

   public void logShopBreakdown() {
      if (this.shops.isEmpty()) {
         return;
      }

      List<String> shopSummaries = new ArrayList<String>();

      for(Shop shop : this.shops) {
         shopSummaries.add(shop.getId() + "=" + shop.getShopItems().size());
      }

      Collections.sort(shopSummaries);
      this.main.debug("shops: " + String.join(", ", shopSummaries));
   }

   public List<ShopItem> searchShopItems(Player player, String query) {
      return this.searchShopItems(player, query, null).getResults();
   }

   public ShopSearchService.SearchResponse searchShopItems(Player player, String query, String scopeShopId) {
      return this.searchService.search(player, this.shops, query, scopeShopId);
   }

   public Shop getShopById(String shopId) {
      return this.resolveShop(shopId);
   }

   private Shop getShopById(Set<Shop> shops, String shopId) {
      for(Shop shop : shops) {
         if (shop.getId().equalsIgnoreCase(shopId)) {
            return shop;
         }
      }

      return null;
   }

   /**
    * Resolves a category by id. Category ids are unique in the single-shop
    * architecture; the id is the category file name.
    */
   public Shop resolveShop(String shopId) {
      if (shopId == null || shopId.trim().isEmpty()) {
         return null;
      }

      return this.getShopById(this.shops, shopId.trim());
   }

   /**
    * Returns true when the given root label is one of the shop main menu's
    * registered open commands (for example "/shop" or a custom root label).
    */
   public boolean isShopCatalogCommand(String label) {
      ShopCatalog catalog = this.runtime.getCatalog();
      if (catalog == null || label == null || label.trim().isEmpty()) {
         return false;
      }

      String normalizedLabel = label.trim().toLowerCase(Locale.ROOT);
      for(String commandLabel : catalog.getCommandLabels()) {
         if (commandLabel != null && !commandLabel.trim().isEmpty()
            && normalizeOpenCommand(commandLabel).equals(normalizedLabel)) {
            return true;
         }
      }

      return false;
   }

   public void applyShopLore(ItemStack itemStack, Player player, Shop shop, ShopItem shopItem, double buyPrice, double sellPrice) {
      this.priceService.applyShopLore(itemStack, player, shop, shopItem, buyPrice, sellPrice);
   }

   public boolean isSearchableItemType(ShopItem item) {
      return this.searchService.isSearchableItemType(item);
   }

   public boolean isShopWorldBlocked(Player player, Shop shop) {
      return this.permissionService.isWorldBlocked(player, shop);
   }

   public List<ShopItem> findShopItemsByItemStack(Player player, ItemStack itemStack) {
      return this.itemLookupService.findAll(player, this.shops, itemStack);
   }

   public ShopItem findShopItemByItemStack(Player player, ItemStack itemStack, boolean compareStackSize) {
      return this.itemLookupService.find(player, this.shops, itemStack, compareStackSize);
   }

   public ShopItem findShopItemByItemStack(ItemStack itemStack, boolean compareStackSize) {
      return this.itemLookupService.find(this.shops, itemStack, compareStackSize);
   }

   public void closeAllGuis() {
      this.closeService.closeAllGuis();
   }

   public void closeGui(final Player player) {
      this.closeService.closeGui(player);
   }

   public ShopTransactionResult handleItemBuy(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.transactionActionService.buyItem(player, shopItem, amount, silent);
   }

   /**
    * Buys an item with independent success and routine failure notifications.
    *
    * @param player transaction owner
    * @param shopItem item definition
    * @param amount requested quantity
    * @param notifySuccess whether successful purchase feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @return completed transaction result
    */
   public ShopTransactionResult handleItemBuy(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.transactionActionService.buyItem(player, shopItem, amount, notifySuccess, notifyFailure);
   }

   public ShopTransactionResult handleItemSell(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.transactionActionService.sellItem(player, shopItem, amount, silent, sellAll);
   }

   /**
    * Sells an item with independent success and routine failure notifications.
    *
    * @param player transaction owner
    * @param shopItem item definition
    * @param amount requested quantity
    * @param notifySuccess whether successful sale feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @param sellAll whether the transaction should use sell-all logging behavior
    * @return completed transaction result
    */
   public ShopTransactionResult handleItemSell(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean sellAll) {
      return this.transactionActionService.sellItem(player, shopItem, amount, notifySuccess, notifyFailure, sellAll);
   }

   public ShopTransactionResult handleItemSellHand(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.transactionActionService.sellHand(player, shopItem, amount, silent, sellAll);
   }

   public ShopTransactionResult handleItemSellAll(Player player, ShopItem shopItem, boolean silent) {
      return this.transactionActionService.sellAll(player, shopItem, silent);
   }

   /**
    * Sells every matching item while allowing GUI callers to control routine
    * failure messages independently from success messages.
    *
    * @param player transaction owner
    * @param shopItem item definition
    * @param notifySuccess whether successful sale feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @return completed transaction result
    */
   public ShopTransactionResult handleItemSellAll(Player player, ShopItem shopItem, boolean notifySuccess, boolean notifyFailure) {
      return this.transactionActionService.sellAll(player, shopItem, notifySuccess, notifyFailure);
   }

   public ShopTransactionResult handleCommandBuy(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.transactionActionService.buyCommand(player, shopItem, amount, silent);
   }

   /**
    * Buys a command item with independent success and failure notifications.
    *
    * @param player transaction owner
    * @param shopItem command item definition
    * @param amount requested quantity
    * @param notifySuccess whether successful purchase feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @return completed transaction result
    */
   public ShopTransactionResult handleCommandBuy(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.transactionActionService.buyCommand(player, shopItem, amount, notifySuccess, notifyFailure);
   }

   public ShopTransactionResult handleEnchantmentBuy(Player player, ShopItem shopItem) {
      return this.transactionActionService.buyEnchantment(player, shopItem);
   }

   public ShopTransactionResult handlePermissionBuy(Player player, ShopItem shopItem) {
      return this.transactionActionService.buyPermission(player, shopItem);
   }

   private void notice(Player player, NotificationKey key, String message) {
      this.main.getNotificationService().send(player, key, message);
   }

   public enum DirectoryEntryType {
      SHOP,
      SPECIAL,
      DUMMY;
   }

   public enum ShopAction {
      BUY,
      SELL,
      SELL_ALL;
   }

   private static String normalizeOpenCommand(String command) {
      return command == null ? "" : command.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   private static String normalizeOpenCommand(String label, String[] args) {
      List<String> parts = new ArrayList<>();
      if (label != null && !label.trim().isEmpty()) {
         parts.add(label.trim().toLowerCase(Locale.ROOT));
      }

      if (args != null) {
         for(String arg : args) {
            if (arg != null && !arg.trim().isEmpty()) {
               parts.add(arg.trim().toLowerCase(Locale.ROOT));
            }
         }
      }

      return String.join(" ", parts);
   }
}
