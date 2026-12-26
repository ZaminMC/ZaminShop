package net.zaminmc.zaminshop.service.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCategoryDefinition;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.favorite.FavoriteEntry;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderContextService;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Builds the per-player data snapshots the embedded DeluxeMenus engine menus are
 * rendered from.
 *
 * <p>Dynamic ZaminShop menus are fixed-grid engine configs driven by indexed
 * placeholders. This service computes every {@code %zshop_*%} value for the
 * menu the player is about to see (category grids, category item slot snapshots,
 * favorite/recent/search rows, pending amount context) and keeps the snapshot
 * per player until the next menu of that kind is prepared. Configs only ever
 * read placeholders; no pricing or limit logic lives in menu files.</p>
 *
 * <p>Placeholder families (all lowercase, resolved by
 * {@link EngineMenuPlaceholderResolver}):</p>
 * <ul>
 *   <li>{@code zshop_category_N_*} - main menu category grid rows (N = 1..45)</li>
 *   <li>{@code zshop_slot_S_*} - category menu item snapshot for slot S (0..53)</li>
 *   <li>{@code zshop_favorite_N_*} - favorites rows (N = 1..21)</li>
 *   <li>{@code zshop_recent_N_*} - recent transaction rows (N = 1..27)</li>
 *   <li>{@code zshop_search_N_*} - search result rows (N = 1..27)</li>
 *   <li>{@code zshop_<family>_*} - page/sort/count scalars per family</li>
 * </ul>
 */
public class EngineMenuDataService {

    /** Grid row count of the main menu category grid (matches the shipped config). */
    public static final int CATEGORY_GRID_SIZE = 21;
    /** Row count of the favorites grid (matches the shipped config). */
    public static final int FAVORITES_GRID_SIZE = 21;
    /** Row count of the recent transactions and search result grids. */
    public static final int LIST_GRID_SIZE = 27;
    /**
     * Legacy constant: the old indexed {@code zshop_slot_S_lore_N} placeholders
     * were replaced by the joined {@code zshop_slot_S_lore} value (engine lore
     * entries split on newlines), which renders without empty filler lines.
     */
    public static final int SLOT_LORE_LINES = 12;

    /** Regex for {@code %zshop_<token>%} placeholders. */
    private static final Pattern ZSHOP_TOKEN = Pattern.compile("%zshop_([a-zA-Z0-9_]+)%");
    private static final String TRUE = "true";
    private static final String FALSE = "false";

    private final ZaminShopPlugin plugin;
    private final Map<UUID, Map<String, String>> snapshots = new ConcurrentHashMap<UUID, Map<String, String>>();

    /** Pending amount-selector / confirmation trade state of a player. */
    public static final class PendingTrade {
        public final Shop shop;
        public final ShopItem item;
        public final ShopManager.ShopAction action;
        public int amount;
        public final String returnCategoryId;
        public final int returnPage;

        PendingTrade(Shop shop, ShopItem item, ShopManager.ShopAction action, int amount, String returnCategoryId, int returnPage) {
            this.shop = shop;
            this.item = item;
            this.action = action;
            this.amount = amount;
            this.returnCategoryId = returnCategoryId;
            this.returnPage = returnPage;
        }
    }

    private final Map<UUID, PendingTrade> pendingTrades = new ConcurrentHashMap<UUID, PendingTrade>();

    public EngineMenuDataService(ZaminShopPlugin plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Snapshot access
    // ------------------------------------------------------------------

    private Map<String, String> snapshot(UUID playerId) {
        Map<String, String> snapshot = this.snapshots.get(playerId);
        return snapshot == null ? Collections.<String, String>emptyMap() : snapshot;
    }

    /**
     * Resolves a {@code zshop_} token against the player's snapshot.
     *
     * @return the value, or {@code null} when the token is not a {@code zshop_}
     *         token; unknown zshop tokens resolve to the empty string so
     *         view requirements and click arguments degrade safely
     */
    public String resolveToken(Player player, String token) {
        if (token == null) {
            return null;
        }

        String normalized = token.trim().toLowerCase(Locale.ROOT);
        if (!normalized.startsWith("zshop_")) {
            return null;
        }

        return String.valueOf(this.snapshot(player.getUniqueId()).get(normalized));
    }

    /**
     * Replaces every {@code %zshop_*%} token in the text from the player's
     * snapshot. All other placeholders are left for the caller's pipeline.
     */
    public String replaceZshopTokens(Player player, String input) {
        if (input == null || input.indexOf('%') == -1) {
            return input;
        }

        Map<String, String> snapshot = this.snapshot(player.getUniqueId());
        if (snapshot.isEmpty()) {
            // Still blank out zshop tokens so stale configs never leak raw
            // placeholder text into rendered items.
            Matcher matcher = ZSHOP_TOKEN.matcher(input);
            if (!matcher.find()) {
                return input;
            }
            return matcher.replaceAll("");
        }

        Matcher matcher = ZSHOP_TOKEN.matcher(input);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1).trim().toLowerCase(Locale.ROOT);
            String value = snapshot.get(key);
            matcher.appendReplacement(output, Matcher.quoteReplacement(value == null ? "" : value));
        }
        matcher.appendTail(output);
        return output.toString();
    }

    public PendingTrade getPendingTrade(Player player) {
        return player == null ? null : this.pendingTrades.get(player.getUniqueId());
    }

    public PendingTrade clearPendingTrade(Player player) {
        return player == null ? null : this.pendingTrades.remove(player.getUniqueId());
    }

    /**
     * Drops every pending trade and per-player snapshot. Called on full reload
     * and shutdown: the catalog was replaced (or the plugin stopped), so a
     * pending trade would otherwise reference a detached {@link ShopItem} and
     * execute against stale prices after the reload.
     */
    public void clearAll() {
        this.pendingTrades.clear();
        this.snapshots.clear();
    }

    // ------------------------------------------------------------------
    // Preparation: main menu category grid
    // ------------------------------------------------------------------

    /**
     * Builds the main menu category grid snapshot: one indexed row per catalog
     * category in catalog order, capped at {@link #CATEGORY_GRID_SIZE}.
     */
    public void prepareMainMenu(Player player) {
        Map<String, String> snapshot = new LinkedHashMap<String, String>();
        List<Shop> categories = this.accessibleCategories(player);
        snapshot.put("zshop_categories_count", String.valueOf(categories.size()));

        for (int index = 0; index < CATEGORY_GRID_SIZE; index++) {
            String prefix = "zshop_category_" + (index + 1) + "_";
            if (index < categories.size()) {
                Shop shop = categories.get(index);
                snapshot.put(prefix + "exists", TRUE);
                snapshot.put(prefix + "id", shop.getId());
                snapshot.put(prefix + "name", this.categoryDisplayName(shop));
                snapshot.put(prefix + "icon", this.categoryIcon(shop));
                snapshot.put(prefix + "access", this.shopAccess(player, shop) ? TRUE : FALSE);
            } else {
                snapshot.put(prefix + "exists", FALSE);
                snapshot.put(prefix + "id", "");
                snapshot.put(prefix + "name", "");
                snapshot.put(prefix + "icon", "");
                snapshot.put(prefix + "access", FALSE);
            }
        }

        this.store(player, snapshot);
    }

    private List<Shop> accessibleCategories(Player player) {
        List<Shop> shops = new ArrayList<Shop>();
        if (this.plugin == null || this.plugin.getShopManager() == null || !this.plugin.getShopManager().areShopsLoaded()) {
            return shops;
        }

        net.zaminmc.zaminshop.feature.shop.ShopCatalog catalog = this.plugin.getShopManager().getShopCatalog();
        if (catalog == null) {
            return shops;
        }

        for (ShopCategoryDefinition definition : catalog.getCategoryDefinitions()) {
            Shop shop = this.plugin.getShopManager().resolveShop(definition.getId());
            if (shop != null) {
                shops.add(shop);
            }
        }
        return shops;
    }

    private String categoryDisplayName(Shop shop) {
        return shop == null ? "" : ChatUtils.fixColors(shop.getName().replace("%page%", "1"));
    }

    /**
     * Icon material of a category: the first displayed item of its first page,
     * mirroring how the legacy directory menus picked representative icons.
     */
    private String categoryIcon(Shop shop) {
        if (shop == null) {
            return "";
        }

        ShopItem first = null;
        for (ShopItem item : shop.getShopItems()) {
            if (item.getPage() != 1 || item.getType() == ShopItemType.SPECIAL) {
                continue;
            }
            if (first == null || item.getSlot() < first.getSlot()) {
                first = item;
            }
        }

        ItemStack reference = first == null ? null : (first.getPlaceholder() == null ? first.getItem() : first.getPlaceholder());
        return reference == null || reference.getType() == null ? Material.STONE.name() : reference.getType().name();
    }

    private boolean shopAccess(Player player, Shop shop) {
        try {
            return shop != null && shop.hasAccess(player) && !this.plugin.getShopManager().isShopWorldBlocked(player, shop);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Preparation: category menu slot snapshot
    // ------------------------------------------------------------------

    /**
     * Builds the category menu snapshot for the given shop page: a rendered
     * ItemStack snapshot of every inventory slot plus pagination scalars. The
     * snapshot is produced by the same rendering code the ZMenu renderer used,
     * so materials, names, lore, amounts and locked-item states stay identical.
     */
    public void prepareCategory(Player player, Shop shop, int page) {
        Map<String, String> snapshot = new LinkedHashMap<String, String>();
        if (shop == null || !this.plugin.getShopManager().areShopsLoaded()) {
            this.store(player, snapshot);
            return;
        }

        int safePage = Math.max(1, page);
        int maxPage = Math.max(1, shop.getPages());
        boolean hasPrev = safePage > 1;
        boolean hasNext = safePage < maxPage;
        snapshot.put("zshop_shop_id", shop.getId());
        snapshot.put("zshop_shop_name", this.categoryDisplayName(shop));
        snapshot.put("zshop_category_name", this.categoryDisplayName(shop));
        snapshot.put("zshop_category_id", shop.getId());
        snapshot.put("zshop_page", String.valueOf(safePage));
        snapshot.put("zshop_max_page", String.valueOf(maxPage));
        snapshot.put("zshop_prev_page", String.valueOf(Math.max(1, safePage - 1)));
        snapshot.put("zshop_next_page", String.valueOf(Math.min(maxPage, safePage + 1)));
        snapshot.put("zshop_has_prev", hasPrev ? TRUE : FALSE);
        snapshot.put("zshop_has_next", hasNext ? TRUE : FALSE);
        snapshot.put("zshop_items_count", String.valueOf(shop.getShopItems().size()));

        Map<Integer, ShopItem> itemsBySlot = new HashMap<Integer, ShopItem>();
        int itemsOnPage = 0;
        for (ShopItem item : shop.getShopItems()) {
            if (item.getPage() != safePage) {
                continue;
            }
            itemsBySlot.put(item.getSlot(), item);
            itemsOnPage++;
        }
        snapshot.put("zshop_page_items", String.valueOf(itemsOnPage));

        int size = Math.max(9, shop.getSize());
        Map<String, String> shopPlaceholders = this.shopPlaceholders(safePage, maxPage);
        for (int slot = 0; slot < 54; slot++) {
            String prefix = "zshop_slot_" + slot + "_";
            ShopItem item = slot < size ? itemsBySlot.get(slot) : null;
            if (item == null) {
                snapshot.put(prefix + "exists", FALSE);
                snapshot.put(prefix + "material", "");
                snapshot.put(prefix + "name", "");
                snapshot.put(prefix + "amount", "");
                snapshot.put(prefix + "id", "");
                for (int line = 1; line <= SLOT_LORE_LINES; line++) {
                    snapshot.put(prefix + "lore_" + line, "");
                }
                continue;
            }

            ItemStack rendered = this.renderCategoryItem(player, shop, item, shopPlaceholders);
            if (rendered == null) {
                snapshot.put(prefix + "exists", FALSE);
                snapshot.put(prefix + "material", "");
                snapshot.put(prefix + "name", "");
                snapshot.put(prefix + "amount", "");
                snapshot.put(prefix + "id", "");
                snapshot.put(prefix + "lore", "");
                continue;
            }

            snapshot.put(prefix + "exists", TRUE);
            snapshot.put(prefix + "material", rendered.getType().name());
            snapshot.put(prefix + "amount", String.valueOf(rendered.getAmount()));
            snapshot.put(prefix + "id", item.getId());
            ItemMeta meta = rendered.getItemMeta();
            snapshot.put(prefix + "name", meta != null && meta.hasDisplayName() ? meta.getDisplayName() : "");
            snapshot.put(prefix + "lore", joinedLore(meta));
        }

        this.store(player, snapshot);
    }

    private Map<String, String> shopPlaceholders(int page, int maxPage) {
        Map<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("%page%", String.valueOf(page));
        placeholders.put("%zaminshop-page%", String.valueOf(page));
        placeholders.put("%max_page%", String.valueOf(maxPage));
        placeholders.put("%zaminshop-max-page%", String.valueOf(maxPage));
        return placeholders;
    }

    /** Joins the non-empty lore lines with newline separators (engine lore entries split on "\n"). */
    private static String joinedLore(ItemMeta meta) {
        List<String> lore = meta != null && meta.hasLore() && meta.getLore() != null ? meta.getLore() : Collections.<String>emptyList();
        StringBuilder joined = new StringBuilder();
        for (String line : lore) {
            if (line == null || line.isEmpty()) {
                continue;
            }
            if (joined.length() > 0) {
                joined.append('\n');
            }
            joined.append(line);
        }
        return joined.toString();
    }

    /**
     * Renders a shop item exactly like the ZMenu category renderer did:
     * viewer placeholder pass, shop price lore and the locked-item state for
     * items the player has no access to. Special elements (balance displays)
     * render as display-only items at their configured slot.
     */
    private ItemStack renderCategoryItem(Player player, Shop shop, ShopItem item, Map<String, String> shopPlaceholders) {
        try {
            if (item.getType() == ShopItemType.SPECIAL) {
                return this.renderSpecialItem(player, shop, item.getSpecialElement(), shopPlaceholders);
            }

            ItemStack display = item.getPlaceholder() == null ? item.getItem().clone() : item.getPlaceholder().clone();
            display = ItemUtils.applyViewerPlaceholders(player, display, shopPlaceholders);
            this.plugin.getShopManager().applyShopLore(display, player, shop, item, item.getBuyPrice(player), item.getSellPrice(player));
            boolean accessible = shop.hasAccessToItem(player, item, false);
            if (!accessible) {
                MenuAccessPresentationService accessService = new MenuAccessPresentationService(this.plugin);
                display = accessService.applyLockedShopItemState(player, display, item, shopPlaceholders);
            }
            return display;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /** Renders a special element (display-only; navigation stays in the config). */
    private ItemStack renderSpecialItem(Player player, Shop shop, net.zaminmc.zaminshop.gui.element.special.GuiSpecialElement specialElement, Map<String, String> shopPlaceholders) {
        if (specialElement == null || specialElement.getItemStack() == null) {
            return null;
        }

        try {
            Map<String, String> merged = new HashMap<String, String>(shopPlaceholders);
            if (specialElement.getType() == net.zaminmc.zaminshop.gui.element.special.GuiSpecialElementType.BALANCE) {
                net.zaminmc.zaminshop.hook.economy.EconomyProvider provider = shop.getEconomyProvider();
                merged.put("%balance%", provider == null ? "" : ChatUtils.formatCurrencyString(provider, provider.getBalance(player)));
            }
            return ItemUtils.applyViewerPlaceholders(player, specialElement.getItemStack().clone(), merged);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Preparation: favorites / recent / search lists
    // ------------------------------------------------------------------

    /** The sortable list kinds sharing the row placeholder scheme. */
    public enum ListKind {
        FAVORITES("favorites", "FAVORITE_RECENT"),
        RECENT("recent", "RECENT"),
        SEARCH("search", "RELEVANCE");

        public final String id;
        public final String defaultSort;

        ListKind(String id, String defaultSort) {
            this.id = id;
            this.defaultSort = defaultSort;
        }

        public static ListKind byMenuId(String menuId) {
            if (menuId == null) {
                return null;
            }
            String normalized = menuId.trim().toLowerCase(Locale.ROOT);
            if (normalized.equals("favorites")) return FAVORITES;
            if (normalized.equals("recent")) return RECENT;
            if (normalized.equals("search")) return SEARCH;
            return null;
        }
    }

    /** Resolves the row entries of a list menu before pagination. */
    public List<Row> resolveRows(Player player, ListKind kind, String query) {
        List<Row> rows = new ArrayList<Row>();
        if (this.plugin == null || this.plugin.getShopManager() == null || player == null || kind == null) {
            return rows;
        }

        if (kind == ListKind.FAVORITES) {
            int limit = Settings.resolveFavoriteMenuLimit(player);
            for (FavoriteEntry entry : this.plugin.getFavoriteService().getEntries(player)) {
                Shop shop = this.plugin.getShopManager().getShopById(entry.getShopId());
                if (shop == null || !shop.hasAccess(player) || this.plugin.getShopManager().isShopWorldBlocked(player, shop)) {
                    continue;
                }
                ShopItem item = shop.getShopItem(entry.getItemId());
                if (item == null || !this.plugin.getShopManager().isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
                    continue;
                }
                rows.add(new Row(item, null, "-", 0L, this.countRecentBuys(player, entry.getShopId(), entry.getItemId())));
                if (limit != Integer.MAX_VALUE && rows.size() >= limit) {
                    break;
                }
            }
            return rows;
        }

        if (kind == ListKind.RECENT) {
            int limit = Settings.resolveRecentMenuLimit(player);
            for (RecentTransactionEntry entry : this.plugin.getRecentTransactionService().getEntries(player)) {
                Shop shop = this.plugin.getShopManager().getShopById(entry.getShopId());
                if (shop == null || !shop.hasAccess(player) || this.plugin.getShopManager().isShopWorldBlocked(player, shop)) {
                    continue;
                }
                ShopItem item = shop.getShopItem(entry.getItemId());
                if (item == null || !this.plugin.getShopManager().isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
                    continue;
                }
                rows.add(new Row(item, entry, String.valueOf(entry.getAmount()), entry.getTimestamp(), 0));
                if (limit != Integer.MAX_VALUE && rows.size() >= limit) {
                    break;
                }
            }
            return rows;
        }

        // Search
        if (query == null || query.trim().isEmpty()) {
            return rows;
        }
        for (ShopItem item : this.plugin.getShopManager().searchShopItems(player, query)) {
            rows.add(new Row(item, null, "-", 0L, 0));
        }
        return rows;
    }

    /** Number of recorded BUY transactions for one item (MOST_BOUGHT ranking). */
    private int countRecentBuys(Player player, String shopId, String itemId) {
        if (this.plugin.getRecentTransactionService() == null || shopId == null || itemId == null) {
            return 0;
        }

        int count = 0;
        for (RecentTransactionEntry entry : this.plugin.getRecentTransactionService().getEntries(player)) {
            if (entry.getAction() == RecentTransactionAction.BUY && shopId.equalsIgnoreCase(entry.getShopId()) && itemId.equalsIgnoreCase(entry.getItemId())) {
                ++count;
            }
        }
        return count;
    }

    /** One prepared list row: the shop item plus optional recent metadata. */
    public static final class Row {
        public final ShopItem item;
        public final RecentTransactionEntry recent;
        public final String recentAmount;
        public final long timestamp;
        /** Number of recorded BUY transactions for this item (MOST_BOUGHT ranking). */
        public final int boughtCount;

        Row(ShopItem item, RecentTransactionEntry recent, String recentAmount, long timestamp, int boughtCount) {
            this.item = item;
            this.recent = recent;
            this.recentAmount = recentAmount;
            this.timestamp = timestamp;
            this.boughtCount = boughtCount;
        }
    }

    /** Sort modes shared by the list menus (mirrors the old list renderer). */
    public static final Map<String, List<String>> SORT_MODES = createSortModes();

    private static Map<String, List<String>> createSortModes() {
        Map<String, List<String>> modes = new LinkedHashMap<String, List<String>>();
        modes.put("favorites", java.util.Arrays.asList("FAVORITE_RECENT", "MOST_BOUGHT", "CHEAPEST", "MOST_EXPENSIVE", "ALPHABETICAL"));
        modes.put("recent", java.util.Arrays.asList("RECENT", "MOST_BOUGHT", "OLDEST"));
        modes.put("search", java.util.Arrays.asList("RELEVANCE", "CHEAPEST", "MOST_EXPENSIVE", "ALPHABETICAL"));
        return modes;
    }

    public static String cycleSortMode(ListKind kind, String current, int direction) {
        List<String> modes = SORT_MODES.get(kind.id);
        String fallback = kind.defaultSort;
        int index = modes.indexOf(current);
        if (index < 0) {
            index = modes.indexOf(fallback);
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

    public void sortRows(Player player, List<Row> rows, String sortMode) {
        if (sortMode == null) {
            return;
        }
        String mode = sortMode.trim().toUpperCase(Locale.ROOT);
        if ("RELEVANCE".equals(mode) || "FAVORITE_RECENT".equals(mode) || "RECENT".equals(mode)) {
            return;
        } else if ("OLDEST".equals(mode)) {
            Collections.sort(rows, new Comparator<Row>() {
                public int compare(Row a, Row b) {
                    return Long.compare(a.timestamp, b.timestamp);
                }
            });
        } else if ("MOST_BOUGHT".equals(mode)) {
            Collections.sort(rows, new Comparator<Row>() {
                public int compare(Row a, Row b) {
                    int byBuys = Integer.compare(a.boughtCount, b.boughtCount);
                    return byBuys != 0 ? -byBuys : displayName(a).compareToIgnoreCase(displayName(b));
                }
            });
        } else if ("CHEAPEST".equals(mode)) {
            Collections.sort(rows, new Comparator<Row>() {
                public int compare(Row a, Row b) {
                    return Double.compare(a.item.getBuyPrice((Player) null), b.item.getBuyPrice((Player) null));
                }
            });
        } else if ("MOST_EXPENSIVE".equals(mode)) {
            Collections.sort(rows, new Comparator<Row>() {
                public int compare(Row a, Row b) {
                    return -Double.compare(a.item.getBuyPrice((Player) null), b.item.getBuyPrice((Player) null));
                }
            });
        } else if ("ALPHABETICAL".equals(mode)) {
            Collections.sort(rows, new Comparator<Row>() {
                public int compare(Row a, Row b) {
                    return displayName(a).compareToIgnoreCase(displayName(b));
                }
            });
        } else if ("SHOP_ORDER".equals(mode)) {
            Collections.sort(rows, new Comparator<Row>() {
                public int compare(Row a, Row b) {
                    String keyA = a.item.getShop().getId() + ":" + a.item.getSlot() + ":" + a.item.getId();
                    String keyB = b.item.getShop().getId() + ":" + b.item.getSlot() + ":" + b.item.getId();
                    return keyA.compareToIgnoreCase(keyB);
                }
            });
        }
    }

    private static String displayName(Row row) {
        ItemStack reference = row.item.getPlaceholder() == null ? row.item.getItem() : row.item.getPlaceholder();
        String name = ItemUtils.formatItemName(reference, null);
        return org.bukkit.ChatColor.stripColor(ChatUtils.fixColors(name == null ? "" : name));
    }

    /**
     * The placeholder family token of a list kind. The favorites menu id is
     * plural ({@code favorites}) while its placeholders are singular
     * ({@code zshop_favorite_N_*}) to match the shipped config.
     */
    public static String familyToken(ListKind kind) {
        return kind == ListKind.FAVORITES ? "favorite" : kind.id;
    }

    /**
     * Builds a favorites/recent/search snapshot: sorted rows, page window,
     * indexed row placeholders and pagination/sort scalars.
     */
    public void prepareList(Player player, ListKind kind, int page, String sortMode, String query) {
        Map<String, String> snapshot = new LinkedHashMap<String, String>();
        List<Row> rows = this.resolveRows(player, kind, query);
        this.sortRows(player, rows, sortMode);

        int grid = kind == ListKind.FAVORITES ? FAVORITES_GRID_SIZE : LIST_GRID_SIZE;
        int maxPage = Math.max(1, (rows.size() + grid - 1) / grid);
        int safePage = Math.min(Math.max(1, page), maxPage);
        String family = familyToken(kind);
        String sort = this.normalizeSort(kind, sortMode);

        snapshot.put("zshop_" + family + "_count", String.valueOf(rows.size()));
        snapshot.put("zshop_" + family + "_page", String.valueOf(safePage));
        snapshot.put("zshop_" + family + "_max_page", String.valueOf(maxPage));
        snapshot.put("zshop_" + family + "_prev_page", String.valueOf(Math.max(1, safePage - 1)));
        snapshot.put("zshop_" + family + "_next_page", String.valueOf(Math.min(maxPage, safePage + 1)));
        snapshot.put("zshop_" + family + "_has_prev", safePage > 1 ? TRUE : FALSE);
        snapshot.put("zshop_" + family + "_has_next", safePage < maxPage ? TRUE : FALSE);
        snapshot.put("zshop_" + family + "_sort", sort);
        snapshot.put("zshop_" + family + "_next_sort", cycleSortMode(kind, sort, 1));
        snapshot.put("zshop_" + family + "_prev_sort", cycleSortMode(kind, sort, -1));
        snapshot.put("zshop_" + family + "_default_sort", kind.defaultSort);
        if (kind == ListKind.SEARCH) {
            snapshot.put("zshop_search_query", query == null ? "" : query);
        }

        int start = (safePage - 1) * grid;
        int end = Math.min(rows.size(), start + grid);
        for (int index = 0; index < grid; index++) {
            String prefix = "zshop_" + family + "_" + (index + 1) + "_";
            int rowIndex = start + index;
            if (rowIndex >= end) {
                snapshot.put(prefix + "exists", FALSE);
                snapshot.put(prefix + "shop", "");
                snapshot.put(prefix + "id", "");
                snapshot.put(prefix + "name", "");
                snapshot.put(prefix + "icon", "");
                snapshot.put(prefix + "buy", "");
                snapshot.put(prefix + "sell", "");
                snapshot.put(prefix + "lore", "");
                if (kind == ListKind.RECENT) {
                    snapshot.put(prefix + "bought", "");
                    snapshot.put(prefix + "last_used", "");
                }
                if (kind == ListKind.FAVORITES) {
                    snapshot.put(prefix + "since", "-");
                }
                continue;
            }

            Row row = rows.get(rowIndex);
            Shop shop = row.item.getShop();
            snapshot.put(prefix + "exists", TRUE);
            snapshot.put(prefix + "shop", shop == null ? "" : shop.getId());
            snapshot.put(prefix + "id", row.item.getId());
            ItemStack reference = row.item.getPlaceholder() == null ? row.item.getItem() : row.item.getPlaceholder();
            snapshot.put(prefix + "name", ItemUtils.formatItemName(reference, player));
            snapshot.put(prefix + "icon", reference == null || reference.getType() == null ? Material.STONE.name() : reference.getType().name());
            snapshot.put(prefix + "buy", shop == null ? String.valueOf(row.item.getBuyPrice(player)) : ChatUtils.formatCurrencyString(shop, row.item.getBuyPrice(player)));
            snapshot.put(prefix + "sell", shop == null ? String.valueOf(row.item.getSellPrice(player)) : ChatUtils.formatCurrencyString(shop, row.item.getSellPrice(player)));
            snapshot.put(prefix + "lore", this.listRowLore(player, kind, row, shop));
            if (kind == ListKind.RECENT) {
                snapshot.put(prefix + "bought", row.recentAmount == null ? "0" : row.recentAmount);
                snapshot.put(prefix + "last_used", row.timestamp <= 0 ? "-" : new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(row.timestamp)));
            }
            if (kind == ListKind.FAVORITES) {
                snapshot.put(prefix + "since", "-");
            }
        }

        this.store(player, snapshot);
    }

    /** Builds the multi-line lore of a list row (mirrors the legacy list renderers). */
    private String listRowLore(Player player, ListKind kind, Row row, Shop shop) {
        List<String> lines = new ArrayList<String>();
        if (shop != null) {
            lines.add("&7Shop: &f" + shop.getId());
        }
        lines.add("&7Buy: &a" + (shop == null ? String.valueOf(row.item.getBuyPrice(player)) : ChatUtils.formatCurrencyString(shop, row.item.getBuyPrice(player))));
        lines.add("&7Sell: &c" + (shop == null ? String.valueOf(row.item.getSellPrice(player)) : ChatUtils.formatCurrencyString(shop, row.item.getSellPrice(player))));
        if (kind == ListKind.RECENT) {
            lines.add("&7Last interaction: &f" + (row.timestamp <= 0 ? "-" : new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(row.timestamp))));
            lines.add("&7Amount: &f" + (row.recentAmount == null ? "0" : row.recentAmount));
        }
        if (kind == ListKind.FAVORITES) {
            lines.add("");
            lines.add("&7Left-click &fto buy");
            lines.add("&7Right-click &fto sell");
            lines.add("&7Shift-click &fto remove");
        } else {
            lines.add("");
            lines.add("&7Left-click &fto buy");
            lines.add("&7Right-click &fto sell");
        }
        return joinLines(lines);
    }

    private static String joinLines(List<String> lines) {
        StringBuilder joined = new StringBuilder();
        for (String line : lines) {
            if (line == null || line.isEmpty()) {
                continue;
            }
            if (joined.length() > 0) {
                joined.append('\n');
            }
            joined.append(line);
        }
        return joined.toString();
    }

    private String normalizeSort(ListKind kind, String sortMode) {
        List<String> modes = SORT_MODES.get(kind.id);
        if (sortMode != null && modes.contains(sortMode.trim().toUpperCase(Locale.ROOT))) {
            return sortMode.trim().toUpperCase(Locale.ROOT);
        }
        return kind.defaultSort;
    }

    /**
     * Re-opens the engine menu for a list after the snapshot changed (sort or
     * page navigation). The player's snapshot must already be prepared.
     *
     * @return true when the engine menu exists and was opened
     */
    public boolean reopenList(Player player, ListKind kind, int page, String sort) {
        Menu menu = Menu.getMenuByName(kind.id).orElse(null);
        if (menu == null) {
            return false;
        }

        Map<String, String> args = new LinkedHashMap<String, String>();
        args.put("page", String.valueOf(Math.max(1, page)));
        if (sort != null && !sort.trim().isEmpty()) {
            args.put("sort", sort.trim());
        }
        menu.openMenu(player, args, null);
        return true;
    }

    /**
     * Re-opens the engine category menu for the given shop page.
     *
     * @return true when the engine menu exists and was opened
     */
    public boolean reopenCategory(Player player, Shop shop, int page) {
        Menu menu = Menu.getMenuByName("category").orElse(null);
        if (menu == null) {
            return false;
        }

        Map<String, String> args = new LinkedHashMap<String, String>();
        args.put("category", shop.getId());
        args.put("page", String.valueOf(Math.max(1, page)));
        menu.openMenu(player, args, null);
        return true;
    }

    /**
     * Re-opens the engine main menu after preparing its snapshot.
     *
     * @return true when the engine menu exists and was opened
     */
    public boolean reopenMainMenu(Player player) {
        Menu menu = Menu.getMenuByName("shop-main").orElse(null);
        if (menu == null) {
            return false;
        }
        menu.openMenu(player, null, null);
        return true;
    }

    /**
     * Re-opens the engine amount selector / confirmation menus (no args; the
     * pending trade context is read through placeholders).
     */
    public boolean reopenPendingMenu(Player player, String menuId) {
        Menu menu = Menu.getMenuByName(menuId).orElse(null);
        if (menu == null) {
            return false;
        }
        menu.openMenu(player, null, null);
        return true;
    }

    // ------------------------------------------------------------------
    // Pending trade context (amount selector + purchase confirmation)
    // ------------------------------------------------------------------

    /**
     * Registers the pending trade of a player and refreshes every pending
     * placeholder (kebab context plus the derived engine values).
     *
     * @return the registered pending trade, or null when inputs are invalid
     */
    public PendingTrade preparePendingTrade(Player player, Shop shop, ShopItem item, ShopManager.ShopAction action, int amount) {
        if (player == null || shop == null || item == null || action == null) {
            return null;
        }

        int safeAmount = Math.max(1, amount);
        PendingTrade trade = new PendingTrade(shop, item, action, safeAmount, shop.getId(), Math.max(1, item.getPage()));
        this.pendingTrades.put(player.getUniqueId(), trade);
        this.refreshPendingContext(player, trade);
        return trade;
    }

    /**
     * Recomputes the pending context values for the current pending trade.
     * Mirrors the context keys the ZMenu amount selector set so existing
     * kebab-case placeholders keep resolving inside engine menus.
     */
    public void refreshPendingContext(Player player, PendingTrade trade) {
        PlaceholderContextService context = this.plugin == null ? null : this.plugin.getPlaceholderContextService();
        if (context == null || trade == null) {
            return;
        }

        ShopItem item = trade.item;
        Shop shop = trade.shop;
        boolean sell = trade.action == ShopManager.ShopAction.SELL;
        double price = sell ? item.getSellPriceForAmount(player, trade.amount) : item.getBuyPriceForAmount(player, trade.amount);

        context.updateAmountSelectorContext(player, item, trade.amount);
        context.updateItemContext(player, item, trade.amount, price, null, null);
        context.setSelectedItemAt(player, item.getType() == ShopItemType.ITEM && item.getItem() != null ? item.getItem().clone() : null, Math.max(1, item.getMaxStackSize()));

        int maxAllowed = this.plugin.getMenuInputService() == null ? Math.max(1, item.getMaxStackSize())
            : this.plugin.getMenuInputService().getMaxAllowedAmount(player, shop, item, trade.action);
        int stackCap = Math.max(1, item.getMaxStackSize());
        int amountControlMax = Math.max(1, Math.min(maxAllowed, stackCap));
        context.setPlayerValue(player, "amount", String.valueOf(trade.amount));
        context.setPlayerValue(player, "quantity", String.valueOf(trade.amount));
        context.setPlayerValue(player, "amount-input", String.valueOf(trade.amount));
        context.setPlayerValue(player, "max", String.valueOf(maxAllowed));
        context.setPlayerValue(player, "max-buyable", String.valueOf(maxAllowed));
        context.setPlayerValue(player, "amount-max", String.valueOf(maxAllowed));
        context.setPlayerValue(player, "amount-control-max", String.valueOf(amountControlMax));
        context.setPlayerValue(player, "selected-item-max-stack", String.valueOf(stackCap));
        context.setPlayerValue(player, "cost", ChatUtils.formatCurrencyString(shop, price));
        context.setPlayerValue(player, "price", ChatUtils.formatCurrencyString(shop, price));
        context.setPlayerValue(player, "menu-mode", sell ? "sell" : "buy");

        // Engine-scoped pending values for the converted config menus.
        Map<String, String> snapshot = new LinkedHashMap<String, String>(this.snapshot(player.getUniqueId()));
        ItemStack pendingReference = item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder();
        snapshot.put("zshop_pending_exists", TRUE);
        snapshot.put("zshop_pending_category", shop.getId());
        snapshot.put("zshop_pending_item_id", item.getId());
        snapshot.put("zshop_pending_item_name", ItemUtils.formatItemName(pendingReference, player));
        snapshot.put("zshop_pending_item_icon", pendingReference == null || pendingReference.getType() == null ? Material.STONE.name() : pendingReference.getType().name());
        snapshot.put("zshop_pending_amount", String.valueOf(trade.amount));
        snapshot.put("zshop_pending_price", ChatUtils.formatCurrencyString(shop, price));
        snapshot.put("zshop_pending_mode", sell ? "sell" : "buy");
        snapshot.put("zshop_pending_max", String.valueOf(maxAllowed));
        snapshot.put("zshop_pending_control_max", String.valueOf(amountControlMax));
        snapshot.put("zshop_pending_stack_cap", String.valueOf(stackCap));
        snapshot.put("zshop_pending_return_category", trade.returnCategoryId == null ? "" : trade.returnCategoryId);
        snapshot.put("zshop_pending_return_page", String.valueOf(trade.returnPage));
        this.store(player, snapshot);
    }

    /** Drops the pending trade and clears its player values. */
    public void clearPendingContext(Player player) {
        this.clearPendingTrade(player);
        PlaceholderContextService context = this.plugin == null ? null : this.plugin.getPlaceholderContextService();
        if (context != null && player != null) {
            context.clearSelectedItemAt(player);
        }

        Map<String, String> snapshot = new LinkedHashMap<String, String>(this.snapshot(player.getUniqueId()));
        for (String key : new String[]{
            "zshop_pending_exists", "zshop_pending_category", "zshop_pending_item_id", "zshop_pending_item_name",
            "zshop_pending_amount", "zshop_pending_price", "zshop_pending_mode", "zshop_pending_max",
            "zshop_pending_control_max", "zshop_pending_stack_cap", "zshop_pending_return_category", "zshop_pending_return_page"}) {
            snapshot.put(key, "");
        }
        snapshot.put("zshop_pending_exists", FALSE);
        this.store(player, snapshot);
    }

    /**
     * Mutates the pending amount ({@code [zshop_amount] set|add|remove|max}).
     * The value is clamped to {@code [1, maxAllowed]} exactly like the typed
     * input validation.
     *
     * @return the new amount, or -1 when there is no pending trade
     */
    public int mutatePendingAmount(Player player, String verb, int value) {
        PendingTrade trade = this.getPendingTrade(player);
        if (trade == null) {
            return -1;
        }

        int maxAllowed = this.plugin.getMenuInputService() == null ? Integer.MAX_VALUE
            : this.plugin.getMenuInputService().getMaxAllowedAmount(player, trade.shop, trade.item, trade.action);
        String normalizedVerb = verb == null ? "" : verb.trim().toLowerCase(Locale.ROOT);
        if ("set".equals(normalizedVerb)) {
            trade.amount = value;
        } else if ("add".equals(normalizedVerb)) {
            trade.amount = trade.amount + Math.max(0, value);
        } else if ("remove".equals(normalizedVerb)) {
            trade.amount = trade.amount - Math.max(0, value);
        } else if ("max".equals(normalizedVerb)) {
            trade.amount = maxAllowed;
        } else {
            return trade.amount;
        }

        trade.amount = Math.max(1, Math.min(maxAllowed, trade.amount));
        this.refreshPendingContext(player, trade);
        return trade.amount;
    }

    /**
     * Refreshes the snapshot for whatever engine menu the player currently has
     * open. Used after transactions so {@code [refresh]} shows the new state.
     *
     * @return true when a known engine menu was refreshed
     */
    public boolean refreshOpenMenu(Player player) {
        if (player == null) {
            return false;
        }

        Menu menu = Menu.getOpenMenu(player).orElse(null);
        if (menu == null) {
            return false;
        }

        String menuName = menu.options().name();
        ListKind kind = ListKind.byMenuId(menuName);
        if (kind != null) {
            String family = familyToken(kind);
            Map<String, String> snapshot = this.snapshot(player.getUniqueId());
            int page = parseIntOr(snapshot.get("zshop_" + family + "_page"), 1);
            String sort = snapshot.get("zshop_" + family + "_sort");
            String query = snapshot.get("zshop_search_query");
            this.prepareList(player, kind, page, sort, kind == ListKind.SEARCH ? query : null);
            return true;
        }

        if ("category".equalsIgnoreCase(menuName)) {
            Map<String, String> snapshot = this.snapshot(player.getUniqueId());
            Shop shop = this.plugin.getShopManager().resolveShop(snapshot.get("zshop_shop_id"));
            if (shop != null) {
                this.prepareCategory(player, shop, parseIntOr(snapshot.get("zshop_page"), 1));
                return true;
            }
        }

        if ("shop-main".equalsIgnoreCase(menuName)) {
            this.prepareMainMenu(player);
            return true;
        }

        if (this.getPendingTrade(player) != null) {
            this.refreshPendingContext(player, this.getPendingTrade(player));
            this.refreshHolder(player);
            return true;
        }

        return false;
    }

    /** Re-renders the open engine menu from the (already prepared) snapshot. */
    private void refreshHolder(Player player) {
        Menu menu = Menu.getOpenMenu(player).orElse(null);
        if (menu != null) {
            menu.refreshForAll();
        }
    }

    private void store(Player player, Map<String, String> snapshot) {
        if (player != null) {
            this.snapshots.put(player.getUniqueId(), snapshot);
        }
    }

    private static int parseIntOr(String value, int fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
