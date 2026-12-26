package net.zaminmc.zaminshop.libs.deluxemenus.action;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.gui.click.GuiClickAction;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService.ListKind;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService.PendingTrade;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.ChatUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

/**
 * Bridge between the embedded DeluxeMenus engine's {@code [zshop_*]} click actions
 * and ZaminShop's own commerce services. Every transaction delegates to the same
 * ShopManager calls ZaminShop's configured action handler used, so pricing,
 * permissions and transaction guards stay in ZaminShop and are never reimplemented
 * in menu configs. Menu state (category grids, list rows, pending amounts) is
 * exposed through {@link EngineMenuDataService} placeholders; this bridge only
 * mutates that state and dispatches ShopManager calls.
 */
public class ZShopCommerceActions {

    /**
     * Menu open actions are deferred by one tick so they never run inside the
     * inventory click event, mirroring ZaminShop's own click handling.
     */
    private static final long OPEN_DELAY_TICKS = 1L;

    private final ZaminShopPlugin host;
    private final ShopManager shopManager;

    public ZShopCommerceActions(@NotNull final ZaminShopPlugin host, @NotNull final ShopManager shopManager) {
        this.host = host;
        this.shopManager = shopManager;
    }

    // ------------------------------------------------------------------
    // Navigation
    // ------------------------------------------------------------------

    /**
     * {@code [zshop_open] <category>}: opens the category's engine menu. An empty
     * argument or {@code main}/{@code main-menu} opens the shop main menu instead.
     */
    public void openCategory(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        if (args.length == 0 || isMainMenuArgument(args[0])) {
            this.runOpenDelayed(player, () -> this.shopManager.openShopMain(player, false, null));
            return;
        }

        final String categoryId = args[0];
        final Shop shop = this.shopManager.resolveShop(categoryId);
        if (shop == null) {
            this.notifyInvalidShop(player, categoryId);
            return;
        }

        this.runOpenDelayed(player, () -> this.shopManager.openShopMenu(player, shop, 1, false));
    }

    /**
     * {@code [zshop_back]}: reopens the previous ZaminShop menu. The engine
     * tracks its own open menus; ZaminShop keeps the back chain per player and
     * falls back to the shop main menu when nothing is recorded.
     */
    public void openBack(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.shopManager.openPreviousMenu(player));
    }

    /**
     * {@code [zshop_category_page] <next|prev|first|last|N>}: reopens the
     * current category menu on another page through ShopManager so the open
     * checks (access, world block, deny-direct-access) always run.
     */
    public void openCategoryPage(final @NotNull Player player, @Nullable final String executable) {
        final PendingTrade pending = this.menuData() == null ? null : this.menuData().getPendingTrade(player);
        final String[] args = splitArguments(executable);
        if (args.length == 0) {
            return;
        }

        String shopId = pending != null ? pending.shop.getId() : this.contextValue(player, "current-shop-id");
        Shop shop = shopId == null || shopId.trim().isEmpty() ? null : this.shopManager.resolveShop(shopId);
        if (shop == null) {
            this.notifyInvalidShop(player, String.valueOf(shopId));
            return;
        }

        final int targetPage = this.resolveTargetPage(player, args[0], shop.getPages());
        if (targetPage <= 0) {
            return;
        }

        this.runOpenDelayed(player, () -> this.shopManager.openShopMenu(player, shop, targetPage, false));
    }

    private int resolveTargetPage(Player player, String token, int maxPage) {
        String normalized = token == null ? "" : token.trim().toLowerCase(Locale.ROOT);
        EngineMenuDataService menuData = this.menuData();
        String currentPageRaw = menuData == null ? null : menuData.replaceZshopTokens(player, "%zshop_page%");
        int currentPage = parsePage(currentPageRaw, 1);
        if ("next".equals(normalized)) {
            return currentPage + 1 > maxPage ? -1 : currentPage + 1;
        }
        if ("prev".equals(normalized) || "previous".equals(normalized)) {
            return currentPage - 1 < 1 ? -1 : currentPage - 1;
        }
        if ("first".equals(normalized)) {
            return 1;
        }
        if ("last".equals(normalized)) {
            return maxPage;
        }
        return parsePage(normalized, -1);
    }

    /**
     * {@code [zshop_favorites] [page] [sort]}: opens the engine favorites menu.
     */
    public void openFavorites(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        this.runOpenDelayed(player, () -> this.shopManager.openFavorites(player, args.length >= 2 ? args[1] : null, parsePage(args.length >= 1 ? args[0] : null, 1), false));
    }

    /** {@code [zshop_recent] [page] [sort]}: opens the engine recent menu. */
    public void openRecent(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        this.runOpenDelayed(player, () -> this.shopManager.openRecentTransactions(player, args.length >= 2 ? args[1] : null, parsePage(args.length >= 1 ? args[0] : null, 1), false));
    }

    /** {@code [zshop_search]}: opens ZaminShop's search input. */
    public void openSearch(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.shopManager.requestSearchInput(player, null, null));
    }

    /**
     * {@code [zshop_search_results] [page] [sort]}: re-opens the search results
     * menu for the last stored query.
     */
    public void openSearchResults(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        this.runOpenDelayed(player, () -> {
            EngineMenuDataService menuData = this.menuData();
            String query = this.contextValue(player, "query");
            if (menuData != null) {
                query = menuData.replaceZshopTokens(player, "%zshop_search_query%");
            }
            if (query == null || query.trim().isEmpty()) {
                this.shopManager.requestSearchInput(player, null, null);
                return;
            }
            this.shopManager.openSearchResults(player, query, args.length >= 2 ? args[1] : null, parsePage(args.length >= 1 ? args[0] : null, 1), false, null, null);
        });
    }

    /**
     * {@code [zshop_sort_next]} / {@code [zshop_sort_prev]} / {@code [zshop_sort_reset]}:
     * cycles the sort mode of the currently open list menu (favorites, recent
     * or search) and reopens it on the same page.
     */
    public void cycleSort(final @NotNull Player player, final int direction) {
        this.runOpenDelayed(player, () -> this.sortAndReopen(player, direction));
    }

    private void sortAndReopen(Player player, int direction) {
        EngineMenuDataService menuData = this.menuData();
        Menu open = Menu.getOpenMenu(player).orElse(null);
        if (menuData == null || open == null) {
            return;
        }

        ListKind kind = ListKind.byMenuId(open.options().name());
        if (kind == null) {
            return;
        }

        Map<String, String> snapshotValues = this.snapshotView(player, kind);
        if (snapshotValues == null) {
            return;
        }

        String sort = snapshotValues.get("sort");
        String current = direction == 0 ? kind.defaultSort
            : EngineMenuDataService.cycleSortMode(kind, sort == null || sort.isEmpty() ? kind.defaultSort : sort, direction);
        int page = parsePage(snapshotValues.get("page"), 1);
        this.shopManager.openListMenu(player, kind, page, current);
    }

    private Map<String, String> snapshotView(Player player, ListKind kind) {
        EngineMenuDataService menuData = this.menuData();
        if (menuData == null) {
            return null;
        }

        String family = EngineMenuDataService.familyToken(kind);
        String page = menuData.replaceZshopTokens(player, "%zshop_" + family + "_page%");
        String sort = menuData.replaceZshopTokens(player, "%zshop_" + family + "_sort%");
        if (page == null || page.trim().isEmpty()) {
            return null;
        }

        Map<String, String> values = new java.util.LinkedHashMap<String, String>();
        values.put("page", page);
        values.put("sort", sort == null || "null".equals(sort) ? "" : sort);
        return values;
    }

    // ------------------------------------------------------------------
    // Transactions (same ShopManager calls as the configured [buy]/[sell] actions)
    // ------------------------------------------------------------------

    /**
     * {@code [zshop_buy] <category> <itemId> [amount]}: executes the buy
     * transaction exactly like ZaminShop's configured {@code [buy]} action.
     * An omitted or invalid amount defaults to 1.
     */
    public void buy(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        final ShopItem item = resolveArguments(player, args);
        if (item == null) {
            return;
        }

        final int amount = args.length >= 3 ? parseAmountOrOne(args[2]) : 1;
        this.executeBuy(player, item, amount);
        this.refreshAfterTransaction(player);
    }

    /**
     * {@code [zshop_sell] <category> <itemId> [amount]}: executes the sell
     * transaction exactly like ZaminShop's configured {@code [sell]} action.
     */
    public void sell(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        final ShopItem item = resolveArguments(player, args);
        if (item == null) {
            return;
        }

        final int amount = args.length >= 3 ? parseAmountOrOne(args[2]) : 1;
        if (item.getType() != ShopItemType.ITEM) {
            this.debug("Sell action ignored for item '" + item.getId() + "': only regular items can be sold.");
            return;
        }

        final boolean notifyFailure = shouldNotifyFailure();
        final ShopTransactionResult result = this.shopManager.handleItemSell(player, item, amount, true, notifyFailure, true);
        this.debugTransactionResult("sell", result);
        this.refreshAfterTransaction(player);
    }

    /**
     * {@code [zshop_sellall] [category] [itemId]}: without arguments opens
     * ZaminShop's sell-all GUI; with arguments sells every matching item of the
     * given category item through ZaminShop's sell-all flow.
     */
    public void sellAll(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        if (args.length == 0) {
            if (this.host.getSellGuiManager() == null) {
                this.debug("Sell-all action ignored: the sell GUI is unavailable.");
                return;
            }
            this.runOpenDelayed(player, () -> this.host.getSellGuiManager().open(player));
            return;
        }

        if (args.length < 2) {
            this.debug("Invalid [zshop_sellall] action: expected '[zshop_sellall]' or '[zshop_sellall] <category> <itemId>'.");
            return;
        }

        final Shop shop = this.shopManager.resolveShop(args[0]);
        if (shop == null) {
            this.notifyInvalidShop(player, args[0]);
            return;
        }

        final ShopItem item = shop.getShopItem(args[1]);
        if (item == null) {
            this.notifyInvalidItem(player, shop, args[1]);
            return;
        }

        if (item.getType() != ShopItemType.ITEM) {
            this.debug("Sell-all action ignored for item '" + item.getId() + "': only regular items can be sold.");
            return;
        }

        final boolean notifyFailure = shouldNotifyFailure();
        final ShopTransactionResult result = this.shopManager.handleItemSellAll(player, item, true, notifyFailure);
        this.debugTransactionResult("sell-all", result);
        this.refreshAfterTransaction(player);
    }

    // ------------------------------------------------------------------
    // Category slot clicks (mirrors the gui-settings click defaults)
    // ------------------------------------------------------------------

    /**
     * {@code [zshop_slot]}-family actions: resolves the shop item rendered in
     * slot N of the player's current category page and applies the gui-settings
     * default click for the matching click type ({@code left}, {@code right},
     * {@code shift_left}, {@code shift_right}, {@code middle}).
     */
    public void slotClick(final @NotNull Player player, final @Nullable String clickName, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        if (args.length < 1) {
            this.debug("Invalid [zshop_slot] action: expected '[zshop_slot] <slot>'.");
            return;
        }

        int slot;
        try {
            slot = Integer.parseInt(args[0].trim());
        } catch (NumberFormatException exception) {
            this.debug("Invalid [zshop_slot] action slot '" + args[0] + "'.");
            return;
        }

        ShopItem item = this.resolveSlotItem(player, slot);
        if (item == null) {
            return;
        }

        GuiClickAction action = this.resolveClickDefault(clickName);
        this.runOpenDelayed(player, () -> this.dispatchClickAction(player, item, action, 1));
    }

    private ShopItem resolveSlotItem(Player player, int slot) {
        EngineMenuDataService menuData = this.menuData();
        if (menuData == null || player == null || !this.shopManager.areShopsLoaded()) {
            return null;
        }

        String shopId = menuData.replaceZshopTokens(player, "%zshop_shop_id%");
        if (shopId == null || shopId.trim().isEmpty()) {
            return null;
        }

        Shop shop = this.shopManager.resolveShop(shopId);
        if (shop == null) {
            this.notifyInvalidShop(player, shopId);
            return null;
        }

        String pageRaw = menuData.replaceZshopTokens(player, "%zshop_page%");
        int page = parsePage(pageRaw, 1);
        for (ShopItem item : shop.getShopItems()) {
            if (item.getPage() == page && item.getSlot() == slot) {
                return item;
            }
        }

        return null;
    }

    private GuiClickAction resolveClickDefault(String clickName) {
        String normalized = clickName == null ? "left" : clickName.trim().toLowerCase(Locale.ROOT);
        org.bukkit.event.inventory.ClickType clickType;
        if ("right".equals(normalized)) {
            clickType = org.bukkit.event.inventory.ClickType.RIGHT;
        } else if ("shift_left".equals(normalized)) {
            clickType = org.bukkit.event.inventory.ClickType.SHIFT_LEFT;
        } else if ("shift_right".equals(normalized)) {
            clickType = org.bukkit.event.inventory.ClickType.SHIFT_RIGHT;
        } else if ("middle".equals(normalized)) {
            clickType = org.bukkit.event.inventory.ClickType.MIDDLE;
        } else {
            clickType = org.bukkit.event.inventory.ClickType.LEFT;
        }

        GuiClickAction action = Settings.clickActions == null ? null : Settings.clickActions.getGuiClickAction(clickType);
        return action == null ? GuiClickAction.NONE : action;
    }

    private void dispatchClickAction(Player player, ShopItem item, GuiClickAction action, int amount) {
        if (action == null || action == GuiClickAction.NONE) {
            return;
        }

        this.playSelectSound(player);

        if (action == GuiClickAction.BUY) {
            this.openBuySelector(player, item, amount);
        } else if (action == GuiClickAction.SELL && item.getType() == ShopItemType.ITEM) {
            this.openSellSelector(player, item, amount);
        } else if (action == GuiClickAction.BUY_ONE) {
            if (item.getType() == ShopItemType.ITEM || item.getType() == ShopItemType.COMMAND) {
                this.executeBuy(player, item, Math.max(1, amount));
                this.refreshAfterTransaction(player);
            }
        } else if (action == GuiClickAction.SELL_ALL && item.getType() == ShopItemType.ITEM) {
            if (!Settings.enableSellAll) {
                return;
            }
            final boolean notifyFailure = shouldNotifyFailure();
            ShopTransactionResult result = this.shopManager.handleItemSellAll(player, item, true, notifyFailure);
            this.debugTransactionResult("sell-all", result);
            this.refreshAfterTransaction(player);
        } else if (action == GuiClickAction.FAVORITE) {
            this.toggleFavorite(player, item);
            this.refreshAfterTransaction(player);
        }
    }

    private void playSelectSound(Player player) {
        if (this.host.getSoundManager() != null) {
            this.host.getSoundManager().playSound(player, net.zaminmc.zaminshop.service.sound.SoundAction.SHOP_SELECT_ITEM);
        }
    }

    // ------------------------------------------------------------------
    // Favorites toggle
    // ------------------------------------------------------------------

    /**
     * {@code [zshop_favorite_toggle] <category> <itemId>}: toggles the item in
     * the player's favorites (adds when missing, removes when present).
     */
    public void toggleFavoriteAction(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        final ShopItem item = resolveArguments(player, args);
        if (item == null) {
            return;
        }

        this.runOpenDelayed(player, () -> {
            this.toggleFavorite(player, item);
            this.refreshAfterTransaction(player);
        });
    }

    private void toggleFavorite(Player player, ShopItem item) {
        if (this.host.getFavoriteService() == null) {
            return;
        }

        this.host.getFavoriteService().toggle(player, item);
    }

    // ------------------------------------------------------------------
    // Amount selector (engine menu + pending trade state)
    // ------------------------------------------------------------------

    /**
     * {@code [zshop_amount_selector] <buy|sell> <category> <itemId> [amount]}:
     * registers the pending trade and opens the engine amount-selector menu.
     * Bulk stacks menus are opened by {@link #bulkBuyMenu}/{@link #bulkSellMenu}
     * through the {@code [zshop_bulk_buy_menu]} / {@code [zshop_bulk_sell_menu]}
     * actions configured in the amount selector menu.
     */
    public void openAmountSelector(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        if (args.length < 3) {
            this.debug("Invalid [zshop_amount_selector] action: expected '[zshop_amount_selector] <buy|sell> <category> <itemId>'.");
            return;
        }

        final ShopManager.ShopAction action = parseSelectorAction(args[0]);
        if (action == null) {
            this.debug("Invalid [zshop_amount_selector] mode '" + args[0] + "': expected 'buy' or 'sell'.");
            return;
        }

        final Shop shop = this.shopManager.resolveShop(args[1]);
        if (shop == null) {
            this.notifyInvalidShop(player, args[1]);
            return;
        }

        final ShopItem item = shop.getShopItem(args[2]);
        if (item == null) {
            this.notifyInvalidItem(player, shop, args[2]);
            return;
        }

        this.runOpenDelayed(player, () -> this.shopManager.openAmountSelectorMenu(player, shop, item, action, Math.max(1, args.length >= 4 ? parseAmountOrOne(args[3]) : 1)));
    }

    /**
     * {@code [zshop_amount] <set|add|remove|max> [n]}: mutates the pending
     * amount. The config chains {@code [refresh]} to re-render the selector.
     */
    public void mutateAmount(final @NotNull Player player, @Nullable final String executable) {
        final String[] args = splitArguments(executable);
        if (args.length < 1) {
            this.debug("Invalid [zshop_amount] action: expected '[zshop_amount] <set|add|remove|max> [n]'.");
            return;
        }

        EngineMenuDataService menuData = this.menuData();
        if (menuData == null || menuData.getPendingTrade(player) == null) {
            return;
        }

        int value = args.length >= 2 ? parseAmountOrOne(args[1]) : 1;
        menuData.mutatePendingAmount(player, args[0], value);
    }

    /** {@code [zshop_amount_input]}: opens the typed amount input (sign or chat). */
    public void requestAmountInput(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> {
            if (this.host.getMenuInputService() == null) {
                return;
            }
            this.host.getMenuInputService().requestEngineAmountInput(player, null);
        });
    }

    /** {@code [zshop_amount_buy]}: buys the pending item at the pending amount. */
    public void confirmPendingBuy(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.confirmPending(player, ShopManager.ShopAction.BUY));
    }

    /** {@code [zshop_amount_sell]}: sells the pending item at the pending amount. */
    public void confirmPendingSell(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.confirmPending(player, ShopManager.ShopAction.SELL));
    }

    /**
     * {@code [zshop_confirm_buy]} / {@code [zshop_confirm_sell]}: confirms the
     * purchase-confirmation menu (same transaction as the amount selector).
     */
    public void confirmPending(final @NotNull Player player, final ShopManager.ShopAction action) {
        EngineMenuDataService menuData = this.menuData();
        PendingTrade trade = menuData == null ? null : menuData.getPendingTrade(player);
        if (trade == null) {
            return;
        }

        ShopItem item = trade.item;
        int amount = trade.amount;
        if (action == ShopManager.ShopAction.SELL) {
            if (item.getType() != ShopItemType.ITEM) {
                this.debug("Sell action ignored for item '" + item.getId() + "': only regular items can be sold.");
                return;
            }
            // The confirm-sells preference routes the sale through the shared
            // confirmation menu first; inside that menu it executes directly.
            if (!this.isPurchaseConfirmationOpen(player) && this.shouldRequireSellConfirmation(player, item)) {
                this.runOpenDelayed(player, () -> {
                    PlayerData playerData = this.loadedPlayerData(player);
                    if (playerData != null) {
                        this.shopManager.openPurchaseConfirmation(player, playerData, item, amount, ShopManager.ShopAction.SELL, ShopManager.AMOUNT_SELECTOR_MENU_ID);
                    }
                });
                return;
            }
            final boolean notifyFailure = shouldNotifyFailure();
            ShopTransactionResult result = this.shopManager.handleItemSell(player, item, amount, true, notifyFailure, true);
            this.debugTransactionResult("sell", result);
        } else {
            this.executeBuy(player, item, amount);
        }

        this.finishPending(player);
    }

    private boolean isPurchaseConfirmationOpen(Player player) {
        Menu open = Menu.getOpenMenu(player).orElse(null);
        return open != null && "purchase-confirmation".equalsIgnoreCase(open.options().name());
    }

    /** {@code [zshop_amount_sellall]}: sells every matching item of the pending item. */
    public void sellPendingAll(final @NotNull Player player) {
        EngineMenuDataService menuData = this.menuData();
        PendingTrade trade = menuData == null ? null : menuData.getPendingTrade(player);
        if (trade == null || trade.item.getType() != ShopItemType.ITEM) {
            return;
        }

        final boolean notifyFailure = shouldNotifyFailure();
        ShopTransactionResult result = this.shopManager.handleItemSellAll(player, trade.item, true, notifyFailure);
        this.debugTransactionResult("sell-all", result);
        this.refreshAfterTransaction(player);
    }

    /**
     * {@code [zshop_bulk_buy] <stacks>} / {@code [zshop_bulk_sell] <stacks>}:
     * buys/sells whole stacks of the pending item.
     */
    public void bulkPending(final @NotNull Player player, @Nullable final String executable, final boolean buy) {
        final String[] args = splitArguments(executable);
        if (args.length < 1) {
            this.debug("Invalid [zshop_bulk] action: expected stacks amount.");
            return;
        }

        EngineMenuDataService menuData = this.menuData();
        PendingTrade trade = menuData == null ? null : menuData.getPendingTrade(player);
        if (trade == null) {
            return;
        }

        int stacks;
        try {
            stacks = Math.max(1, Integer.parseInt(args[0].trim()));
        } catch (NumberFormatException exception) {
            this.debug("Invalid [zshop_bulk] stacks value '" + args[0] + "'.");
            return;
        }

        int amount = stacks * Math.max(1, trade.item.getMaxStackSize());
        ShopItem item = trade.item;
        if (buy) {
            this.executeBuy(player, item, amount);
        } else {
            if (item.getType() != ShopItemType.ITEM) {
                this.debug("Sell action ignored for item '" + item.getId() + "': only regular items can be sold.");
                return;
            }
            final boolean notifyFailure = shouldNotifyFailure();
            ShopTransactionResult result = this.shopManager.handleItemSell(player, item, amount, true, notifyFailure, true);
            this.debugTransactionResult("bulk-sell", result);
        }
        this.finishPending(player);
    }

    /**
     * {@code [zshop_bulk_buy_menu]} / {@code [zshop_bulk_sell_menu]}: opens the
     * engine bulk stacks menu for the pending item.
     */
    public void openBulkMenu(final @NotNull Player player, final boolean buy) {
        this.runOpenDelayed(player, () -> this.shopManager.openBulkMenu(player, buy));
    }

    /** {@code [zshop_cancel_pending]}: drops the pending trade and returns to the shop. */
    public void cancelPending(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> {
            EngineMenuDataService menuData = this.menuData();
            PendingTrade trade = menuData == null ? null : menuData.clearPendingTrade(player);
            if (menuData != null) {
                menuData.clearPendingContext(player);
            }
            if (trade != null && trade.returnCategoryId != null && !trade.returnCategoryId.trim().isEmpty()) {
                Shop shop = this.shopManager.resolveShop(trade.returnCategoryId);
                if (shop != null) {
                    this.shopManager.openShopMenu(player, shop, Math.max(1, trade.returnPage), false);
                    return;
                }
            }
            this.shopManager.openShopMain(player, false, null);
        });
    }

    /**
     * After a pending trade completed: return to the source category page when
     * the return-to-shop preference allows it, otherwise close the menu.
     */
    private void finishPending(Player player) {
        boolean returnToShop = Settings.returnToShop && this.resolvePreference(player, "return-to-shop");
        this.shopManager.finishPendingTrade(player, returnToShop);
    }

    private boolean resolvePreference(Player player, String key) {
        if (this.host.getPlayerManager() == null || !this.host.getPlayerManager().isPlayerLoaded(player) || this.host.getPlaceholderContextService() == null) {
            return true;
        }

        String mode = this.host.getPlaceholderContextService().getValue(player, key);
        return !"false".equalsIgnoreCase(mode);
    }

    private void openBuySelector(Player player, ShopItem item, int amount) {
        Shop shop = item.getShop();
        if (shop == null) {
            return;
        }

        if (this.shopManager.notifyOverwatcherBlockedItem(player, item, ShopManager.ShopAction.BUY)) {
            return;
        }

        int safeAmount = Math.max(1, amount);
        // Purchase confirmation preference routes buys through the confirmation
        // menu before any selector or direct transaction (pre-cutover behavior).
        if (this.shouldRequirePurchaseConfirmation(player, item) && (item.getType() == ShopItemType.ITEM || item.getType() == ShopItemType.COMMAND)) {
            this.runOpenDelayed(player, () -> {
                PlayerData playerData = this.loadedPlayerData(player);
                if (playerData != null) {
                    this.shopManager.openPurchaseConfirmation(player, playerData, item, safeAmount, ShopManager.ShopAction.BUY, ShopManager.AMOUNT_SELECTOR_MENU_ID);
                }
            });
            return;
        }

        if (Settings.enableBuyGUI && item.isEnableBuyGUI()) {
            this.shopManager.openAmountSelectorMenu(player, shop, item, ShopManager.ShopAction.BUY, safeAmount);
            return;
        }

        this.executeBuy(player, item, safeAmount);
        this.refreshAfterTransaction(player);
    }

    private boolean shouldRequirePurchaseConfirmation(Player player, ShopItem item) {
        PlayerData playerData = this.loadedPlayerData(player);
        return playerData != null && playerData.getPreferences() != null && playerData.getPreferences().isConfirmPurchases();
    }

    private boolean shouldRequireSellConfirmation(Player player, ShopItem item) {
        PlayerData playerData = this.loadedPlayerData(player);
        return playerData != null && playerData.getPreferences() != null && playerData.getPreferences().isConfirmSells();
    }

    private void openSellSelector(Player player, ShopItem item, int amount) {
        Shop shop = item.getShop();
        if (shop == null) {
            return;
        }

        if (this.shopManager.notifyOverwatcherBlockedItem(player, item, ShopManager.ShopAction.SELL)) {
            return;
        }

        if (Settings.enableSellGUI && item.isEnableSellGUI()) {
            this.shopManager.openAmountSelectorMenu(player, shop, item, ShopManager.ShopAction.SELL, Math.max(1, amount));
            return;
        }

        final boolean notifyFailure = shouldNotifyFailure();
        ShopTransactionResult result = this.shopManager.handleItemSell(player, item, Math.max(1, amount), true, notifyFailure, true);
        this.debugTransactionResult("sell", result);
        this.refreshAfterTransaction(player);
    }

    // ------------------------------------------------------------------
    // Refresh support
    // ------------------------------------------------------------------

    /**
     * Recomputes the engine menu snapshot of whatever menu the player has open
     * so a following {@code [refresh]} renders the new state.
     */
    public void refreshAfterTransaction(Player player) {
        EngineMenuDataService menuData = this.menuData();
        if (menuData != null) {
            menuData.refreshOpenMenu(player);
        }
    }

    // ------------------------------------------------------------------
    // Argument parsing (pure logic; covered by unit tests)
    // ------------------------------------------------------------------

    /**
     * Splits an action executable into its whitespace-separated arguments.
     *
     * @return the arguments; never null, empty when the executable is blank
     */
    static String[] splitArguments(@Nullable final String executable) {
        if (executable == null) {
            return new String[0];
        }

        final String trimmed = executable.trim();
        if (trimmed.isEmpty()) {
            return new String[0];
        }

        return trimmed.split("\\s+");
    }

    /**
     * @return true when the argument selects the shop main menu (empty, "main" or "main-menu")
     */
    static boolean isMainMenuArgument(@Nullable final String argument) {
        if (argument == null) {
            return true;
        }

        final String normalized = argument.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() || "main".equals(normalized) || "main-menu".equals(normalized);
    }

    /**
     * Parses an optional trailing amount.
     *
     * @return the parsed amount, or 1 when the token is missing/invalid
     */
    static int parseAmountOrOne(@Nullable final String token) {
        if (token == null) {
            return 1;
        }

        try {
            return Math.max(1, Integer.parseInt(token.trim()));
        } catch (final NumberFormatException exception) {
            return 1;
        }
    }

    /**
     * Parses a page number token.
     *
     * @return the parsed page, or the fallback when the token is missing/invalid
     */
    static int parsePage(@Nullable final String token, final int fallback) {
        if (token == null || token.trim().isEmpty()) {
            return fallback;
        }

        try {
            return Math.max(1, Integer.parseInt(token.trim()));
        } catch (final NumberFormatException exception) {
            return fallback;
        }
    }

    /**
     * Parses the {@code buy|sell} selector mode.
     *
     * @return the shop action, or null when the mode is neither
     */
    static ShopManager.ShopAction parseSelectorAction(@Nullable final String token) {
        if (token == null) {
            return null;
        }

        final String normalized = token.trim().toLowerCase(Locale.ROOT);
        if ("buy".equals(normalized)) {
            return ShopManager.ShopAction.BUY;
        }
        if ("sell".equals(normalized)) {
            return ShopManager.ShopAction.SELL;
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    @Nullable
    private ShopItem resolveArguments(final @NotNull Player player, final @NotNull String[] args) {
        if (args.length < 2) {
            this.debug("Invalid commerce action: expected '<category> <itemId> [amount]'.");
            return null;
        }

        final Shop shop = this.shopManager.resolveShop(args[0]);
        if (shop == null) {
            this.notifyInvalidShop(player, args[0]);
            return null;
        }

        final ShopItem item = shop.getShopItem(args[1]);
        if (item == null) {
            this.notifyInvalidItem(player, shop, args[1]);
            return null;
        }

        return item;
    }

    /**
     * Runs the buy transaction through the same ShopManager calls ZaminShop's own
     * configured {@code [buy]} action uses, including per-type dispatch.
     */
    private void executeBuy(final @NotNull Player player, final @NotNull ShopItem item, final int amount) {
        final boolean notifyFailure = shouldNotifyFailure();
        ShopTransactionResult result = null;
        if (item.getType() == ShopItemType.ITEM) {
            result = this.shopManager.handleItemBuy(player, item, amount, true, notifyFailure);
        } else if (item.getType() == ShopItemType.COMMAND) {
            result = this.shopManager.handleCommandBuy(player, item, amount, true, notifyFailure);
        } else if (amount == 1) {
            if (item.getType() == ShopItemType.PERMISSION) {
                result = this.shopManager.handlePermissionBuy(player, item);
            } else if (item.getType() == ShopItemType.ENCHANTMENT) {
                result = this.shopManager.handleEnchantmentBuy(player, item);
            }
        }

        this.debugTransactionResult("buy", result);
    }

    @Nullable
    private PlayerData loadedPlayerData(final @NotNull Player player) {
        if (this.host.getPlayerManager() == null || !this.host.getPlayerManager().isPlayerLoaded(player)) {
            return null;
        }

        try {
            return this.host.getPlayerManager().getPlayerData(player);
        } catch (final PlayerDataNotLoadedException ignored) {
            return null;
        }
    }

    @Nullable
    private EngineMenuDataService menuData() {
        return this.host.getEngineMenuDataService();
    }

    @Nullable
    private String contextValue(Player player, String key) {
        if (this.host.getPlaceholderContextService() == null) {
            return null;
        }

        return this.host.getPlaceholderContextService().getValue(player, key);
    }

    private void runOpenDelayed(final @NotNull Player player, final @NotNull Runnable open) {
        ZaminShopPlugin.scheduler().runAtEntityLater(player, open, OPEN_DELAY_TICKS);
    }

    private static boolean shouldNotifyFailure() {
        return Settings.transactionFailureFeedback == null || Settings.transactionFailureFeedback.shouldSendMessage();
    }

    private void notifyInvalidShop(final @NotNull Player player, final @NotNull String categoryId) {
        if (this.host.getNotificationService() == null) {
            // Notification service unavailable (tests / very early startup): plain text fallback.
            player.sendMessage("No shop exists with ID " + categoryId + ".");
            return;
        }
        this.host.getNotificationService().send(player, net.zaminmc.zaminshop.service.notification.NotificationKey.INVALID_SHOP,
                Lang.MSG_INVALIDSHOP.toMsg().replace("%shop%", categoryId));
    }

    private void notifyInvalidItem(final @NotNull Player player, final @NotNull Shop shop, final @NotNull String itemId) {
        if (this.host.getNotificationService() == null) {
            player.sendMessage("Shop " + shop.getId() + " does not contain item " + itemId + ".");
            return;
        }
        this.host.getNotificationService().send(player, net.zaminmc.zaminshop.service.notification.NotificationKey.INVALID_SHOP,
                Lang.MSG_INVALIDITEM.toMsg().replace("%shop%", shop.getId()).replace("%item%", itemId));
    }

    private void debugTransactionResult(final @NotNull String kind, final @Nullable ShopTransactionResult result) {
        if (result == null) {
            return;
        }
        this.debug(kind + " transaction through menu action finished with " + result.getResult());
    }

    private void debug(final @NotNull String message) {
        this.host.getLogger().info("[DeluxeMenusEngine] " + message);
    }
}
