package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.gui.menu.ConfiguredListMenu;
import com.zamin.zaminshop.gui.menu.CustomMenuSession;
import com.zamin.zaminshop.gui.menu.FavoritesSession;
import com.zamin.zaminshop.gui.menu.MenuPlaceholderContextBuilder;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.RecentTransactionsSession;
import com.zamin.zaminshop.gui.menu.SearchResultsSession;
import com.zamin.zaminshop.gui.menu.ShopDirectorySession;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.gui.menu.ZMenuActionParser;
import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.gui.menu.ZMenuRequirementEvaluator;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
import com.zamin.zaminshop.gui.menu.model.ZMenuContext;
import com.zamin.zaminshop.gui.menu.model.ZRequirement;
import com.zamin.zaminshop.gui.menu.model.ZRequirementResult;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.zamin.zaminshop.platform.sound.ResolvedSound;
import com.zamin.zaminshop.platform.sound.SoundResolver;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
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

   ConfiguredMenuActionHandler(ZaminShopPlugin plugin, PlatformScheduler scheduler) {
      this.plugin = plugin;
      this.scheduler = scheduler;
      this.requirementEvaluator = new ZMenuRequirementEvaluator(plugin);
      this.placeholderContextBuilder = new MenuPlaceholderContextBuilder(plugin);
   }

   boolean handle(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession session, ShopItem shopItem) {
      List<String> actions = session.getConfiguredClickActions(slot, this.toConfiguredClickKey(clickType));
      if (actions == null || actions.isEmpty()) {
         return false;
      }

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
   }

   void executeCloseActions(Player player, MenuSession session) {
      if (session == null || session.getCloseActions() == null || session.getCloseActions().isEmpty()) {
         return;
      }

      for(String action : session.getCloseActions()) {
         this.execute(player, null, action, -1, null, session, null);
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
            this.scheduler.runAtEntityLater(player, player::closeInventory, 1L);
            return;
         case OPEN:
            this.openConfiguredTarget(player, parsed.getArgument(), session);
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
            this.plugin.getRecentTransactionService().clear(player.getUniqueId());
            this.reopenConfiguredListMenu(player, session, this.getConfiguredSortMode(session), 0);
            return;
         case CLEAR_FAVORITES:
            this.plugin.getFavoriteService().clear(player.getUniqueId());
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
         case MESSAGE:
            player.sendMessage(ChatUtils.fixColors(PlaceholderUtils.apply(player, parsed.getArgument())));
            return;
         case BROADCAST:
            Bukkit.broadcastMessage(ChatUtils.fixColors(PlaceholderUtils.apply(player, parsed.getArgument())));
            return;
         case CONSOLE:
            this.scheduler.runNextTick(ignored -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), stripLeadingSlash(PlaceholderUtils.apply(player, parsed.getArgument()))));
            return;
         case PLAYER:
            this.scheduler.runAtEntity(player, ignored -> Bukkit.dispatchCommand(player, stripLeadingSlash(PlaceholderUtils.apply(player, parsed.getArgument()))));
            return;
         case CHAT:
            this.scheduler.runAtEntity(player, ignored -> player.chat(PlaceholderUtils.apply(player, parsed.getArgument())));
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
               this.executeConfiguredBuy(player, shopItem, parsed.getArgument());
            }
            return;
         case SELL:
            if (shopItem != null) {
               this.executeConfiguredSell(player, shopItem, parsed.getArgument());
            }
            return;
         case SELL_ALL:
            if (shopItem != null && shopItem.getType() == ShopItemType.ITEM) {
               this.plugin.getShopManager().handleItemSellAll(player, shopItem, true);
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
      if (session instanceof RecentTransactionsSession) {
         ((RecentTransactionsSession)session).toggleCompactMode();
      } else if (session instanceof FavoritesSession) {
         ((FavoritesSession)session).toggleCompactMode();
      } else if (session instanceof CustomMenuSession) {
         ((CustomMenuSession)session).toggleCompactMode();
      }
   }

   private void openConfiguredTarget(Player player, String target, MenuSession sourceSession) {
      this.scheduler.runAtEntityLater(player, () -> {
         if ("favorites".equalsIgnoreCase(target) || "favorite".equalsIgnoreCase(target) || "fav".equalsIgnoreCase(target)) {
            this.plugin.getShopManager().openFavorites(player);
         } else if ("recent".equalsIgnoreCase(target) || "history".equalsIgnoreCase(target) || "transactions".equalsIgnoreCase(target)) {
            this.plugin.getShopManager().openRecentTransactions(player);
         } else if ("main".equalsIgnoreCase(target) || "shop".equalsIgnoreCase(target) || "shop-directory".equalsIgnoreCase(target)) {
            String shopPackId = this.resolveShopPackId(sourceSession);
            if (shopPackId == null) {
               this.plugin.getShopManager().openShopDirectory(player);
            } else {
               this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, null);
            }
         } else if ("sell".equalsIgnoreCase(target) && this.plugin.getSellGuiManager() != null) {
            this.plugin.getSellGuiManager().open(player, sourceSession);
         } else if (this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(target.toLowerCase(Locale.ROOT)) != null) {
            this.openRegisteredMenu(player, target, sourceSession);
         } else if (this.plugin.getShopManager().resolveShop(target, this.resolveShopPackId(sourceSession)) != null) {
            this.plugin.getShopManager().openShopMenu(player, target, this.resolveShopPackId(sourceSession), true);
         }
      }, 1L);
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

   private void openBackTarget(Player player, MenuSession session) {
      if (session instanceof ShopMenuSession) {
         this.openShopBackTarget(player, (ShopMenuSession)session);
      } else if (session instanceof CustomMenuSession && ((CustomMenuSession)session).getPreviousMenuId() != null && this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(((CustomMenuSession)session).getPreviousMenuId()) != null) {
         this.plugin.getShopManager().openConfiguredMenu(player, ((CustomMenuSession)session).getPreviousMenuId(), null);
      } else if (session instanceof SearchResultsSession && ((SearchResultsSession)session).getPreviousMenuId() != null && this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(((SearchResultsSession)session).getPreviousMenuId()) != null) {
         this.plugin.getShopManager().openConfiguredMenu(player, ((SearchResultsSession)session).getPreviousMenuId(), null, session);
      } else if (session instanceof RecentTransactionsSession || session instanceof FavoritesSession || session instanceof SearchResultsSession || session instanceof ShopDirectorySession) {
         String shopPackId = this.resolveShopPackId(session);
         if (shopPackId == null) {
            this.plugin.getShopManager().openShopDirectory(player);
         } else {
            this.plugin.getShopManager().openShopPackMain(player, shopPackId, false, null);
         }
      }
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
      this.scheduler.runAtEntityLater(player, () -> {
         if (session instanceof RecentTransactionsSession) {
            this.plugin.getShopManager().openRecentTransactions(player, sortMode, safePage);
         } else if (session instanceof SearchResultsSession) {
            SearchResultsSession searchResultsSession = (SearchResultsSession)session;
            this.plugin.getShopManager().openSearchResults(player, searchResultsSession.getQuery(), sortMode, safePage, searchResultsSession.getShopPackId(), searchResultsSession.getPreviousMenuId());
         } else if (session instanceof FavoritesSession) {
            this.plugin.getShopManager().openFavorites(player, sortMode, safePage);
         } else if (session instanceof CustomMenuSession) {
            CustomMenuSession custom = (CustomMenuSession)session;
            custom.setSortMode(sortMode);
            custom.setPage(safePage);
            this.plugin.getShopManager().openConfiguredMenu(player, custom.getMenuId(), custom.getPreviousMenuId(), custom);
         }
      }, 1L);
   }

   private String cycleConfiguredSortMode(MenuSession session, int direction) {
      ConfiguredListMenu menu = this.createConfiguredListMenu(session);
      return menu == null ? this.getConfiguredSortMode(session) : menu.cycleSortMode(this.getConfiguredSortMode(session), direction);
   }

   private ConfiguredListMenu createConfiguredListMenu(MenuSession session) {
      if (session instanceof RecentTransactionsSession) {
         return new ConfiguredListMenu(this.plugin, ConfiguredListMenu.Kind.RECENT, this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get("recent") != null ? this.plugin.getMenuRegistry().get("recent") : (new ZMenuLoader()).load("recent", this.plugin.getConfigRecentMenu()));
      } else if (session instanceof SearchResultsSession) {
         return new ConfiguredListMenu(this.plugin, ConfiguredListMenu.Kind.SEARCH, this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get("search") != null ? this.plugin.getMenuRegistry().get("search") : (new ZMenuLoader()).load("search", this.plugin.getConfigSearchMenu()));
      } else if (session instanceof FavoritesSession) {
         return new ConfiguredListMenu(this.plugin, ConfiguredListMenu.Kind.FAVORITES, this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get("favorites") != null ? this.plugin.getMenuRegistry().get("favorites") : (new ZMenuLoader()).load("favorites", this.plugin.getConfigFavoritesMenu()));
      } else if (session instanceof CustomMenuSession && this.plugin.getMenuRegistry() != null) {
         com.zamin.zaminshop.gui.menu.model.ZMenuDefinition definition = this.plugin.getMenuRegistry().get(session.getMenuId());
         ConfiguredListMenu.Kind kind = ConfiguredListMenu.detectKind(definition);
         if (kind != null) {
            return new ConfiguredListMenu(this.plugin, kind, definition);
         }
      }

      return null;
   }

   private String getConfiguredSortMode(MenuSession session) {
      return session instanceof RecentTransactionsSession ? ((RecentTransactionsSession)session).getSortMode() : session instanceof SearchResultsSession ? ((SearchResultsSession)session).getSortMode() : session instanceof FavoritesSession ? ((FavoritesSession)session).getSortMode() : session instanceof CustomMenuSession ? ((CustomMenuSession)session).getSortMode() : null;
   }

   private int getConfiguredPage(MenuSession session) {
      return session instanceof RecentTransactionsSession ? ((RecentTransactionsSession)session).getPage() : session instanceof SearchResultsSession ? ((SearchResultsSession)session).getPage() : session instanceof FavoritesSession ? ((FavoritesSession)session).getPage() : session instanceof CustomMenuSession ? ((CustomMenuSession)session).getPage() : 0;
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

   private void executeConfiguredBuy(Player player, ShopItem shopItem, String argument) {
      int amount = parseConfiguredAmount(argument, 1);
      if (shopItem.getType() == ShopItemType.ITEM) {
         this.plugin.getShopManager().handleItemBuy(player, shopItem, amount, true);
      } else if (shopItem.getType() == ShopItemType.COMMAND) {
         this.plugin.getShopManager().handleCommandBuy(player, shopItem, amount, true);
      } else if (amount == 1) {
         if (shopItem.getType() == ShopItemType.PERMISSION) {
            this.plugin.getShopManager().handlePermissionBuy(player, (ShopMenuSession)null, shopItem);
         } else if (shopItem.getType() == ShopItemType.ENCHANTMENT) {
            this.plugin.getShopManager().handleEnchantmentBuy(player, shopItem);
         }
      }
   }

   private void executeConfiguredSell(Player player, ShopItem shopItem, String argument) {
      int amount = parseConfiguredAmount(argument, 1);
      if (shopItem.getType() == ShopItemType.ITEM) {
         this.plugin.getShopManager().handleItemSell(player, shopItem, amount, true, true);
      }
   }

   private int parseConfiguredAmount(String argument, int fallback) {
      try {
         return Math.max(1, Integer.parseInt(argument.trim()));
      } catch (NumberFormatException ignored) {
         return fallback;
      }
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

   private ZMenuContext createRequirementContext(Player player, MenuSession session, ShopItem shopItem) {
      Map<String, String> placeholders = this.placeholderContextBuilder.createBase(player);
      placeholders.put("%player%", player == null ? "" : player.getName());
      return this.placeholderContextBuilder.createContext(player, session, session == null ? null : session.getShop(), shopItem, placeholders);
   }
}
