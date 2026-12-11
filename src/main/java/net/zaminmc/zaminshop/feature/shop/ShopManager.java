package net.zaminmc.zaminshop.feature.shop;

import java.util.ArrayList;
import java.util.Arrays;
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
import java.util.stream.Collectors;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadResult;
import net.zaminmc.zaminshop.bootstrap.lifecycle.ReloadScope;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import net.zaminmc.zaminshop.model.enchantment.EnchantmentNames;
import net.zaminmc.zaminshop.event.ShopPostTransactionEvent;
import net.zaminmc.zaminshop.event.ShopPreTransactionEvent;
import net.zaminmc.zaminshop.event.ShopsPostLoadEvent;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.exception.shop.ShopsNotLoadedException;
import net.zaminmc.zaminshop.gui.click.GuiClickActions;
import net.zaminmc.zaminshop.gui.element.button.GuiButton;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement;
import net.zaminmc.zaminshop.gui.element.special.GuiSpecialElementType;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.ConfiguredListMenu;
import net.zaminmc.zaminshop.gui.menu.ConfiguredShopMenuRenderer;
import net.zaminmc.zaminshop.gui.menu.ConfiguredStaticMenu;
import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import net.zaminmc.zaminshop.gui.menu.FavoritesSession;
import net.zaminmc.zaminshop.gui.menu.PagedMenuSession;
import net.zaminmc.zaminshop.gui.menu.RecentTransactionsSession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import net.zaminmc.zaminshop.gui.menu.SearchResultsSession;
import net.zaminmc.zaminshop.gui.menu.ShopDirectorySession;
import net.zaminmc.zaminshop.gui.menu.ZMenuLoader;
import net.zaminmc.zaminshop.inventory.FavoritesInventoryHolder;
import net.zaminmc.zaminshop.inventory.RecentTransactionsInventoryHolder;
import net.zaminmc.zaminshop.inventory.SearchResultsInventoryHolder;
import net.zaminmc.zaminshop.inventory.ShopMenuSessionInventoryHolder;
import net.zaminmc.zaminshop.config.menu.MenuSettings;
import net.zaminmc.zaminshop.config.menu.MenuWithItemSettings;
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

public class ShopManager {
   public Set<Shop> shops;
   private ZaminShopPlugin main;
   private PlatformScheduler scheduler;
   private ShopNavigationService navigationService;
   private ShopPermissionService permissionService;
   private ShopPriceService priceService;
   private ShopOpenService openService;
   private ShopSearchService searchService;
   private FavoriteShopService favoriteShopService;
   private RecentPurchaseService recentPurchaseService;
   private ShopItemLookupService itemLookupService;
   private ShopCloseService closeService;
   private ShopMenuOpenActionService menuOpenActionService;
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
      this.navigationService = new ShopNavigationService(new ShopDirectoryMenu());
      this.permissionService = new ShopPermissionService();
      this.priceService = new ShopPriceService(plugin);
      this.openService = new ShopOpenService(plugin, this, this.permissionService);
      this.searchService = new ShopSearchService(plugin, this.permissionService);
      this.favoriteShopService = new FavoriteShopService(plugin, this);
      this.recentPurchaseService = new RecentPurchaseService(plugin, this);
      this.itemLookupService = new ShopItemLookupService();
      this.closeService = new ShopCloseService(plugin);
      this.menuOpenActionService = new ShopMenuOpenActionService(plugin, this.scheduler);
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

   public ShopLoadReport reloadShopPack(String packId) {
      ReloadResult result = this.main.getLifecycle().reloadScoped(ReloadScope.shopPack(packId));
      return result == null ? new ShopLoadReport() : result.getShopLoadReport();
   }

   public ShopLoadReport reloadCategory(String packId, String categoryId) {
      ReloadResult result = this.main.getLifecycle().reloadScoped(ReloadScope.category(packId, categoryId));
      return result == null ? new ShopLoadReport() : result.getShopLoadReport();
   }

   void updateLastLoadReport(ShopLoadReport report) {
      if (report != null) {
         this.runtime.setLastLoadReport(report);
      }
   }

   public void setShopPacks(List<ShopPackDefinition> shopPacks) {
      this.runtime.replaceShopPacks(shopPacks);
      this.refreshShopPackCommands();
   }

   void applyPreparedRuntime(List<ShopPackDefinition> shopPacks, Set<Shop> shops, ShopLoadReport report) {
      this.runtime.replaceAll(shopPacks, shops, report);
      this.setShopPacks(shopPacks);
      this.searchService.rebuildIndex(this.shops);
   }

   private void refreshShopPackCommands() {
      this.registry.refreshCommandMappings(this.runtime);
   }

   public Map<String, ShopPackDefinition> getShopPacksById() {
      return Collections.unmodifiableMap(this.runtime.getShopPacksById());
   }

   void replaceShopPack(ShopPackDefinition shopPack) {
      if (shopPack == null || shopPack.getId() == null) {
         return;
      }

      this.runtime.getShopPacksById().put(shopPack.getId().toLowerCase(Locale.ROOT), shopPack);
   }

   public Map<String, String> getShopCommands() {
      return Collections.unmodifiableMap(this.runtime.getShopByCommand());
   }

   void refreshCommandMappings() {
      this.refreshShopPackCommands();
   }

   public boolean isShopPackCommand(String label) {
      return this.resolveShopPackIdByCommand(label) != null;
   }

   public String resolveShopPackIdByCommand(String label) {
      if (label == null || label.trim().isEmpty()) {
         return null;
      }

      return this.runtime.getShopPackByCommand().get(label.trim().toLowerCase(Locale.ROOT));
   }

   public Shop resolveShopByCommand(String label, String[] args) {
      String normalizedCommand = normalizeOpenCommand(label, args);
      if (normalizedCommand.isEmpty()) {
         return null;
      }

      String shopId = this.runtime.getShopByCommand().get(normalizedCommand);
      return shopId == null ? null : this.resolveShop(shopId, null);
   }

   public String getDefaultShopPackId() {
      String direct = this.runtime.getShopPackByCommand().get("shop");
      if (direct != null && !direct.isEmpty()) {
         return direct;
      }

      return this.runtime.getShopPacksById().isEmpty() ? null : this.runtime.getShopPacksById().values().iterator().next().getId();
   }

   public ShopPackDefinition getShopPack(String packId) {
      if (packId == null) {
         return null;
      }

      return this.runtime.getShopPacksById().get(packId.toLowerCase(Locale.ROOT));
   }

   public String getShopPackMenuId(String packId) {
      ShopPackDefinition shopPack = this.getShopPack(packId);
      return shopPack == null ? null : shopPack.getMenuId();
   }

   public void loadShopDirectory() {
      this.navigationService.loadDirectory();
   }

   public ShopDirectoryEntry getDirectoryEntryBySlot(int slot) {
      return this.navigationService.getDirectoryEntryBySlot(slot);
   }

   public String getShopIdBySlot(int slot) {
      return this.navigationService.getShopIdBySlot(slot);
   }

   public Inventory getShopDirectoryInventory(Player player) {
      return this.navigationService.getDirectoryInventory(player);
   }

   public void refreshConfiguredMenu(Player player, MenuSession session) {
      if (!this.runtime.isShopsLoaded() || player == null || session == null || session.getOpenInventory() == null) {
         return;
      }

      Inventory rendered = null;
      if (session instanceof ShopMenuSession) {
         rendered = this.renderShopInventory(player, (ShopMenuSession)session);
      } else if (session instanceof ShopDirectorySession) {
         this.navigationService.applyDirectorySession((ShopDirectorySession)session);
         rendered = this.getShopDirectoryInventory(player);
      } else if (session instanceof CustomMenuSession) {
         rendered = this.renderCustomMenu(player, (CustomMenuSession)session);
      } else if (session instanceof RecentTransactionsSession) {
         rendered = this.renderRecentTransactionsInventory(player, (RecentTransactionsSession)session);
      } else if (session instanceof SearchResultsSession) {
         SearchResultsSession searchSession = (SearchResultsSession)session;
         rendered = this.renderSearchResultsInventory(player, searchSession, this.searchShopItems(player, searchSession.getQuery(), session.getShopPackId(), searchSession.getScopeShopId()).getResults());
      } else if (session instanceof FavoritesSession) {
         rendered = this.renderFavoritesInventory(player, (FavoritesSession)session);
      }

      if (rendered == null || rendered.getSize() != session.getOpenInventory().getSize()) {
         return;
      }

      session.getOpenInventory().setContents(rendered.getContents());
      if (this.main.getGuiOwnedItemService() != null) {
         this.main.getGuiOwnedItemService().markInventory(session.getOpenInventory());
      }
      player.updateInventory();
   }

   public void openConfiguredMenu(final Player player, final String menuId, final String previousMenuId) {
      this.openConfiguredMenu(player, menuId, previousMenuId, null);
   }

   public boolean openPurchaseConfirmation(final Player player, final PlayerData playerData, final ShopItem shopItem, final int amount, final ShopManager.ShopAction action, final MenuSession sourceSession) {
      String menuId = this.resolveSharedMenuId(shopItem == null ? null : shopItem.getShop(), ShopPackDefinition.PURCHASE_CONFIRMATION, "confirm-purchase");
      if (player == null || playerData == null || shopItem == null || this.main.getMenuRegistry() == null || this.main.getMenuRegistry().get(menuId) == null) {
         return false;
      }

      if (this.main.getPlaceholderContextService() != null) {
         Shop shop = shopItem.getShop();
         double price = action == ShopManager.ShopAction.SELL ? shopItem.getSellPriceForAmount(player, amount) : shopItem.getBuyPriceForAmount(player, amount);
         this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.CUSTOM.name(), shop, shopItem.getPage(), null, shop == null ? null : shop.getPackId());
         this.main.getPlaceholderContextService().updateItemContext(player, shopItem, amount, price, null, null);
      }

      CustomMenuSession seedSession = new CustomMenuSession(player, playerData, menuId, sourceSession == null ? null : sourceSession.getMenuId());
      seedSession.setShop(shopItem.getShop());
      seedSession.setShopPackId(shopItem.getShop() == null ? null : shopItem.getShop().getPackId());
      seedSession.setPrimaryContextShopItem(shopItem);
      seedSession.setPrimaryContextAmount(amount);
      seedSession.setPrimaryContextAction(action);
      seedSession.setPreviousRuntimeSession(sourceSession);
      this.openConfiguredMenu(player, menuId, sourceSession == null ? null : sourceSession.getMenuId(), seedSession);
      return true;
   }

   public void openConfiguredMenu(final Player player, final String menuId, final String previousMenuId, final MenuSession sourceSession) {
      if (player == null || this.main.getMenuRegistry() == null) {
         return;
      }

      final net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition definition = this.main.getMenuRegistry().get(menuId);
      if (definition == null) {
         return;
      }

      ConfiguredStaticMenu renderer = new ConfiguredStaticMenu(this.main, definition);
      if (!renderer.canOpen(player)) {
         return;
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            CustomMenuSession session = new CustomMenuSession(player, playerData, menuId, previousMenuId);
            ShopManager.this.copyCustomMenuState(session, sourceSession);
            String shopPackId = ShopManager.this.resolveShopPackIdForMenu(menuId, sourceSession);
            if (shopPackId != null && !shopPackId.trim().isEmpty()) {
               session.setShopPackId(shopPackId);
            }
            Inventory rendered = ShopManager.this.renderCustomMenu(player, session);
            ShopManager.this.menuOpenActionService.execute(player, menuId);
            InventoryUtils.openInventory(player, playerData, rendered, session);
         }

         public void onFailure(PlayerData playerData) {
            player.sendMessage(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   public void load() {
      this.runtime.setLastLoadReport(this.reloadService.loadInto(this.shops));
      this.refreshShopPackCommands();
      this.searchService.rebuildIndex(this.shops);
      this.runtime.setShopsLoaded(true);
   }

   public MenuWithItemSettings getAmountSelectorSettings(Shop shop) {
      return new MenuWithItemSettings(this.resolveSharedMenuId(shop, ShopPackDefinition.AMOUNT_SELECTOR, "amount-selector"));
   }

   public MenuSettings getBulkBuySettings(Shop shop) {
      return new MenuSettings(this.resolveSharedMenuId(shop, ShopPackDefinition.BULK_BUY, "bulk-buy"));
   }

   public MenuSettings getBulkSellSettings(Shop shop) {
      return new MenuSettings(this.resolveSharedMenuId(shop, ShopPackDefinition.BULK_SELL, "bulk-sell"));
   }

   public String getConfirmPurchaseMenuId(Shop shop) {
      return this.resolveSharedMenuId(shop, ShopPackDefinition.PURCHASE_CONFIRMATION, "confirm-purchase");
   }

   public String getAmountSelectorMenuId(Shop shop) {
      return this.resolveSharedMenuId(shop, ShopPackDefinition.AMOUNT_SELECTOR, "amount-selector");
   }

   public String getBulkBuyMenuId(Shop shop) {
      return this.resolveSharedMenuId(shop, ShopPackDefinition.BULK_BUY, "bulk-buy");
   }

   public String getBulkSellMenuId(Shop shop) {
      return this.resolveSharedMenuId(shop, ShopPackDefinition.BULK_SELL, "bulk-sell");
   }

   private String resolveSharedMenuId(Shop shop, String family, String fallbackMenuId) {
      if (shop == null || shop.getPackId() == null || this.main.getMenuRegistry() == null) {
         return fallbackMenuId;
      }

      ShopPackDefinition pack = this.getShopPack(shop.getPackId());
      if (pack == null) {
         return fallbackMenuId;
      }

      String scopedMenuId = pack.getScopedMenuId(family);
      return this.main.getMenuRegistry().get(scopedMenuId) == null ? fallbackMenuId : scopedMenuId;
   }

   private String formatWarning(Lang template, String command, String existing, String target) {
      return template.toString().replace("%command%", command).replace("%existing%", existing).replace("%target%", target);
   }

   public void openShopDirectory(Player player) {
      this.openShopDirectory(player, false);
   }

   public void openShopDirectory(final Player player, final boolean bypassShopAccess) {
      String defaultShopPackId = this.getDefaultShopPackId();
      if (defaultShopPackId != null) {
         this.openShopPackMain(player, defaultShopPackId, bypassShopAccess, null);
         return;
      }

      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      } else {
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.MAIN.name(), (Shop)null, 0, (String)null, (String)null);
         }

         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
              public void onSuccess(PlayerData playerData) {
                ShopManager.this.main.getSoundManager().playSound(player, SoundAction.MAIN_MENU_OPEN);
                 playerData.setBypassShopAccessForCurrentMenu(bypassShopAccess);
                 ShopDirectorySession session = new ShopDirectorySession(player, playerData, MenuSession.MenuType.MAIN, (Shop)null);
                 ShopManager.this.navigationService.applyDirectorySession(session);
                 ShopManager.this.menuOpenActionService.execute(player, "shop-directory");
                 InventoryUtils.openInventory(player, playerData, ShopManager.this.getShopDirectoryInventory(player), session);
              }

            public void onFailure(PlayerData playerData) {
               player.sendMessage(Lang.MSG_ERROR.toMsg());
            }
         });
      }
   }

   public void openShopPackMain(final Player player, final String shopPackId, final boolean bypassShopAccess, final String previousMenuId) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }

      final ShopPackDefinition shopPack = this.getShopPack(shopPackId);
      final String menuId = shopPack == null ? null : shopPack.getMenuId();
      if (shopPack == null || menuId == null || this.main.getMenuRegistry() == null || this.main.getMenuRegistry().get(menuId) == null) {
         this.notice(player, NotificationKey.INVALID_SHOP, Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", shopPackId));
         return;
      }

      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.MAIN.name(), (Shop)null, 0, (String)null, shopPack.getId());
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            playerData.setBypassShopAccessForCurrentMenu(bypassShopAccess);
            CustomMenuSession seedSession = new CustomMenuSession(player, playerData, menuId, previousMenuId);
            seedSession.setShopPackId(shopPack.getId());
            ShopManager.this.openConfiguredMenu(player, menuId, previousMenuId, seedSession);
         }

         public void onFailure(PlayerData playerData) {
            player.sendMessage(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   public void openSearchResults(final Player player, final String query) {
      this.openSearchResults(player, query, null, 0, false, null, null);
   }

   public void requestSearchInput(final Player player, final String shopPackId, final String previousMenuId, final String forcedMode) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }
      if (!Settings.searchEnabled) {
         this.notice(player, NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
         return;
      }
      if (this.main.getMenuRegistry() == null || this.main.getMenuRegistry().get("search") == null) {
         this.notice(player, NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
         return;
      }

      this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
         @Override
         public void onSuccess(PlayerData playerData) {
            CustomMenuSession session = new CustomMenuSession(player, playerData, "search", previousMenuId);
            session.setShopPackId(shopPackId);
            session.setCloseActions(ShopManager.this.main.getMenuRegistry().get("search").getCloseActions());
            if (ShopManager.this.main.getMenuInputService() != null) {
               ShopManager.this.main.getMenuInputService().requestSearch(player, playerData, session, forcedMode);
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

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final String shopPackId, final String previousMenuId) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, false, shopPackId, previousMenuId, null);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final boolean compactMode, final String shopPackId, final String previousMenuId) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, compactMode, shopPackId, previousMenuId, null);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final boolean compactMode, final String shopPackId, final String previousMenuId, final String scopeShopId) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      } else if (!Settings.searchEnabled) {
         this.notice(player, NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
      } else {
         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            public void onSuccess(PlayerData playerData) {
               ShopSearchService.SearchResponse response = ShopManager.this.searchShopItems(player, query, shopPackId, scopeShopId);
               List<ShopItem> results = response.getResults();
               if (ShopManager.this.main.getPlaceholderContextService() != null) {
                  ShopManager.this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.SEARCH_RESULTS.name(), (Shop)null, 0, response.getQuery(), shopPackId);
                  ShopManager.this.main.getPlaceholderContextService().setPlayerValue(player, "search-input", response.getQuery());
                  ShopManager.this.main.getPlaceholderContextService().setPlayerValue(player, "search-count", String.valueOf(results.size()));
               }
               if (results.isEmpty()) {
                  ShopManager.this.notice(player, NotificationKey.SEARCH_NO_RESULTS, response.getMessage(ShopManager.this.main));
               } else {
                  SearchResultsSession session = new SearchResultsSession(player, playerData, response.getQuery());
                  ShopManager.this.applyPagedMenuState(session, requestedSortMode, requestedPage, compactMode, response.getQuery());
                  session.setMenuId("search");
                  session.setShopPackId(shopPackId);
                  session.setScopeShopId(scopeShopId);
                  session.setPreviousMenuId(previousMenuId);
                  if (ShopManager.this.main.getMenuRegistry() != null && ShopManager.this.main.getMenuRegistry().get("search") != null) {
                     session.setCloseActions(ShopManager.this.main.getMenuRegistry().get("search").getCloseActions());
                  }
                  ShopManager.this.menuOpenActionService.execute(player, "search");
                  InventoryUtils.openInventory(player, playerData, ShopManager.this.renderSearchResultsInventory(player, session, results), session);
               }
            }

            public void onFailure(PlayerData playerData) {
               player.sendMessage(Lang.MSG_ERROR.toMsg());
            }
         });
      }
   }

   private Inventory renderSearchResultsInventory(Player player, SearchResultsSession session, List<ShopItem> results) {
      List<ConfiguredListMenu.Entry> entries = new ArrayList<>();
      for(ShopItem result : results) {
         entries.add(new ConfiguredListMenu.Entry(result, null));
      }

      return (new ConfiguredListMenu(this.main, ConfiguredListMenu.Kind.SEARCH, this.resolveListMenuDefinition("search"))).render(player, session, entries);
   }

   private Inventory renderCustomMenu(Player player, CustomMenuSession session) {
      if (this.main.getMenuRegistry() == null) {
         return null;
      }

      net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition definition = this.main.getMenuRegistry().get(session.getMenuId());
      if (definition == null) {
         return null;
      }

      ConfiguredListMenu.Kind dynamicKind = ConfiguredListMenu.detectKind(definition);
      if (dynamicKind != null) {
         return (new ConfiguredListMenu(this.main, dynamicKind, definition)).render(player, session, ConfiguredListMenu.resolveEntries(this.main, dynamicKind, player, session.getQuery()));
      }

      return (new ConfiguredStaticMenu(this.main, definition)).render(player, session);
   }

   public void openRecentTransactions(final Player player) {
      this.openRecentTransactions(player, null, 0, false);
   }

   public void openRecentTransactions(final Player player, final String requestedSortMode, final int requestedPage) {
      this.openRecentTransactions(player, requestedSortMode, requestedPage, false);
   }

   public void openRecentTransactions(final Player player, final String requestedSortMode, final int requestedPage, final boolean compactMode) {
      if (!this.runtime.isShopsLoaded()) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      } else if (!Settings.recentMenuEnabled) {
         this.notice(player, NotificationKey.RECENT_DISABLED, Lang.MSG_RECENT_DISABLED.toMsg());
      } else {
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.RECENT_TRANSACTIONS.name(), (Shop)null, 0, (String)null);
         }

         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            public void onSuccess(PlayerData playerData) {
               ShopManager.this.main.getRecentTransactionService().ensureLoaded(player, () -> {
                  if (!player.isOnline() || !ShopManager.this.main.getPlayerManager().isPlayerLoaded(player)) {
                     return;
                  }

                  RecentTransactionsSession session = new RecentTransactionsSession(player, playerData);
                  ShopManager.this.applyPagedMenuState(session, requestedSortMode, requestedPage, compactMode, null);
                  session.setMenuId("recent");
                  if (ShopManager.this.main.getMenuRegistry() != null && ShopManager.this.main.getMenuRegistry().get("recent") != null) {
                     session.setCloseActions(ShopManager.this.main.getMenuRegistry().get("recent").getCloseActions());
                  }
                  ShopManager.this.menuOpenActionService.execute(player, "recent");
                  InventoryUtils.openInventory(player, playerData, ShopManager.this.renderRecentTransactionsInventory(player, session), session);
               });
            }

            public void onFailure(PlayerData playerData) {
               player.sendMessage(Lang.MSG_ERROR.toMsg());
            }
         });
      }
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
      } else {
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.FAVORITES.name(), (Shop)null, 0, (String)null);
         }

         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            public void onSuccess(PlayerData playerData) {
               ShopManager.this.main.getFavoriteService().ensureLoaded(player, () -> {
                  if (!player.isOnline() || !ShopManager.this.main.getPlayerManager().isPlayerLoaded(player)) {
                     return;
                  }

                  FavoritesSession session = new FavoritesSession(player, playerData);
                  ShopManager.this.applyPagedMenuState(session, requestedSortMode, requestedPage, compactMode, null);
                  session.setMenuId("favorites");
                  if (ShopManager.this.main.getMenuRegistry() != null && ShopManager.this.main.getMenuRegistry().get("favorites") != null) {
                     session.setCloseActions(ShopManager.this.main.getMenuRegistry().get("favorites").getCloseActions());
                  }
                  ShopManager.this.menuOpenActionService.execute(player, "favorites");
                  InventoryUtils.openInventory(player, playerData, ShopManager.this.renderFavoritesInventory(player, session), session);
               });
            }

            public void onFailure(PlayerData playerData) {
               player.sendMessage(Lang.MSG_ERROR.toMsg());
            }
         });
      }
   }

   private Inventory renderRecentTransactionsInventory(Player player, RecentTransactionsSession session) {
      return this.recentPurchaseService.renderRecentTransactions(player, session);
   }

   private Inventory renderFavoritesInventory(Player player, FavoritesSession session) {
      return this.favoriteShopService.renderFavorites(player, session);
   }

   net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition resolveListMenuDefinition(String id) {
      if (this.main.getMenuRegistry() != null) {
         net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition definition = this.main.getMenuRegistry().get(id);
         if (definition != null) {
            return definition;
         }
      }

      this.main.warning("Warning: configured menu '" + id + "' is missing from the active menu registry.");
      return null;
   }

   private void copyCustomMenuState(CustomMenuSession target, MenuSession source) {
      if (target == null || !(source instanceof PagedMenuSession)) {
         if (target != null && source != null) {
            target.setShopPackId(source.getShopPackId());
            target.setPrimaryContextShopItem(source.getPrimaryContextShopItem());
            target.setPrimaryContextAmount(source.getPrimaryContextAmount());
            target.setPrimaryContextAction(source.getPrimaryContextAction());
            target.setPreviousRuntimeSession(source.getPreviousRuntimeSession());
         }
         return;
      }

      PagedMenuSession pagedSource = (PagedMenuSession)source;
      this.applyPagedMenuState(target, pagedSource.getSortMode(), pagedSource.getPage(), pagedSource.isCompactMode(), pagedSource.getQuery());
      target.setShopPackId(source.getShopPackId());
      target.setPrimaryContextShopItem(source.getPrimaryContextShopItem());
      target.setPrimaryContextAmount(source.getPrimaryContextAmount());
      target.setPrimaryContextAction(source.getPrimaryContextAction());
      target.setPreviousRuntimeSession(source.getPreviousRuntimeSession());
   }

   private void applyPagedMenuState(PagedMenuSession session, String sortMode, int page, boolean compactMode, String query) {
      if (session == null) {
         return;
      }

      session.setSortMode(sortMode);
      session.setPage(page);
      session.setQuery(query);
      if (session.isCompactMode() != compactMode) {
         session.toggleCompactMode();
      }
   }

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
      return this.searchShopItems(player, query, null, null).getResults();
   }

   public List<ShopItem> searchShopItems(Player player, String query, String shopPackId) {
      return this.searchShopItems(player, query, shopPackId, null).getResults();
   }

   public ShopSearchService.SearchResponse searchShopItems(Player player, String query, String shopPackId, String scopeShopId) {
      return this.searchService.search(player, this.filterShopsByPack(shopPackId), query, scopeShopId);
   }

   private Set<Shop> filterShopsByPack(String shopPackId) {
      if (shopPackId == null || shopPackId.trim().isEmpty()) {
         return this.shops;
      }

      Set<Shop> filtered = new HashSet<>();
      for(Shop shop : this.shops) {
         if (shopPackId.equalsIgnoreCase(shop.getPackId())) {
            filtered.add(shop);
         }
      }

      return filtered;
   }

   public Shop getShopById(String shopId) {
      return this.resolveShop(shopId, null);
   }

   private Shop getShopById(Set<Shop> shops, String shopId) {
      for(Shop shop : shops) {
         if (shop.getId().equalsIgnoreCase(shopId)) {
            return shop;
         }
      }

      return null;
   }

   public Shop resolveShop(String shopId, String shopPackId) {
      if (shopId == null || shopId.trim().isEmpty()) {
         return null;
      }

      String normalized = shopId.trim();
      Shop direct = this.getShopById(this.shops, normalized);
      if (direct != null) {
         return direct;
      }

      if (shopPackId != null && !shopPackId.trim().isEmpty()) {
         direct = this.getShopById(this.shops, shopPackId + ":" + normalized);
         if (direct != null) {
            return direct;
         }
      }

      Shop unique = null;
      for(Shop shop : this.shops) {
         if (!normalized.equalsIgnoreCase(shop.getLocalId())) {
            continue;
         }

         if (shopPackId != null && !shopPackId.trim().isEmpty()) {
            if (shopPackId.equalsIgnoreCase(shop.getPackId())) {
               return shop;
            }
            continue;
         }

         if (unique != null) {
            return null;
         }
         unique = shop;
      }

      return unique;
   }

   private String resolveShopPackIdForMenu(String menuId, MenuSession sourceSession) {
      if (menuId != null && menuId.startsWith("shop-pack:")) {
         return menuId.substring("shop-pack:".length());
      }

      if (sourceSession == null) {
         return null;
      }

      String inheritedPackId = sourceSession.getShopPackId();
      return inheritedPackId == null || inheritedPackId.trim().isEmpty() ? null : inheritedPackId;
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

   public void openShopMenu(Player player, String shopId, boolean directAccess) {
      this.openService.openShopMenu(player, shopId, directAccess);
   }

   public void openShopMenu(Player player, String shopId, int page, boolean directAccess) {
      this.openService.openShopMenu(player, shopId, page, directAccess);
   }

   public void openShopMenu(Player player, String shopId, String shopPackId, boolean directAccess) {
      this.openService.openShopMenu(player, shopId, shopPackId, directAccess);
   }

   public void openShopMenu(Player player, String shopId, String shopPackId, int page, boolean directAccess) {
      this.openService.openShopMenu(player, shopId, shopPackId, page, directAccess);
   }

   public void openShopMenu(Player player, String shopId, String shopPackId, int page, boolean directAccess, MenuSession sourceSession) {
      this.openService.openShopMenu(player, shopId, shopPackId, page, directAccess, sourceSession);
   }

   public void openShopMenu(Player player, Shop shop, boolean directAccess) {
      this.openService.openShopMenu(player, shop, directAccess);
   }

   public void openShopMenu(Player player, Shop shop, int page, boolean directAccess) {
      this.openService.openShopMenu(player, shop, page, directAccess);
   }

   public void openShopMenu(Player player, Shop shop, int page, boolean directAccess, MenuSession sourceSession) {
      this.openService.openShopMenu(player, shop, page, directAccess, sourceSession);
   }

   public Inventory renderShopInventory(Player player, ShopMenuSession session) {
      return (new ConfiguredShopMenuRenderer(this.main, session.getShop())).render(player, session);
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

   public ShopTransactionResult handlePermissionBuy(Player player, ShopMenuSession session, ShopItem shopItem) {
      return this.transactionActionService.buyPermission(player, session, shopItem);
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
