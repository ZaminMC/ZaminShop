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
import net.zaminmc.zaminshop.gui.menu.AmountSelectorMenu;
import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import net.zaminmc.zaminshop.gui.menu.FavoritesSession;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.RecentTransactionsSession;
import net.zaminmc.zaminshop.gui.menu.SearchResultsSession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Bridge between the embedded DeluxeMenus engine's {@code [zshop_*]} click actions
 * and ZaminShop's own commerce services. Every action delegates to the same
 * ShopManager calls ZaminShop's configured-menu action handler uses, so pricing,
 * permissions and transaction guards stay in ZaminShop and are never reimplemented
 * here. The {@link ShopManager} is constructor-injected (taken from the host
 * plugin by {@code DeluxeMenusEngine#getZShopCommerce()}) so tests can supply a
 * mock.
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
    // Action entry points (called from ClickActionTask)
    // ------------------------------------------------------------------

    /**
     * {@code [zshop_open] <category>}: opens the category menu. An empty argument
     * or {@code main}/{@code main-menu} opens the shop main menu instead.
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
            // The engine menu's action configured a category that does not exist;
            // notify with ZaminShop's invalid-shop message without opening a menu.
            this.notifyInvalidShop(player, categoryId);
            return;
        }

        this.runOpenDelayed(player, () -> this.shopManager.openShopMenu(player, shop, 1, false, (MenuSession) null));
    }

    /**
     * {@code [zshop_back]}: reopens the previous ZaminShop menu through the host's
     * session manager. Because the ZaminShop session was closed when the engine
     * menu opened, the recorded session is usually gone; in that case the shop
     * main menu is used as the fallback back target.
     */
    public void openBack(final @NotNull Player player) {
        final PlayerData playerData = this.loadedPlayerData(player);
        final MenuSession previous = playerData != null && playerData.hasOpenMenu() ? playerData.getOpenMenu() : null;
        if (previous == null) {
            this.runOpenDelayed(player, () -> this.shopManager.openShopDirectory(player));
            return;
        }

        this.runOpenDelayed(player, () -> this.reopenRuntimeSession(player, playerData, previous));
    }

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
    }

    /**
     * {@code [zshop_amount_selector] <buy|sell> <category> <itemId>}: opens
     * ZaminShop's amount selector menu for the item, the same menu ZaminShop
     * opens when a shop item with an amount selector GUI is clicked.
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

        final PlayerData playerData = this.loadedPlayerData(player);
        if (playerData == null) {
            this.debug("Amount selector action ignored: player data is not loaded.");
            return;
        }

        final ItemStack preview = item.getItem() == null ? new ItemStack(Material.STONE) : item.getItem().clone();
        final AmountSelectorMenu amountMenu = new AmountSelectorMenu(
                player,
                playerData,
                MenuSession.MenuType.AMOUNT_SELECTION,
                shop,
                action,
                item,
                preview,
                this.shopManager.getAmountSelectorSettings(shop)
        );
        InventoryUtils.openInventory(player, playerData, amountMenu.getInventory(), amountMenu);
    }

    /** {@code [zshop_favorites]}: opens ZaminShop's favorites menu. */
    public void openFavorites(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.shopManager.openFavorites(player));
    }

    /** {@code [zshop_recent]}: opens ZaminShop's recent transactions menu. */
    public void openRecent(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.shopManager.openRecentTransactions(player));
    }

    /** {@code [zshop_search]}: opens ZaminShop's search input. */
    public void openSearch(final @NotNull Player player) {
        this.runOpenDelayed(player, () -> this.shopManager.requestSearchInput(player, null, null));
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
                result = this.shopManager.handlePermissionBuy(player, (ShopMenuSession) null, item);
            } else if (item.getType() == ShopItemType.ENCHANTMENT) {
                result = this.shopManager.handleEnchantmentBuy(player, item);
            }
        }

        this.debugTransactionResult("buy", result);
    }

    /**
     * Reopens a previous ZaminShop runtime session, mirroring the back-navigation
     * ZaminShop's configured action handler performs for its own menus. Sessions
     * that cannot be reopened fall back to the shop main menu.
     */
    private void reopenRuntimeSession(final @NotNull Player player, final @NotNull PlayerData playerData, final @NotNull MenuSession previous) {
        if (previous instanceof ShopMenuSession) {
            final ShopMenuSession shopSession = (ShopMenuSession) previous;
            this.shopManager.openShopMenu(player, shopSession.getShop(), shopSession.getCurrentPage(), false, shopSession);
            return;
        }

        if (previous instanceof SearchResultsSession) {
            final SearchResultsSession searchSession = (SearchResultsSession) previous;
            this.shopManager.openSearchResults(player, searchSession.getQuery(), searchSession.getSortMode(), searchSession.getPage(), searchSession.isCompactMode(), searchSession.getPreviousMenuId(), searchSession.getScopeShopId());
            return;
        }

        if (previous instanceof FavoritesSession) {
            final FavoritesSession favoritesSession = (FavoritesSession) previous;
            this.shopManager.openFavorites(player, favoritesSession.getSortMode(), favoritesSession.getPage(), favoritesSession.isCompactMode());
            return;
        }

        if (previous instanceof RecentTransactionsSession) {
            final RecentTransactionsSession recentSession = (RecentTransactionsSession) previous;
            this.shopManager.openRecentTransactions(player, recentSession.getSortMode(), recentSession.getPage(), recentSession.isCompactMode());
            return;
        }

        if (previous instanceof CustomMenuSession) {
            final CustomMenuSession customSession = (CustomMenuSession) previous;
            this.shopManager.openConfiguredMenu(player, customSession.getMenuId(), customSession.getPreviousMenuId(), customSession);
            return;
        }

        this.shopManager.openShopDirectory(player);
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
