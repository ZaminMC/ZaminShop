package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.gui.menu.ConfiguredListMenu;
import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import net.zaminmc.zaminshop.gui.menu.FavoritesSession;
import net.zaminmc.zaminshop.gui.menu.MenuPlaceholderContextBuilder;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.PagedMenuSession;
import net.zaminmc.zaminshop.gui.menu.RecentTransactionsSession;
import net.zaminmc.zaminshop.gui.menu.SearchResultsSession;
import net.zaminmc.zaminshop.gui.menu.ShopDirectorySession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import net.zaminmc.zaminshop.gui.menu.AmountSelectorMenu;
import net.zaminmc.zaminshop.gui.menu.BulkAmountSelectorMenu;
import net.zaminmc.zaminshop.gui.menu.ZMenuActionParser;
import net.zaminmc.zaminshop.gui.menu.ZMenuRequirementEvaluator;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuContext;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirementResult;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.platform.sound.ResolvedSound;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.player.PlayerPreferences;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

final class ConfiguredMenuActionHandler {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final ZMenuRequirementEvaluator requirementEvaluator;
   private final MenuPlaceholderContextBuilder placeholderContextBuilder;
   private final GuiTransactionFailureFeedback transactionFailureFeedback;

   ConfiguredMenuActionHandler(ZaminShopPlugin plugin, PlatformScheduler scheduler, GuiTransactionFailureFeedback transactionFailureFeedback) {
      this.plugin = plugin;
      this.scheduler = scheduler;
      this.requirementEvaluator = new ZMenuRequirementEvaluator(plugin);
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(plugin);
      this.transactionFailureFeedback = transactionFailureFeedback;
   }

   boolean handle(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession session, ShopItem shopItem) {
      List<String> actions = session.getConfiguredClickActions(slot, this.toConfiguredClickKey(clickType));
      if (actions == null || actions.isEmpty()) {
         return false;
      }

      if (this.plugin.getMenuNavigationService() != null) {
         this.plugin.getMenuNavigationService().beginActionChain(player, session);
      }

      try {
         ZRequirement requirement = session.getConfiguredClickRequirement(slot, this.toConfiguredClickKey(clickType));
         if (requirement != null && !requirement.isEmpty()) {
            ZRequirementResult result = this.requirementEvaluator.evaluate(player, requirement, this.createRequirementContext(player, session, shopItem));
            this.executeActions(player, playerData, result.getTriggeredActions(), slot, clickType, session, shopItem);
            if (!result.passed()) {
               return true;
            }
         }

         for(String action : actions) {
            this.execute(player, playerData, action, slot, clickType, session, shopItem);
         }

         return true;
      } finally {
         if (this.plugin.getMenuNavigationService() != null) {
            this.plugin.getMenuNavigationService().endActionChain(player);
         }
      }
   }

   void executeCloseActions(Player player, MenuSession session) {
      if (session == null || session.getCloseActions() == null || session.getCloseActions().isEmpty()) {
         return;
      }

      if (this.plugin.getMenuNavigationService() != null) {
         this.plugin.getMenuNavigationService().beginActionChain(player, session);
      }

      try {
         for(String action : session.getCloseActions()) {
            this.execute(player, null, action, -1, null, session, null);
         }
      } finally {
         if (this.plugin.getMenuNavigationService() != null) {
            this.plugin.getMenuNavigationService().endActionChain(player);
         }
      }
   }

   void reopenCurrentList(Player player, MenuSession session) {
      this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), this.getConfiguredPage(session));
   }

   private void execute(Player player, PlayerData playerData, String action, int slot, ClickType clickType, MenuSession session, ShopItem shopItem) {
      ZAction parsed = ZMenuActionParser.parse(action);
      if (parsed.getType() == ZActionType.UNKNOWN) {
         return;
      }

      switch (parsed.getType()) {
         case CLOSE:
            if (this.plugin.getMenuNavigationService() != null) {
               this.plugin.getMenuNavigationService().suppressCurrentClose(player);
            }
            this.scheduler.runAtEntityLater(player, player::closeInventory, 1L);
            return;
         case BACK_ON_CLOSE:
            if (this.plugin.getMenuNavigationService() != null) {
               this.plugin.getMenuNavigationService().armBackOnClose(player, session);
            }
            return;
         case OPEN:
            this.openConfiguredTarget(player, parsed.getArgument(), session);
            return;
         case OPEN_SHOP_MENU:
            this.openShopPackTarget(player, parsed.getArgument(), session);
            return;
         case OPEN_SHOP_CATEGORY:
            this.openShopCategoryTarget(player, parsed.getArgument(), session);
            return;
         case BACK:
            this.openBackTarget(player, session);
            return;
         case REFRESH:
            if (session instanceof ShopMenuSession) {
               ShopMenuSession shopSession = (ShopMenuSession)session;
               this.plugin.getShopManager().openShopMenu(player, shopSession.getShop(), shopSession.getCurrentPage(), false, shopSession);
               return;
            }
            this.refreshConfiguredMenu(player, session);
            return;
         case PREVIOUS_PAGE:
            if (session instanceof ShopMenuSession) {
               ShopMenuSession shopSession = (ShopMenuSession)session;
               if (shopSession.getCurrentPage() > 1) {
                  int targetPage = this.shouldJumpToPageEdge(session, slot, clickType) ? 1 : shopSession.getCurrentPage() - 1;
                  this.plugin.getShopManager().openShopMenu(player, shopSession.getShop(), targetPage, false, shopSession);
               }
               return;
            }
            this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), this.shouldJumpToPageEdge(session, slot, clickType) ? 0 : this.getConfiguredPage(session) - 1);
            return;
         case NEXT_PAGE:
            if (session instanceof ShopMenuSession) {
               ShopMenuSession shopSession = (ShopMenuSession)session;
               if (shopSession.getShop() != null && shopSession.getCurrentPage() < shopSession.getShop().getPages()) {
                  int targetPage = this.shouldJumpToPageEdge(session, slot, clickType) ? shopSession.getShop().getPages() : shopSession.getCurrentPage() + 1;
                  this.plugin.getShopManager().openShopMenu(player, shopSession.getShop(), targetPage, false, shopSession);
               }
               return;
            }
            this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), this.shouldJumpToPageEdge(session, slot, clickType) ? Integer.MAX_VALUE : this.getConfiguredPage(session) + 1);
            return;
         case CLEAR_RECENT:
            this.plugin.getRecentTransactionService().clear(player);
            this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), 0);
            return;
         case CLEAR_FAVORITES:
            this.plugin.getFavoriteService().clear(player);
            this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), 0);
            return;
         case TOGGLE_COMPACT_MODE:
            this.toggleCompactMode(session);
            this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), this.getConfiguredPage(session));
            return;
         case SORT_NEXT:
            this.reopenConfiguredListMenu(player, session, this.cycleConfiguredSortMode(session, 1), 0);
            return;
         case SORT_PREVIOUS:
            this.reopenConfiguredListMenu(player, session, this.cycleConfiguredSortMode(session, -1), 0);
            return;
         case SORT_RESET:
            ConfiguredListMenu menu = this.createConfiguredListMenu(session);
            this.reopenConfiguredListMenu(player, session, menu == null ? null : menu.getDefaultSortMode(), 0);
            return;
         case TOGGLE_PLAYER_SETTING:
            this.togglePlayerSetting(player, session, parsed.getArgument());
            return;
         case SEARCH:
            this.openSearchInput(player, playerData, session, parsed.getArgument());
            return;
         case CHANGE_AMOUNT:
            this.openAmountInput(player, playerData, session, parsed.getArgument());
            return;
         case AMOUNT:
            this.adjustAmountSelection(playerData, session, parsed.getArgument());
            return;
         case AMOUNT_CONFIRM:
            this.confirmAmountSelection(player, session, slot);
            return;
         case AMOUNT_CANCEL:
            this.cancelAmountSelection(player, session);
            return;
         case AMOUNT_SELL_ALL:
            this.sellAllFromAmountSelection(player, session, slot);
            return;
         case OPEN_BULK_BUY:
            this.openBulkBuyFromAmountSelection(player, playerData, session);
            return;
         case OPEN_BULK_SELL:
            this.openBulkSellFromAmountSelection(player, playerData, session);
            return;
         case RETURN_FROM_BULK:
            this.returnFromBulkSelection(player, session);
            return;
         case BUY_STACKS:
            this.executeBulkBuy(player, session, slot, shopItem, parsed.getArgument());
            return;
         case SELL_STACKS:
            this.executeBulkSell(player, session, slot, shopItem, parsed.getArgument());
            return;
         case MESSAGE:
            player.sendMessage(ChatUtils.fixColors(this.resolveActionArgument(player, parsed.getArgument())));
            return;
         case BROADCAST:
            Bukkit.broadcastMessage(ChatUtils.fixColors(this.resolveActionArgument(player, parsed.getArgument())));
            return;
         case CONSOLE:
            this.scheduler.runNextTick(ignored -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), stripLeadingSlash(this.resolveActionArgument(player, parsed.getArgument()))));
            return;
         case PLAYER:
            this.scheduler.runAtEntity(player, ignored -> Bukkit.dispatchCommand(player, stripLeadingSlash(this.resolveActionArgument(player, parsed.getArgument()))));
            return;
         case CHAT:
            this.scheduler.runAtEntity(player, ignored -> player.chat(this.resolveActionArgument(player, parsed.getArgument())));
            return;
         case SOUND:
         case RAWSOUND:
            this.playConfiguredSound(player, parsed.getArgument());
            return;
         case TOGGLE_FAVORITE:
            if (shopItem != null) {
               this.plugin.getFavoriteService().toggle(player, shopItem);
            }
            return;
         case BUY:
            if (shopItem != null) {
               this.executeConfiguredBuy(player, session, slot, shopItem, parsed.getArgument());
            }
            return;
         case SELL:
            if (shopItem != null) {
               this.executeConfiguredSell(player, session, slot, shopItem, parsed.getArgument());
            }
            return;
         case SELL_ALL:
            if (shopItem != null && shopItem.getType() == ShopItemType.ITEM) {
               if (this.transactionFailureFeedback.isActive(player, session, slot)) {
                  return;
               }
               boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
               ShopTransactionResult result = this.plugin.getShopManager().handleItemSellAll(player, shopItem, true, notifyFailure);
               this.transactionFailureFeedback.show(player, session, slot, result);
            }
            return;
         case SHOP:
         case CATEGORY:
            if (!parsed.getArgument().isEmpty()) {
               this.plugin.getShopManager().openShopMenu(player, parsed.getArgument(), this.resolveShopPackId(session), 1, true, session);
            }
            return;
         default:
            return;
      }
   }

   private void toggleCompactMode(MenuSession session) {
      PagedMenuSession pagedSession = this.getPagedSession(session);
      if (pagedSession != null) {
         pagedSession.toggleCompactMode();
      }
   }

   /**
    * Resolves an action argument string. Action arguments are internal
    * placeholders only; PlaceholderAPI stays off so commands and messages do not
    * silently depend on another plugin being installed.
    */
   private String resolveActionArgument(Player player, String argument) {
      net.zaminmc.zaminshop.service.placeholder.PlaceholderService placeholderService =
         this.plugin == null ? null : this.plugin.getPlaceholderService();
      return placeholderService == null
         ? argument
         : placeholderService.applyTextSurface(player, argument, null, net.zaminmc.zaminshop.service.placeholder.PlaceholderSurface.ACTION_ARGUMENT);
   }

   /**
    * Executes an {@code [amount] set/add/remove <value>} click action against the
    * open amount selector. This replaces the old amount-action metadata on item
    * types: amount controls are plain menu items whose behavior comes entirely
    * from their click actions.
    */
   private void adjustAmountSelection(PlayerData playerData, MenuSession session, String argument) {
      if (!(session instanceof AmountSelectorMenu) || playerData == null) {
         return;
      }

      // Guard against rapid double clicks queueing two adjustments in one tick.
      if (Settings.enableAmountSelectionFix && playerData.getLastAmountMenuClick() != 0L && System.currentTimeMillis() - playerData.getLastAmountMenuClick() <= 100L) {
         return;
      }
      playerData.setLastAmountMenuClick(System.currentTimeMillis());

      AmountSelectorMenu amountMenu = (AmountSelectorMenu) session;
      net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective directive = net.zaminmc.zaminshop.gui.menu.model.AmountActionDirective.parse(argument);
      if (directive == null || directive.getValue() < 1) {
         return;
      }

      String verb = directive.getVerb();
      int value = directive.getValue();
      int currentAmount = amountMenu.getItemAmount();
      int maxAmount = amountMenu.resolveAmountControlMaxAmount();

      if ("MAX".equals(verb)) {
         // Fill to the effective maximum for this action: money and storage for
         // buys, the sellable count for sells.
         int maxAllowed = this.resolveEffectiveMaxAmount(session.getPlayer(), amountMenu);
         if (maxAllowed >= 1 && maxAllowed != currentAmount) {
            amountMenu.setItemAmount(playerData, maxAllowed);
         }
         return;
      }

      if ("SET".equals(verb)) {
         if (value <= maxAmount && value != currentAmount) {
            amountMenu.setItemAmount(playerData, value);
         }
         return;
      }

      if ("ADD".equals(verb)) {
         if (currentAmount < maxAmount) {
            amountMenu.setItemAmount(playerData, Math.min(maxAmount, currentAmount + value));
         }
         return;
      }

      if ("REMOVE".equals(verb) && currentAmount - value >= 1) {
         amountMenu.setItemAmount(playerData, currentAmount - value);
      }
   }

   private int resolveEffectiveMaxAmount(Player player, AmountSelectorMenu amountMenu) {
      if (this.plugin == null || this.plugin.getMenuInputService() == null) {
         return amountMenu.resolveSelectableMaxAmount();
      }

      return this.plugin.getMenuInputService()
         .describeAmountInput(player, amountMenu.getShop(), amountMenu.getShopItem(), amountMenu.getActionType())
         .getMaxAllowed();
   }

   private void openConfiguredTarget(Player player, String target, MenuSession sourceSession) {
      this.scheduler.runAtEntityLater(player, () -> {
         String resolvedTarget = this.resolveConfiguredMenuTarget(target);
         if ("favorites".equalsIgnoreCase(resolvedTarget) || "favorite".equalsIgnoreCase(resolvedTarget) || "fav".equalsIgnoreCase(resolvedTarget)) {
            this.plugin.getShopManager().openFavorites(player);
         } else if ("recent".equalsIgnoreCase(resolvedTarget) || "history".equalsIgnoreCase(resolvedTarget) || "transactions".equalsIgnoreCase(resolvedTarget)) {
            this.plugin.getShopManager().openRecentTransactions(player);
         } else if ("main".equalsIgnoreCase(resolvedTarget) || "shop".equalsIgnoreCase(resolvedTarget) || "shop-directory".equalsIgnoreCase(resolvedTarget)) {
            String shopPackId = this.resolveShopPackId(sourceSession);
            if (shopPackId == null) {
               this.plugin.getShopManager().openShopDirectory(player);
            } else {
               this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, null);
            }
         } else if ("sell".equalsIgnoreCase(resolvedTarget) && this.plugin.getSellGuiManager() != null) {
            this.plugin.getSellGuiManager().open(player, sourceSession);
         } else if (resolvedTarget != null && this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(resolvedTarget.toLowerCase(Locale.ROOT)) != null) {
            this.openRegisteredMenu(player, resolvedTarget, sourceSession);
         } else if (resolvedTarget != null && this.plugin.getShopManager().resolveShop(resolvedTarget, this.resolveShopPackId(sourceSession)) != null) {
            this.plugin.getShopManager().openShopMenu(player, resolvedTarget, this.resolveShopPackId(sourceSession), true);
         }
      }, 1L);
   }

   private void openShopPackTarget(Player player, String argument, MenuSession sourceSession) {
      if (player == null) {
         return;
      }

      String shopPackId = this.firstToken(argument);
      if (shopPackId == null) {
         return;
      }

      String previousMenuId = sourceSession == null ? null : sourceSession.getMenuId();
      this.scheduler.runAtEntityLater(player, () -> this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, previousMenuId), 1L);
   }

   private void openShopCategoryTarget(Player player, String argument, MenuSession sourceSession) {
      if (player == null) {
         return;
      }

      String[] parts = this.splitActionArguments(argument, 2);
      String shopPackId;
      String categoryId;
      if (parts.length >= 2) {
         shopPackId = parts[0];
         categoryId = parts[1];
      } else if (parts.length == 1) {
         shopPackId = this.resolveShopPackId(sourceSession);
         categoryId = parts[0];
      } else {
         return;
      }

      if (categoryId == null || categoryId.trim().isEmpty()) {
         return;
      }

      String resolvedPackId = shopPackId == null || shopPackId.trim().isEmpty() ? this.resolveShopPackId(sourceSession) : shopPackId;
      this.scheduler.runAtEntityLater(player, () -> this.plugin.getShopManager().openShopMenu(player, categoryId, resolvedPackId, 1, true, sourceSession), 1L);
   }

   private void executeActions(Player player, PlayerData playerData, List<String> actions, int slot, ClickType clickType, MenuSession session, ShopItem shopItem) {
      if (actions == null || actions.isEmpty()) {
         return;
      }

      for(String action : actions) {
         this.execute(player, playerData, action, slot, clickType, session, shopItem);
      }
   }

   private void openRegisteredMenu(Player player, String target, MenuSession sourceSession) {
      PlayerData playerData = null;
      try {
         if (this.plugin.getPlayerManager().isPlayerLoaded(player)) {
            playerData = this.plugin.getPlayerManager().getPlayerData(player);
         }
      } catch (PlayerDataNotLoadedException ignored) {
      }

      String previousMenuId = playerData != null && playerData.hasOpenMenu() ? playerData.getOpenMenu().getMenuId() : null;
      this.plugin.getShopManager().openConfiguredMenu(player, target.toLowerCase(Locale.ROOT), previousMenuId, sourceSession);
   }

   private String resolveConfiguredMenuTarget(String target) {
      if (target == null) {
         return null;
      }

      String normalized = target.trim().toLowerCase(Locale.ROOT);
      if (normalized.isEmpty()) {
         return null;
      }

      if (this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(normalized) != null) {
         return normalized;
      }

      if (normalized.endsWith("_menu")) {
         String alias = normalized.substring(0, normalized.length() - "_menu".length());
         if (this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(alias) != null) {
            return alias;
         }
      }

      return normalized;
   }

   private void openBackTarget(Player player, MenuSession session) {
      if (session != null && session.getPreviousRuntimeSession() != null && this.reopenPreviousRuntimeMenu(player, session.getPreviousRuntimeSession())) {
         return;
      }

      if (session instanceof ShopMenuSession) {
         this.openShopBackTarget(player, (ShopMenuSession)session);
      } else if (this.getPagedSession(session) != null && this.getPagedSession(session).getPreviousMenuId() != null && this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(this.getPagedSession(session).getPreviousMenuId()) != null) {
         this.plugin.getShopManager().openConfiguredMenu(player, this.getPagedSession(session).getPreviousMenuId(), null, session);
      } else if (session instanceof RecentTransactionsSession || session instanceof FavoritesSession || session instanceof SearchResultsSession || session instanceof ShopDirectorySession) {
         String shopPackId = this.resolveShopPackId(session);
         if (shopPackId == null) {
            this.plugin.getShopManager().openShopDirectory(player);
         } else {
            this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, null);
         }
      }
   }

   private boolean reopenPreviousRuntimeMenu(Player player, MenuSession previousSession) {
      if (player == null || previousSession == null || previousSession.getPlayerData() == null) {
         return false;
      }

      if (previousSession instanceof AmountSelectorMenu || previousSession instanceof BulkAmountSelectorMenu) {
         org.bukkit.inventory.Inventory inventory = previousSession.getInventory();
         if (inventory == null) {
            return false;
         }

         net.zaminmc.zaminshop.util.InventoryUtils.openInventory(player, previousSession.getPlayerData(), inventory, previousSession);
         return true;
      }

      if (previousSession instanceof ShopMenuSession) {
         ShopMenuSession shopSession = (ShopMenuSession)previousSession;
         this.plugin.getShopManager().openShopMenu(player, shopSession.getShop(), shopSession.getCurrentPage(), false, shopSession);
         return true;
      }

      if (previousSession instanceof SearchResultsSession) {
         SearchResultsSession searchSession = (SearchResultsSession)previousSession;
         this.plugin.getShopManager().openSearchResults(player, searchSession.getQuery(), searchSession.getSortMode(), searchSession.getPage(), searchSession.isCompactMode(), searchSession.getShopPackId(), searchSession.getPreviousMenuId(), searchSession.getScopeShopId());
         return true;
      }

      if (previousSession instanceof FavoritesSession) {
         FavoritesSession favoritesSession = (FavoritesSession)previousSession;
         this.plugin.getShopManager().openFavorites(player, favoritesSession.getSortMode(), favoritesSession.getPage(), favoritesSession.isCompactMode());
         return true;
      }

      if (previousSession instanceof RecentTransactionsSession) {
         RecentTransactionsSession recentSession = (RecentTransactionsSession)previousSession;
         this.plugin.getShopManager().openRecentTransactions(player, recentSession.getSortMode(), recentSession.getPage(), recentSession.isCompactMode());
         return true;
      }

      if (previousSession instanceof CustomMenuSession) {
         CustomMenuSession customSession = (CustomMenuSession)previousSession;
         this.plugin.getShopManager().openConfiguredMenu(player, customSession.getMenuId(), customSession.getPreviousMenuId(), customSession);
         return true;
      }

      return false;
   }

   private void openShopBackTarget(Player player, ShopMenuSession session) {
      if (session.getPreviousShopId() != null && !session.getPreviousShopId().trim().isEmpty()) {
         this.plugin.getShopManager().openShopMenu(player, session.getPreviousShopId(), session.getPreviousShopPackId(), Math.max(1, session.getPreviousShopPage()), false);
         return;
      }

      if (session.getPreviousMenuType() == MenuSession.MenuType.MAIN) {
         String shopPackId = session.getPreviousShopPackId();
         if (shopPackId == null || shopPackId.trim().isEmpty()) {
            shopPackId = this.resolveShopPackId(session);
         }

         if (shopPackId == null || shopPackId.trim().isEmpty()) {
            this.plugin.getShopManager().openShopDirectory(player);
         } else {
            this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, null);
         }
         return;
      }

      if (session.getPreviousMenuId() != null && !session.getPreviousMenuId().trim().isEmpty() && this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(session.getPreviousMenuId()) != null) {
         this.plugin.getShopManager().openConfiguredMenu(player, session.getPreviousMenuId(), null, session);
         return;
      }

      String shopPackId = this.resolveShopPackId(session);
      if (shopPackId == null || shopPackId.trim().isEmpty()) {
         this.plugin.getShopManager().openShopDirectory(player);
      } else {
         this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, null);
      }
   }

   private void refreshConfiguredMenu(Player player, MenuSession session) {
      if (session instanceof RecentTransactionsSession || session instanceof FavoritesSession || session instanceof SearchResultsSession || session instanceof ShopDirectorySession || session instanceof CustomMenuSession) {
         this.plugin.getShopManager().refreshConfiguredMenu(player, session);
      }
   }

   private void reopenConfiguredListMenu(Player player, MenuSession session, String sortMode, int page) {
      int safePage = Math.max(0, page);
      final boolean compactMode = this.getPagedSession(session) != null && this.getPagedSession(session).isCompactMode();
      this.scheduler.runAtEntityLater(player, () -> {
         if (session instanceof RecentTransactionsSession) {
            this.plugin.getShopManager().openRecentTransactions(player, sortMode, safePage, compactMode);
         } else if (session instanceof SearchResultsSession) {
            SearchResultsSession searchResultsSession = (SearchResultsSession)session;
            this.plugin.getShopManager().openSearchResults(player, searchResultsSession.getQuery(), sortMode, safePage, compactMode, searchResultsSession.getShopPackId(), searchResultsSession.getPreviousMenuId(), searchResultsSession.getScopeShopId());
         } else if (session instanceof FavoritesSession) {
            this.plugin.getShopManager().openFavorites(player, sortMode, safePage, compactMode);
         } else if (session instanceof CustomMenuSession) {
            PagedMenuSession custom = this.getPagedSession(session);
            custom.setSortMode(sortMode);
            custom.setPage(safePage);
            this.plugin.getShopManager().openConfiguredMenu(player, session.getMenuId(), custom.getPreviousMenuId(), custom);
         }
      }, 1L);
   }

   private String cycleConfiguredSortMode(MenuSession session, int direction) {
      ConfiguredListMenu menu = this.createConfiguredListMenu(session);
      return menu == null ? this.getConfiguredSortMode(session) : menu.cycleSortMode(this.getConfiguredSortMode(session), direction);
   }

   private ConfiguredListMenu createConfiguredListMenu(MenuSession session) {
      if (session instanceof RecentTransactionsSession) {
         return this.createConfiguredListMenu("recent", ConfiguredListMenu.Kind.RECENT);
      } else if (session instanceof SearchResultsSession) {
         return this.createConfiguredListMenu("search", ConfiguredListMenu.Kind.SEARCH);
      } else if (session instanceof FavoritesSession) {
         return this.createConfiguredListMenu("favorites", ConfiguredListMenu.Kind.FAVORITES);
      } else if (session instanceof CustomMenuSession && this.plugin.getMenuRegistry() != null) {
         net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition definition = this.plugin.getMenuRegistry().get(session.getMenuId());
         ConfiguredListMenu.Kind kind = ConfiguredListMenu.detectKind(definition);
         if (kind != null) {
            return new ConfiguredListMenu(this.plugin, kind, definition);
         }
      }

      return null;
   }

   private ConfiguredListMenu createConfiguredListMenu(String menuId, ConfiguredListMenu.Kind kind) {
      if (this.plugin.getMenuRegistry() == null) {
         this.plugin.warning("Warning: configured menu '" + menuId + "' is unavailable because the menu registry is not active.");
         return null;
      }

      net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition definition = this.plugin.getMenuRegistry().get(menuId);
      if (definition == null) {
         this.plugin.warning("Warning: configured menu '" + menuId + "' is missing from the active menu registry.");
         return null;
      }

      return new ConfiguredListMenu(this.plugin, kind, definition);
   }

   private String getConfiguredSortMode(MenuSession session) {
      PagedMenuSession pagedSession = this.getPagedSession(session);
      return pagedSession == null ? null : pagedSession.getSortMode();
   }

   private int getConfiguredPage(MenuSession session) {
      PagedMenuSession pagedSession = this.getPagedSession(session);
      return pagedSession == null ? 0 : pagedSession.getPage();
   }

   private PagedMenuSession getPagedSession(MenuSession session) {
      return session instanceof PagedMenuSession ? (PagedMenuSession)session : null;
   }

   private String toConfiguredClickKey(ClickType clickType) {
      return clickType == null ? "" : clickType.name().toLowerCase(Locale.ROOT);
   }

   private boolean shouldJumpToPageEdge(MenuSession session, int slot, ClickType clickType) {
      // The jump behavior is slot-driven on purpose so page buttons can opt in per menu.
      return session != null && slot >= 0 && clickType != null && clickType.isShiftClick() && session.getConfiguredSlotFlag(slot, "shift-click-jump");
   }

   private void playConfiguredSound(Player player, String soundName) {
      if (soundName == null || soundName.trim().isEmpty()) {
         return;
      }

      String[] parts = soundName.trim().split("\\s+");
      String token = parts[0];
      float volume = this.parseFloat(parts, 1, 0.2F);
      float pitch = this.parseFloat(parts, 2, 1.0F);
      ResolvedSound resolvedSound = (new SoundResolver((new ServerCapabilityDetector()).detect())).resolve(new CanonicalSoundSpec(token));
      if (resolvedSound == null) {
         return;
      }

      if (resolvedSound.isModern()) {
         player.playSound(player.getLocation(), resolvedSound.getModernSoundKey(), volume, pitch);
      } else {
         player.playSound(player.getLocation(), resolvedSound.getLegacySound(), volume, pitch);
      }
   }

   private float parseFloat(String[] parts, int index, float fallback) {
      if (parts.length <= index) {
         return fallback;
      }

      try {
         return Float.parseFloat(parts[index]);
      } catch (NumberFormatException ignored) {
         return fallback;
      }
   }

   private void executeConfiguredBuy(Player player, MenuSession session, int slot, ShopItem shopItem, String argument) {
      if (this.transactionFailureFeedback.isActive(player, session, slot)) {
         return;
      }

      Integer amount = this.parseConfiguredAmount(player, shopItem, argument, 1, session);
      if (amount == null) {
         this.openAmountInput(player, session == null ? null : session.getPlayerData(), session, null);
         return;
      }
      boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
      ShopTransactionResult result = null;
      if (shopItem.getType() == ShopItemType.ITEM) {
         result = this.plugin.getShopManager().handleItemBuy(player, shopItem, amount.intValue(), true, notifyFailure);
      } else if (shopItem.getType() == ShopItemType.COMMAND) {
         result = this.plugin.getShopManager().handleCommandBuy(player, shopItem, amount.intValue(), true, notifyFailure);
      } else if (amount.intValue() == 1) {
         if (shopItem.getType() == ShopItemType.PERMISSION) {
            result = this.plugin.getShopManager().handlePermissionBuy(player, (ShopMenuSession)null, shopItem);
         } else if (shopItem.getType() == ShopItemType.ENCHANTMENT) {
            result = this.plugin.getShopManager().handleEnchantmentBuy(player, shopItem);
         }
      }

      this.transactionFailureFeedback.show(player, session, slot, result);
   }

   private void executeConfiguredSell(Player player, MenuSession session, int slot, ShopItem shopItem, String argument) {
      if (this.transactionFailureFeedback.isActive(player, session, slot)) {
         return;
      }

      Integer amount = this.parseConfiguredAmount(player, shopItem, argument, 1, session);
      if (amount == null) {
         this.openAmountInput(player, session == null ? null : session.getPlayerData(), session, null);
         return;
      }
      if (shopItem.getType() == ShopItemType.ITEM) {
         boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
         ShopTransactionResult result = this.plugin.getShopManager().handleItemSell(player, shopItem, amount.intValue(), true, notifyFailure, true);
         this.transactionFailureFeedback.show(player, session, slot, result);
      }
   }

   private void executeBulkBuy(Player player, MenuSession session, int slot, ShopItem shopItem, String argument) {
      if (!(session instanceof BulkAmountSelectorMenu) || shopItem == null) {
         return;
      }

      BulkAmountSelectorMenu bulkMenu = (BulkAmountSelectorMenu)session;
      int stackSize = Math.max(1, Settings.getMaxStackSize(bulkMenu.getItemStack()));
      Integer stacks = this.parseConfiguredAmount(player, shopItem, argument, 1, session);
      if (stacks == null) {
         return;
      }

      this.executeConfiguredBuy(player, session, slot, shopItem, String.valueOf(Math.max(1, stacks.intValue()) * stackSize));
   }

   private void executeBulkSell(Player player, MenuSession session, int slot, ShopItem shopItem, String argument) {
      if (!(session instanceof BulkAmountSelectorMenu) || shopItem == null) {
         return;
      }

      BulkAmountSelectorMenu bulkMenu = (BulkAmountSelectorMenu)session;
      int stackSize = Math.max(1, Settings.getMaxStackSize(bulkMenu.getItemStack()));
      Integer stacks = this.parseConfiguredAmount(player, shopItem, argument, 1, session);
      if (stacks == null) {
         return;
      }

      this.executeConfiguredSell(player, session, slot, shopItem, String.valueOf(Math.max(1, stacks.intValue()) * stackSize));
   }

   private void confirmAmountSelection(Player player, MenuSession session, int slot) {
      if (!(session instanceof AmountSelectorMenu)) {
         return;
      }

      AmountSelectorMenu amountMenu = (AmountSelectorMenu)session;
      if (this.transactionFailureFeedback.isActive(player, amountMenu, slot)) {
         return;
      }

      int selectedAmount = amountMenu.resolveDisplayedAmount();
      if (!Settings.currencySelectionBeforeAmountSelector
            && this.plugin.getCurrencySelectionService().shouldSelect(player, amountMenu.getShopItem(), amountMenu.getActionType())
            && this.plugin.getCurrencySelectionService().open(player, amountMenu.getPlayerData(), amountMenu.getShopItem(), amountMenu.getActionType(), selectedAmount, amountMenu)) {
         return;
      }
      if (amountMenu.getActionType() == net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY) {
         this.executeConfiguredBuy(player, amountMenu, slot, amountMenu.getShopItem(), String.valueOf(selectedAmount));
      } else if (amountMenu.getActionType() == net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL) {
         // The sell confirmation preference routes the sale through the shared
         // purchase confirmation menu first, mirroring confirm-purchases.
         if (this.shouldRequireSellConfirmation(amountMenu.getPlayerData(), amountMenu.getShopItem())
               && this.plugin.getShopManager().openPurchaseConfirmation(player, amountMenu.getPlayerData(), amountMenu.getShopItem(), selectedAmount, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL, amountMenu)) {
            return;
         }

         this.executeConfiguredSell(player, amountMenu, slot, amountMenu.getShopItem(), String.valueOf(selectedAmount));
      }
   }

   private boolean shouldRequireSellConfirmation(PlayerData playerData, ShopItem shopItem) {
      return playerData != null
            && playerData.getPreferences() != null
            && playerData.getPreferences().isConfirmSells()
            && shopItem != null
            && shopItem.getType() == ShopItemType.ITEM;
   }

   private void cancelAmountSelection(Player player, MenuSession session) {
      if (!(session instanceof AmountSelectorMenu)) {
         return;
      }

      AmountSelectorMenu amountMenu = (AmountSelectorMenu)session;
      if (amountMenu.getPreviousRuntimeSession() != null && this.reopenPreviousRuntimeMenu(player, amountMenu.getPreviousRuntimeSession())) {
         return;
      }

      this.openBackTarget(player, amountMenu);
   }

   private void sellAllFromAmountSelection(Player player, MenuSession session, int slot) {
      if (!(session instanceof AmountSelectorMenu)) {
         return;
      }

      AmountSelectorMenu amountMenu = (AmountSelectorMenu)session;
      ShopItem shopItem = amountMenu.getShopItem();
      if (shopItem == null || amountMenu.getActionType() != net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL || shopItem.getType() != ShopItemType.ITEM) {
         return;
      }

      if (this.transactionFailureFeedback.isActive(player, amountMenu, slot)) {
         return;
      }

      boolean notifyFailure = Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
      ShopTransactionResult result = this.plugin.getShopManager().handleItemSellAll(player, shopItem, true, notifyFailure);
      this.transactionFailureFeedback.show(player, amountMenu, slot, result);
   }

   private void openBulkBuyFromAmountSelection(Player player, PlayerData playerData, MenuSession session) {
      if (!(session instanceof AmountSelectorMenu)) {
         return;
      }

      AmountSelectorMenu amountMenu = (AmountSelectorMenu)session;
      ShopItem shopItem = amountMenu.getShopItem();
      if (shopItem == null || amountMenu.getActionType() != net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY || !Settings.enableBulkBuyGUI || !shopItem.isEnableBuyMoreGUI()) {
         return;
      }

      if (!PermissionManager.hasPermission(player, "zaminshop.player.buy-more")) {
         return;
      }

      BulkAmountSelectorMenu bulkBuyMenu = new BulkAmountSelectorMenu(
         player,
         playerData,
         MenuSession.MenuType.AMOUNT_SELECTION_BULK_BUY,
         amountMenu.getShop(),
         net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY,
         shopItem,
         amountMenu.getItemStack(),
         this.plugin.getShopManager().getBulkBuySettings(amountMenu.getShop()),
         this.plugin.getShopManager().getBulkBuyMenuId(amountMenu.getShop())
      );
      bulkBuyMenu.setPreviousRuntimeSession(amountMenu);
      net.zaminmc.zaminshop.util.InventoryUtils.openInventory(player, playerData, bulkBuyMenu.getInventory(), bulkBuyMenu);
   }

   private void openBulkSellFromAmountSelection(Player player, PlayerData playerData, MenuSession session) {
      if (!(session instanceof AmountSelectorMenu)) {
         return;
      }

      AmountSelectorMenu amountMenu = (AmountSelectorMenu)session;
      ShopItem shopItem = amountMenu.getShopItem();
      if (shopItem == null
         || amountMenu.getActionType() != net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL
         || !Settings.enableBulkSellGUI
         || !shopItem.isEnableSellMoreGUI()
         || shopItem.getType() == ShopItemType.COMMAND
         || !PermissionManager.hasPermission(player, "zaminshop.player.sell-more")) {
         return;
      }

      BulkAmountSelectorMenu bulkSellMenu = new BulkAmountSelectorMenu(
         player,
         playerData,
         MenuSession.MenuType.AMOUNT_SELECTION_BULK_SELL,
         amountMenu.getShop(),
         net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL,
         shopItem,
         amountMenu.getItemStack(),
         this.plugin.getShopManager().getBulkSellSettings(amountMenu.getShop()),
         this.plugin.getShopManager().getBulkSellMenuId(amountMenu.getShop())
      );
      bulkSellMenu.setPreviousRuntimeSession(amountMenu);
      net.zaminmc.zaminshop.util.InventoryUtils.openInventory(player, playerData, bulkSellMenu.getInventory(), bulkSellMenu);
   }

   private void returnFromBulkSelection(Player player, MenuSession session) {
      if (!(session instanceof BulkAmountSelectorMenu)) {
         return;
      }

      BulkAmountSelectorMenu bulkMenu = (BulkAmountSelectorMenu)session;
      if (bulkMenu.getPreviousRuntimeSession() != null && this.reopenPreviousRuntimeMenu(player, bulkMenu.getPreviousRuntimeSession())) {
         return;
      }

      this.openBackTarget(player, bulkMenu);
   }

   private Integer parseConfiguredAmount(Player player, ShopItem shopItem, String argument, int fallback, MenuSession session) {
      boolean inputBacked = argument != null && (argument.contains("%input%") || argument.contains("%amount-input%"));
      if (inputBacked && this.plugin.getMenuInputService() != null) {
         Integer selected = this.plugin.getMenuInputService().getSelectedAmount(player, shopItem == null ? null : shopItem.getShop(), shopItem, session instanceof AmountSelectorMenu ? ((AmountSelectorMenu)session).getActionType() : net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
         if (selected == null || selected.intValue() < 1) {
            return null;
         }
      }

      String resolved = PlaceholderUtils.apply(player, argument == null ? "" : argument);
      if (resolved != null) {
         String trimmed = resolved.trim();
         if (!trimmed.isEmpty()) {
            try {
               return Integer.valueOf(Math.max(1, Integer.parseInt(trimmed)));
            } catch (NumberFormatException ignored) {
               Integer trailingAmount = this.parseTrailingAmountToken(trimmed);
               if (trailingAmount != null) {
                  return trailingAmount;
               }
            }
         }
      }

      if (shopItem != null && player != null && this.plugin.getPlaceholderContextService() != null) {
         String contextAmount = this.plugin.getPlaceholderContextService().getValue(player, "amount");
         if (contextAmount != null && !contextAmount.trim().isEmpty()) {
            try {
               return Integer.valueOf(Math.max(1, Integer.parseInt(contextAmount.trim())));
            } catch (NumberFormatException ignored) {
            }
         }
      }

      try {
         return Integer.valueOf(Math.max(1, Integer.parseInt(argument.trim())));
      } catch (NumberFormatException ignored) {
         Integer trailingAmount = this.parseTrailingAmountToken(argument);
         return trailingAmount != null ? trailingAmount : Integer.valueOf(fallback);
      }
   }

   private Integer parseTrailingAmountToken(String rawArgument) {
      if (rawArgument == null) {
         return null;
      }

      String trimmed = rawArgument.trim();
      if (trimmed.isEmpty()) {
         return null;
      }

      String[] tokens = trimmed.split("\\s+");
      if (tokens.length < 2) {
         return null;
      }

      String lastToken = tokens[tokens.length - 1];
      if (lastToken == null || lastToken.trim().isEmpty()) {
         return null;
      }

      try {
         return Integer.valueOf(Math.max(1, Integer.parseInt(lastToken.trim())));
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private void openSearchInput(Player player, PlayerData playerData, MenuSession session, String forcedMode) {
      if (player == null || playerData == null || session == null || this.plugin.getMenuInputService() == null) {
         return;
      }

      this.plugin.getMenuInputService().requestSearch(player, playerData, session, forcedMode);
   }

   private void openAmountInput(Player player, PlayerData playerData, MenuSession session, String forcedMode) {
      if (player == null || playerData == null || !(session instanceof AmountSelectorMenu) || this.plugin.getMenuInputService() == null) {
         return;
      }

      this.plugin.getMenuInputService().requestAmount(player, playerData, (AmountSelectorMenu)session, forcedMode);
   }

   private void togglePlayerSetting(Player player, MenuSession session, String argument) {
      if (session == null || session.getPlayerData() == null || session.getPlayerData().getPreferences() == null) {
         return;
      }

      PlayerPreferences preferences = session.getPlayerData().getPreferences();
      preferences.toggle(argument);
      this.plugin.getDataManager().savePlayerData(session.getPlayerData());
      this.refreshConfiguredMenu(player, session);
   }

   private static String stripLeadingSlash(String command) {
      return command != null && command.startsWith("/") ? command.substring(1) : command;
   }

   private String resolveShopPackId(MenuSession session) {
      if (session == null) {
         return null;
      }

      String shopPackId = session.getShopPackId();
      return shopPackId == null || shopPackId.trim().isEmpty() ? null : shopPackId;
   }

   private String firstToken(String argument) {
      String[] parts = this.splitActionArguments(argument, 1);
      return parts.length == 0 ? null : parts[0];
   }

   private String[] splitActionArguments(String argument, int maxParts) {
      if (argument == null) {
         return new String[0];
      }

      String trimmed = argument.trim();
      if (trimmed.isEmpty()) {
         return new String[0];
      }

      return maxParts > 0 ? trimmed.split("\\s+", maxParts) : trimmed.split("\\s+");
   }

   private ZMenuContext createRequirementContext(Player player, MenuSession session, ShopItem shopItem) {
      Map<String, String> placeholders = this.placeholderContextBuilder.createBase(player);
      placeholders.put("%player%", player == null ? "" : player.getName());
      return this.placeholderContextBuilder.createContext(player, session, session == null ? null : session.getShop(), shopItem, placeholders);
   }
}
