package com.zamin.zaminshop.feature.shop;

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
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.data.Callback;
import com.zamin.zaminshop.service.economy.EconomyType;
import com.zamin.zaminshop.model.enchantment.EnchantmentNames;
import com.zamin.zaminshop.event.ShopPostTransactionEvent;
import com.zamin.zaminshop.event.ShopPreTransactionEvent;
import com.zamin.zaminshop.event.ShopsPostLoadEvent;
import com.zamin.zaminshop.exception.item.ItemLoadException;
import com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.zamin.zaminshop.exception.shop.ShopsNotLoadedException;
import com.zamin.zaminshop.gui.click.GuiClickActions;
import com.zamin.zaminshop.gui.element.button.GuiButton;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElement;
import com.zamin.zaminshop.gui.element.special.GuiSpecialElementType;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.ConfiguredListMenu;
import com.zamin.zaminshop.gui.menu.ConfiguredShopMenuRenderer;
import com.zamin.zaminshop.gui.menu.ConfiguredStaticMenu;
import com.zamin.zaminshop.gui.menu.CustomMenuSession;
import com.zamin.zaminshop.gui.menu.FavoritesSession;
import com.zamin.zaminshop.gui.menu.PagedMenuSession;
import com.zamin.zaminshop.gui.menu.RecentTransactionsSession;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.gui.menu.SearchResultsSession;
import com.zamin.zaminshop.gui.menu.ShopDirectorySession;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.inventory.FavoritesInventoryHolder;
import com.zamin.zaminshop.inventory.RecentTransactionsInventoryHolder;
import com.zamin.zaminshop.inventory.SearchResultsInventoryHolder;
import com.zamin.zaminshop.inventory.ShopMenuSessionInventoryHolder;
import com.zamin.zaminshop.service.favorite.FavoriteEntry;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.recent.RecentTransactionEntry;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemPermission;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.feature.shop.item.ShopLink;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.ListUtils;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import com.zamin.zaminshop.util.PlaceholderUtils;
import com.zamin.zaminshop.util.collection.ValidatedListsPair;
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
   public Set<Shop> shops = new HashSet<>();
   private boolean shopsLoaded = false;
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
   private ShopLoadReport lastLoadReport = new ShopLoadReport();
   private final Map<String, ShopPackDefinition> shopPacksById = new LinkedHashMap<>();
   private final Map<String, String> shopPackByCommand = new LinkedHashMap<>();
   private final Map<String, String> shopByCommand = new LinkedHashMap<>();

   public ShopManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
      this.navigationService = new ShopNavigationService(new ShopDirectoryMenu());
      this.permissionService = new ShopPermissionService();
      this.priceService = new ShopPriceService(plugin);
      this.openService = new ShopOpenService(plugin, this, this.permissionService);
      this.searchService = new ShopSearchService(this.permissionService);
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
      return this.shopsLoaded;
   }

   public ShopLoadReport getLastLoadReport() {
      return this.lastLoadReport;
   }

   public void setShopPacks(List<ShopPackDefinition> shopPacks) {
      this.shopPacksById.clear();
      if (shopPacks != null) {
         for(ShopPackDefinition shopPack : shopPacks) {
            this.shopPacksById.put(shopPack.getId().toLowerCase(Locale.ROOT), shopPack);
         }
      }
      this.refreshShopPackCommands();
   }

   private void refreshShopPackCommands() {
      this.shopPackByCommand.clear();
      this.shopByCommand.clear();
      for(ShopPackDefinition shopPack : this.shopPacksById.values()) {
         if (this.main.getMenuRegistry() != null && this.main.getMenuRegistry().get(shopPack.getMenuId()) != null) {
            shopPack.replaceCommandLabels(new java.util.LinkedHashSet<>(this.main.getMenuRegistry().get(shopPack.getMenuId()).getOpenCommands()));
         }

         if (shopPack.getCommandLabels() == null) {
            continue;
         }

         for(String commandLabel : shopPack.getCommandLabels()) {
            if (commandLabel == null || commandLabel.trim().isEmpty()) {
               continue;
            }

              String normalizedLabel = commandLabel.trim().toLowerCase(Locale.ROOT);
              String existingPackId = this.shopPackByCommand.putIfAbsent(normalizedLabel, shopPack.getId());
              if (existingPackId != null && !existingPackId.equalsIgnoreCase(shopPack.getId())) {
                this.main.warning(this.formatWarning(Lang.WARN_COMMAND_PACK_DUPLICATE, normalizedLabel, existingPackId, shopPack.getId()));
              }
         }
      }

      for(Shop shop : this.shops) {
         if (shop == null || shop.getMenuDefinition() == null) {
            continue;
         }

         for(String openCommand : shop.getMenuDefinition().getOpenCommands()) {
            String normalizedCommand = normalizeOpenCommand(openCommand);
            if (normalizedCommand.isEmpty()) {
               continue;
            }

             String existingShopId = this.shopByCommand.putIfAbsent(normalizedCommand, shop.getId());
             if (existingShopId != null && !existingShopId.equalsIgnoreCase(shop.getId())) {
                this.main.warning(this.formatWarning(Lang.WARN_COMMAND_SHOP_DUPLICATE, normalizedCommand, existingShopId, shop.getId()));
              }
         }

         ShopPackDefinition shopPack = shop.getPackId() == null ? null : this.getShopPack(shop.getPackId());
         if (shopPack == null || shopPack.getCommandLabels().isEmpty() || shop.getOpenSubCommands().isEmpty()) {
            continue;
         }

         for(String packCommand : shopPack.getCommandLabels()) {
            String normalizedPackCommand = normalizeOpenCommand(packCommand);
            if (normalizedPackCommand.isEmpty()) {
               continue;
            }

            for(String openSubCommand : shop.getOpenSubCommands()) {
               String normalizedSubCommand = normalizeOpenCommand(openSubCommand);
               if (normalizedSubCommand.isEmpty()) {
                  continue;
               }

                String fullCommand = normalizedPackCommand + " " + normalizedSubCommand;
                String existingShopId = this.shopByCommand.putIfAbsent(fullCommand, shop.getId());
                if (existingShopId != null && !existingShopId.equalsIgnoreCase(shop.getId())) {
                  this.main.warning(this.formatWarning(Lang.WARN_COMMAND_SHOP_SUB_DUPLICATE, fullCommand, existingShopId, shop.getId()));
                }
            }
         }
      }
   }

   public Map<String, ShopPackDefinition> getShopPacksById() {
      return Collections.unmodifiableMap(this.shopPacksById);
   }

   public Map<String, String> getShopCommands() {
      return Collections.unmodifiableMap(this.shopByCommand);
   }

   public boolean isShopPackCommand(String label) {
      return this.resolveShopPackIdByCommand(label) != null;
   }

   public String resolveShopPackIdByCommand(String label) {
      if (label == null || label.trim().isEmpty()) {
         return null;
      }

      return this.shopPackByCommand.get(label.trim().toLowerCase(Locale.ROOT));
   }

   public Shop resolveShopByCommand(String label, String[] args) {
      String normalizedCommand = normalizeOpenCommand(label, args);
      if (normalizedCommand.isEmpty()) {
         return null;
      }

      String shopId = this.shopByCommand.get(normalizedCommand);
      return shopId == null ? null : this.resolveShop(shopId, null);
   }

   public String getDefaultShopPackId() {
      String direct = this.shopPackByCommand.get("shop");
      if (direct != null && !direct.isEmpty()) {
         return direct;
      }

      return this.shopPacksById.isEmpty() ? null : this.shopPacksById.values().iterator().next().getId();
   }

   public ShopPackDefinition getShopPack(String packId) {
      if (packId == null) {
         return null;
      }

      return this.shopPacksById.get(packId.toLowerCase(Locale.ROOT));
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
      if (!this.shopsLoaded || player == null || session == null || session.getOpenInventory() == null) {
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
         rendered = this.renderSearchResultsInventory(player, (SearchResultsSession)session, this.searchShopItems(player, ((SearchResultsSession)session).getQuery(), session.getShopPackId()));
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
      if (player == null || playerData == null || shopItem == null || this.main.getMenuRegistry() == null || this.main.getMenuRegistry().get("confirm-purchase") == null) {
         return false;
      }

      if (this.main.getPlaceholderContextService() != null) {
         Shop shop = shopItem.getShop();
         double price = action == ShopManager.ShopAction.SELL ? shopItem.getSellPriceForAmount(player, amount) : shopItem.getBuyPriceForAmount(player, amount);
         this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.CUSTOM.name(), shop, shopItem.getPage(), null, shop == null ? null : shop.getPackId());
         this.main.getPlaceholderContextService().updateItemContext(player, shopItem, amount, price, null, null);
      }

      CustomMenuSession seedSession = new CustomMenuSession(player, playerData, "confirm-purchase", sourceSession == null ? null : sourceSession.getMenuId());
      seedSession.setShop(shopItem.getShop());
      seedSession.setShopPackId(shopItem.getShop() == null ? null : shopItem.getShop().getPackId());
      seedSession.setPrimaryContextShopItem(shopItem);
      seedSession.setPrimaryContextAmount(amount);
      seedSession.setPrimaryContextAction(action);
      seedSession.setPreviousRuntimeSession(sourceSession);
      this.openConfiguredMenu(player, "confirm-purchase", sourceSession == null ? null : sourceSession.getMenuId(), seedSession);
      return true;
   }

   public void openConfiguredMenu(final Player player, final String menuId, final String previousMenuId, final MenuSession sourceSession) {
      if (player == null || this.main.getMenuRegistry() == null) {
         return;
      }

      final com.zamin.zaminshop.gui.menu.model.ZMenuDefinition definition = this.main.getMenuRegistry().get(menuId);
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
      this.lastLoadReport = this.reloadService.loadInto(this.shops);
      this.refreshShopPackCommands();
      this.shopsLoaded = true;
   }

   private String formatWarning(Lang template, String command, String existing, String target) {
      return template.toString().replace("%command%", command).replace("%existing%", existing).replace("%target%", target);
   }

   public ShopLoadReport validateConfiguredShops() {
      return this.reloadService.validateOnly(this.shops);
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

      if (!this.shopsLoaded) {
         player.sendMessage(this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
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
      if (!this.shopsLoaded) {
         player.sendMessage(this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
         return;
      }

      final ShopPackDefinition shopPack = this.getShopPack(shopPackId);
      final String menuId = shopPack == null ? null : shopPack.getMenuId();
      if (shopPack == null || menuId == null || this.main.getMenuRegistry() == null || this.main.getMenuRegistry().get(menuId) == null) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_INVALIDSHOP.toString().replace("%shop%", shopPackId));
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

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, false, null, null);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final String shopPackId, final String previousMenuId) {
      this.openSearchResults(player, query, requestedSortMode, requestedPage, false, shopPackId, previousMenuId);
   }

   public void openSearchResults(final Player player, final String query, final String requestedSortMode, final int requestedPage, final boolean compactMode, final String shopPackId, final String previousMenuId) {
      if (!this.shopsLoaded) {
         player.sendMessage(this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      } else if (!Settings.searchEnabled) {
         player.sendMessage(Lang.MSG_SEARCH_DISABLED.toMsg());
      } else {
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.SEARCH_RESULTS.name(), (Shop)null, 0, query, shopPackId);
         }

         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            public void onSuccess(PlayerData playerData) {
               List<ShopItem> results = ShopManager.this.searchShopItems(player, query, shopPackId);
               if (results.isEmpty()) {
                  player.sendMessage(Lang.MSG_SEARCH_NO_RESULTS.toMsg().replace("%query%", query));
               } else {
                  SearchResultsSession session = new SearchResultsSession(player, playerData, query);
                  ShopManager.this.applyPagedMenuState(session, requestedSortMode, requestedPage, compactMode, query);
                  session.setMenuId("search");
                  session.setShopPackId(shopPackId);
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

      return (new ConfiguredListMenu(this.main, ConfiguredListMenu.Kind.SEARCH, this.resolveListMenuDefinition("search", this.main.getConfigSearchMenu()))).render(player, session, entries);
   }

   private Inventory renderCustomMenu(Player player, CustomMenuSession session) {
      if (this.main.getMenuRegistry() == null) {
         return null;
      }

      com.zamin.zaminshop.gui.menu.model.ZMenuDefinition definition = this.main.getMenuRegistry().get(session.getMenuId());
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
      if (!this.shopsLoaded) {
         player.sendMessage(this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      } else if (!Settings.recentMenuEnabled) {
         player.sendMessage(Lang.MSG_RECENT_DISABLED.toMsg());
      } else {
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.RECENT_TRANSACTIONS.name(), (Shop)null, 0, (String)null);
         }

         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            public void onSuccess(PlayerData playerData) {
               RecentTransactionsSession session = new RecentTransactionsSession(player, playerData);
               ShopManager.this.applyPagedMenuState(session, requestedSortMode, requestedPage, compactMode, null);
               session.setMenuId("recent");
               if (ShopManager.this.main.getMenuRegistry() != null && ShopManager.this.main.getMenuRegistry().get("recent") != null) {
                  session.setCloseActions(ShopManager.this.main.getMenuRegistry().get("recent").getCloseActions());
               }
               ShopManager.this.menuOpenActionService.execute(player, "recent");
                InventoryUtils.openInventory(player, playerData, ShopManager.this.renderRecentTransactionsInventory(player, session), session);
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
      if (!this.shopsLoaded) {
         player.sendMessage(this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      } else {
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().updateMenuContext(player, MenuSession.MenuType.FAVORITES.name(), (Shop)null, 0, (String)null);
         }

         this.main.getPlayerManager().handlePlayerData(player, new Callback<PlayerData>() {
            public void onSuccess(PlayerData playerData) {
               FavoritesSession session = new FavoritesSession(player, playerData);
               ShopManager.this.applyPagedMenuState(session, requestedSortMode, requestedPage, compactMode, null);
               session.setMenuId("favorites");
               if (ShopManager.this.main.getMenuRegistry() != null && ShopManager.this.main.getMenuRegistry().get("favorites") != null) {
                  session.setCloseActions(ShopManager.this.main.getMenuRegistry().get("favorites").getCloseActions());
               }
               ShopManager.this.menuOpenActionService.execute(player, "favorites");
                InventoryUtils.openInventory(player, playerData, ShopManager.this.renderFavoritesInventory(player, session), session);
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

   com.zamin.zaminshop.gui.menu.model.ZMenuDefinition resolveListMenuDefinition(String id, com.zamin.zaminshop.common.support.BConfig config) {
      if (this.main.getMenuRegistry() != null) {
         com.zamin.zaminshop.gui.menu.model.ZMenuDefinition definition = this.main.getMenuRegistry().get(id);
         if (definition != null) {
            return definition;
         }
      }

      return (new com.zamin.zaminshop.gui.menu.ZMenuLoader()).load(id, config);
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
      return this.searchShopItems(player, query, null);
   }

   public List<ShopItem> searchShopItems(Player player, String query, String shopPackId) {
      return this.searchService.search(player, this.filterShopsByPack(shopPackId), query);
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

   /** @deprecated */
   @Deprecated
   public ShopItem findShopItemByItemStack(Player player, PlayerData playerData, ItemStack itemStack, boolean compareStackSize) {
      return this.findShopItemByItemStack(player, itemStack, compareStackSize);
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

   public ShopTransactionResult handleItemSell(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.transactionActionService.sellItem(player, shopItem, amount, silent, sellAll);
   }

   public ShopTransactionResult handleItemSellHand(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.transactionActionService.sellHand(player, shopItem, amount, silent, sellAll);
   }

   public ShopTransactionResult handleItemSellAll(Player player, ShopItem shopItem, boolean silent) {
      return this.transactionActionService.sellAll(player, shopItem, silent);
   }

   public ShopTransactionResult handleCommandBuy(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.transactionActionService.buyCommand(player, shopItem, amount, silent);
   }

   public ShopTransactionResult handleEnchantmentBuy(Player player, ShopItem shopItem) {
      return this.transactionActionService.buyEnchantment(player, shopItem);
   }

   public ShopTransactionResult handlePermissionBuy(Player player, ShopMenuSession session, ShopItem shopItem) {
      return this.transactionActionService.buyPermission(player, session, shopItem);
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


