package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryUtils;
import java.util.Collections;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class MenuBackTarget {
   private final MenuSession.MenuType type;
   private final String menuId;
   private final String shopId;
   private final String shopPackId;
   private final int page;
   private final String previousMenuId;
   private final MenuSession.MenuType previousMenuType;
   private final String previousShopId;
   private final String previousShopPackId;
   private final int previousShopPage;
   private final String sortMode;
   private final boolean compactMode;
   private final String query;
   private final String scopeShopId;
   private final String itemId;
   private final ShopManager.ShopAction action;
   private final int amount;
   private final MenuBackTarget parentBackTarget;
   private final long generation;

   private MenuBackTarget(
      MenuSession.MenuType type,
      String menuId,
      String shopId,
      String shopPackId,
      int page,
      String previousMenuId,
      MenuSession.MenuType previousMenuType,
      String previousShopId,
      String previousShopPackId,
      int previousShopPage,
      String sortMode,
      boolean compactMode,
      String query,
      String scopeShopId,
      String itemId,
      ShopManager.ShopAction action,
      int amount,
      MenuBackTarget parentBackTarget,
      long generation
   ) {
      this.type = type;
      this.menuId = normalize(menuId);
      this.shopId = normalize(shopId);
      this.shopPackId = normalize(shopPackId);
      this.page = Math.max(0, page);
      this.previousMenuId = normalize(previousMenuId);
      this.previousMenuType = previousMenuType;
      this.previousShopId = normalize(previousShopId);
      this.previousShopPackId = normalize(previousShopPackId);
      this.previousShopPage = Math.max(0, previousShopPage);
      this.sortMode = normalize(sortMode);
      this.compactMode = compactMode;
      this.query = query == null ? null : query;
      this.scopeShopId = normalize(scopeShopId);
      this.itemId = normalize(itemId);
      this.action = action;
      this.amount = Math.max(1, amount);
      this.parentBackTarget = parentBackTarget;
      this.generation = generation;
   }

   static MenuBackTarget capture(MenuSession session, int maxDepth) {
      if (session == null || maxDepth < 1) {
         return null;
      }

      Shop shop = session.getShop();
      MenuBackTarget parent = session.getBackOnCloseTarget() == null ? null : capture(session.getBackOnCloseTarget(), maxDepth - 1);
      if (session instanceof ShopMenuSession) {
         ShopMenuSession shopSession = (ShopMenuSession)session;
         return new MenuBackTarget(
            session.getType(),
            session.getMenuId(),
            shop == null ? null : shop.getId(),
            session.getShopPackId(),
            Math.max(1, shopSession.getCurrentPage()),
            shopSession.getPreviousMenuId(),
            shopSession.getPreviousMenuType(),
            shopSession.getPreviousShopId(),
            shopSession.getPreviousShopPackId(),
            Math.max(1, shopSession.getPreviousShopPage()),
            null,
            false,
            null,
            null,
            session.getPrimaryContextShopItem() == null ? null : session.getPrimaryContextShopItem().getId(),
            session.getPrimaryContextAction(),
            session.getPrimaryContextAmount(),
            parent,
            session.getMenuRuntimeGeneration()
         );
      }

      if (session instanceof SearchResultsSession) {
         SearchResultsSession searchSession = (SearchResultsSession)session;
         return new MenuBackTarget(
            session.getType(),
            session.getMenuId(),
            null,
            session.getShopPackId(),
            searchSession.getPage(),
            searchSession.getPreviousMenuId(),
            null,
            null,
            null,
            0,
            searchSession.getSortMode(),
            searchSession.isCompactMode(),
            searchSession.getQuery(),
            searchSession.getScopeShopId(),
            session.getPrimaryContextShopItem() == null ? null : session.getPrimaryContextShopItem().getId(),
            session.getPrimaryContextAction(),
            session.getPrimaryContextAmount(),
            parent,
            session.getMenuRuntimeGeneration()
         );
      }

      if (session instanceof FavoritesSession || session instanceof RecentTransactionsSession || session instanceof CustomMenuSession) {
         PagedMenuSession pagedSession = (PagedMenuSession)session;
         return new MenuBackTarget(
            session.getType(),
            session.getMenuId(),
            shop == null ? null : shop.getId(),
            session.getShopPackId(),
            pagedSession.getPage(),
            pagedSession.getPreviousMenuId(),
            null,
            null,
            null,
            0,
            pagedSession.getSortMode(),
            pagedSession.isCompactMode(),
            pagedSession.getQuery(),
            null,
            session.getPrimaryContextShopItem() == null ? null : session.getPrimaryContextShopItem().getId(),
            session.getPrimaryContextAction(),
            session.getPrimaryContextAmount(),
            parent,
            session.getMenuRuntimeGeneration()
         );
      }

      return new MenuBackTarget(
         session.getType(),
         session.getMenuId(),
         shop == null ? null : shop.getId(),
         session.getShopPackId(),
         session instanceof AmountSelectorMenu ? ((AmountSelectorMenu)session).resolveDisplayedAmount() : session.getPrimaryContextAmount(),
         null,
         null,
         null,
         null,
         0,
         null,
         false,
         null,
         null,
         session.getPrimaryContextShopItem() == null ? null : session.getPrimaryContextShopItem().getId(),
         session.getPrimaryContextAction(),
         session instanceof CurrencySelectionMenu ? ((CurrencySelectionMenu)session).getAmount() : session.getPrimaryContextAmount(),
         parent,
         session.getMenuRuntimeGeneration()
      );
   }

   private static MenuBackTarget capture(MenuBackTarget target, int maxDepth) {
      if (target == null || maxDepth < 1) {
         return null;
      }

      MenuBackTarget parent = target.parentBackTarget == null ? null : capture(target.parentBackTarget, maxDepth - 1);
      return new MenuBackTarget(
         target.type,
         target.menuId,
         target.shopId,
         target.shopPackId,
         target.page,
         target.previousMenuId,
         target.previousMenuType,
         target.previousShopId,
         target.previousShopPackId,
         target.previousShopPage,
         target.sortMode,
         target.compactMode,
         target.query,
         target.scopeShopId,
         target.itemId,
         target.action,
         target.amount,
         parent,
         target.generation
      );
   }

   MenuBackTarget getParentBackTarget() {
      return this.parentBackTarget;
   }

   long getGeneration() {
      return this.generation;
   }

   boolean matches(MenuSession session) {
      if (session == null || this.type != session.getType()) {
         return false;
      }

      switch(this.type) {
      case SHOP:
         if (!(session instanceof ShopMenuSession)) {
            return false;
         }
         ShopMenuSession shopSession = (ShopMenuSession)session;
         Shop sessionShop = shopSession.getShop();
         return equalsIgnoreCase(this.shopId, sessionShop == null ? null : sessionShop.getId())
            && equalsIgnoreCase(this.shopPackId, session.getShopPackId())
            && this.page == Math.max(1, shopSession.getCurrentPage());
      case SEARCH_RESULTS:
         return session instanceof SearchResultsSession
            && equalsIgnoreCase(this.shopPackId, session.getShopPackId())
            && equalsIgnoreCase(this.query, ((SearchResultsSession)session).getQuery())
            && equalsIgnoreCase(this.scopeShopId, ((SearchResultsSession)session).getScopeShopId());
      case FAVORITES:
      case RECENT_TRANSACTIONS:
         return true;
      case CUSTOM:
         return session instanceof CustomMenuSession && equalsIgnoreCase(this.menuId, session.getMenuId());
      case MAIN:
         return equalsIgnoreCase(this.menuId, session.getMenuId());
      case AMOUNT_SELECTION:
      case AMOUNT_SELECTION_BULK_BUY:
      case AMOUNT_SELECTION_BULK_SELL:
      case CURRENCY_SELECTION:
         return equalsIgnoreCase(this.shopId, session.getShop() == null ? null : session.getShop().getId())
            && equalsIgnoreCase(this.itemId, session.getPrimaryContextShopItem() == null ? null : session.getPrimaryContextShopItem().getId())
            && this.action == session.getPrimaryContextAction();
      default:
         return false;
      }
   }

   MenuSession buildRuntimeSeed(ZaminShopPlugin plugin, Player player, PlayerData playerData) {
      if (plugin == null || player == null || playerData == null) {
         return null;
      }

      switch(this.type) {
      case SHOP:
         Shop shop = this.resolveShop(plugin);
         if (shop == null) {
            return null;
         }

         ShopMenuSession shopSession = new ShopMenuSession(player, playerData, MenuSession.MenuType.SHOP, shop, Collections.emptyMap(), Math.max(1, this.page));
         shopSession.setShopPackId(this.shopPackId);
         shopSession.setPreviousMenuType(this.previousMenuType);
         shopSession.setPreviousMenuId(this.previousMenuId);
         shopSession.setPreviousShopId(this.previousShopId);
         shopSession.setPreviousShopPackId(this.previousShopPackId);
         shopSession.setPreviousShopPage(this.previousShopPage);
         return shopSession;
      case SEARCH_RESULTS:
         SearchResultsSession searchSession = new SearchResultsSession(player, playerData, this.query == null ? "" : this.query);
         searchSession.setMenuId(this.menuId);
         searchSession.setShopPackId(this.shopPackId);
         searchSession.setScopeShopId(this.scopeShopId);
         searchSession.setPreviousMenuId(this.previousMenuId);
         searchSession.setSortMode(this.sortMode);
         searchSession.setPage(this.page);
         if (this.compactMode) {
            searchSession.toggleCompactMode();
         }
         return searchSession;
      case CUSTOM:
         CustomMenuSession customSession = new CustomMenuSession(player, playerData, this.menuId, this.previousMenuId);
         customSession.setShopPackId(this.shopPackId);
         customSession.setSortMode(this.sortMode);
         customSession.setPage(this.page);
         customSession.setQuery(this.query);
         if (this.compactMode) {
            customSession.toggleCompactMode();
         }
         return customSession;
      case FAVORITES:
         FavoritesSession favoritesSession = new FavoritesSession(player, playerData);
         favoritesSession.setMenuId(this.menuId);
         favoritesSession.setSortMode(this.sortMode);
         favoritesSession.setPage(this.page);
         if (this.compactMode) {
            favoritesSession.toggleCompactMode();
         }
         return favoritesSession;
      case RECENT_TRANSACTIONS:
         RecentTransactionsSession recentSession = new RecentTransactionsSession(player, playerData);
         recentSession.setMenuId(this.menuId);
         recentSession.setSortMode(this.sortMode);
         recentSession.setPage(this.page);
         if (this.compactMode) {
            recentSession.toggleCompactMode();
         }
         return recentSession;
      default:
         return null;
      }
   }

   boolean reopen(ZaminShopPlugin plugin, Player player) {
      if (plugin == null || player == null || !player.isOnline() || this.generation != plugin.getMenuRuntimeGeneration()) {
         return false;
      }

      PlayerData playerData;
      try {
         if (!plugin.getPlayerManager().isPlayerLoaded(player)) {
            return false;
         }
         playerData = plugin.getPlayerManager().getPlayerData(player);
      } catch (PlayerDataNotLoadedException exception) {
         return false;
      }

      switch(this.type) {
      case MAIN:
         plugin.getShopManager().openShopDirectory(player);
         return true;
      case SHOP:
         Shop shop = this.resolveShop(plugin);
         if (shop == null) {
            return false;
         }
         plugin.getShopManager().openShopMenu(player, shop, Math.max(1, this.page), false, (MenuSession)this.buildRuntimeSeed(plugin, player, playerData));
         return true;
      case SEARCH_RESULTS:
         plugin.getShopManager().openSearchResults(player, this.query == null ? "" : this.query, this.sortMode, this.page, this.compactMode, this.shopPackId, this.previousMenuId, this.scopeShopId);
         return true;
      case FAVORITES:
         plugin.getShopManager().openFavorites(player, this.sortMode, this.page, this.compactMode);
         return true;
      case RECENT_TRANSACTIONS:
         plugin.getShopManager().openRecentTransactions(player, this.sortMode, this.page, this.compactMode);
         return true;
      case CUSTOM:
         plugin.getShopManager().openConfiguredMenu(player, this.menuId, this.previousMenuId, this.buildRuntimeSeed(plugin, player, playerData));
         return true;
      case AMOUNT_SELECTION:
         return this.reopenAmountSelector(plugin, player, playerData);
      case AMOUNT_SELECTION_BULK_BUY:
      case AMOUNT_SELECTION_BULK_SELL:
         return this.reopenBulkSelector(plugin, player, playerData);
      case CURRENCY_SELECTION:
         return this.reopenCurrencySelection(plugin, player, playerData);
      default:
         return false;
      }
   }

   private boolean reopenAmountSelector(ZaminShopPlugin plugin, Player player, PlayerData playerData) {
      ShopItem shopItem = this.resolveShopItem(plugin);
      Shop shop = shopItem == null ? null : shopItem.getShop();
      if (shopItem == null || shop == null || this.action == null) {
         return false;
      }

      ItemStack preview = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      AmountSelectorMenu menu = new AmountSelectorMenu(player, playerData, MenuSession.MenuType.AMOUNT_SELECTION, shop, this.action, shopItem, preview, plugin.getShopManager().getAmountSelectorSettings(shop));
      menu.setPreviousRuntimeSession(this.parentBackTarget == null ? null : this.parentBackTarget.buildRuntimeSeed(plugin, player, playerData));
      menu.setItemAmount(playerData, this.amount);
      InventoryUtils.openInventory(player, playerData, menu.getInventory(), menu);
      return true;
   }

   private boolean reopenBulkSelector(ZaminShopPlugin plugin, Player player, PlayerData playerData) {
      ShopItem shopItem = this.resolveShopItem(plugin);
      Shop shop = shopItem == null ? null : shopItem.getShop();
      if (shopItem == null || shop == null || this.action == null) {
         return false;
      }

      ItemStack preview = shopItem.getPlaceholder() == null ? shopItem.getItem().clone() : shopItem.getPlaceholder().clone();
      String menuId = this.type == MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL
         ? plugin.getShopManager().getBulkSellMenuId(shop)
         : plugin.getShopManager().getBulkBuyMenuId(shop);
      BulkAmountSelectorMenu menu = new BulkAmountSelectorMenu(
         player,
         playerData,
         this.type,
         shop,
         this.action,
         shopItem,
         preview,
         this.type == MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL ? plugin.getShopManager().getBulkSellSettings(shop) : plugin.getShopManager().getBulkBuySettings(shop),
         menuId
      );
      menu.setPreviousRuntimeSession(this.parentBackTarget == null ? null : this.parentBackTarget.buildRuntimeSeed(plugin, player, playerData));
      InventoryUtils.openInventory(player, playerData, menu.getInventory(), menu);
      return true;
   }

   private boolean reopenCurrencySelection(ZaminShopPlugin plugin, Player player, PlayerData playerData) {
      ShopItem shopItem = this.resolveShopItem(plugin);
      if (shopItem == null || this.action == null) {
         return false;
      }

      MenuSession sourceSeed = this.parentBackTarget == null ? null : this.parentBackTarget.buildRuntimeSeed(plugin, player, playerData);
      return plugin.getCurrencySelectionService().open(player, playerData, shopItem, this.action, this.amount, sourceSeed);
   }

   private Shop resolveShop(ZaminShopPlugin plugin) {
      return plugin == null ? null : plugin.getShopManager().resolveShop(this.shopId, this.shopPackId);
   }

   private ShopItem resolveShopItem(ZaminShopPlugin plugin) {
      Shop shop = this.resolveShop(plugin);
      return shop == null || this.itemId == null ? null : shop.getShopItem(this.itemId);
   }

   private static boolean equalsIgnoreCase(String left, String right) {
      if (left == null || right == null) {
         return left == null && right == null;
      }

      return left.equalsIgnoreCase(right);
   }

   private static String normalize(String value) {
      return value == null || value.trim().isEmpty() ? null : value.trim();
   }
}
