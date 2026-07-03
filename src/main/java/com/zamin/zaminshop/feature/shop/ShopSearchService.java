package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.settings.SettingsSnapshot;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PluginUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class ShopSearchService {
    private static final Map<String, String> PROVIDER_ALIASES = createProviderAliases();

    private final ZaminShopPlugin plugin;
    private final ShopPermissionService permissionService;
    private final Map<ShopItem, List<String>> searchCandidateCache = Collections.synchronizedMap(new WeakHashMap<ShopItem, List<String>>());
    private volatile List<SearchCandidate> indexedCandidates = Collections.emptyList();

    public ShopSearchService(ZaminShopPlugin plugin, ShopPermissionService permissionService) {
        this.plugin = plugin;
        this.permissionService = permissionService;
    }

    public List<ShopItem> search(Player player, Collection<Shop> shops, String query) {
        return this.search(player, shops, query, null).getResults();
    }

    public SearchResponse search(Player player, Collection<Shop> shops, String query, String scopeShopId) {
        SettingsSnapshot snapshot = Settings.getSnapshot();
        boolean searchEnabled = snapshot == null ? Settings.searchEnabled : snapshot.getMenuSettings().isSearchEnabled();
        int maxResults = snapshot == null ? Settings.searchMaxResults : snapshot.getMenuSettings().getSearchMaxResults();
        int maxLength = resolveMaxLength();
        boolean allowProviderFilter = isSearchFilterEnabled("input.search.allow-provider-filter", true);
        boolean allowCategoryFilter = isSearchFilterEnabled("input.search.allow-category-filter", true);
        if (!searchEnabled) {
            return SearchResponse.rejected("", SearchStatus.DISABLED);
        }
        ShopSearchQueryParser.ParsedQuery parsedQuery = ShopSearchQueryParser.parse(query, maxLength, allowProviderFilter, allowCategoryFilter);
        if (parsedQuery.getStatus() != ShopSearchQueryParser.ParsedQuery.Status.OK) {
            return SearchResponse.rejected(parsedQuery.getQuery(), SearchStatus.INVALID_QUERY);
        }

        String providerFilter = normalizeProviderFilter(parsedQuery.getProviderFilter());
        if (parsedQuery.getProviderFilter() != null && providerFilter == null) {
            return SearchResponse.rejected(parsedQuery.getQuery(), SearchStatus.INVALID_PROVIDER);
        }
        if (providerFilter != null && !isProviderAvailable(providerFilter)) {
            return SearchResponse.rejected(parsedQuery.getQuery(), SearchStatus.UNAVAILABLE_PROVIDER);
        }

        Collection<Shop> scopedShops = this.applyScopedShopFilter(shops, scopeShopId);
        Collection<Shop> filteredShops = this.applyCategoryFilter(scopedShops, parsedQuery.getCategoryFilter());
        if (parsedQuery.getCategoryFilter() != null && filteredShops.isEmpty()) {
            return SearchResponse.rejected(parsedQuery.getQuery(), SearchStatus.INVALID_CATEGORY);
        }

        String normalizedQuery = normalize(parsedQuery.getQuery());
        Set<String> allowedShopIds = new HashSet<String>();
        for (Shop shop : filteredShops) {
            allowedShopIds.add(shop.getId().toLowerCase(Locale.ROOT));
        }
        List<SearchMatch> matches = new ArrayList<>();
        for (SearchCandidate candidate : this.indexedCandidates) {
            Shop shop = candidate.getShop();
            ShopItem item = candidate.getItem();
            if (!allowedShopIds.contains(shop.getId().toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (!shop.hasAccess(player) || permissionService.isWorldBlocked(player, shop)) {
                continue;
            }
            if (!shop.hasAccessToItem(player, item, false)) {
                continue;
            }
            if (providerFilter != null && !providerFilter.equalsIgnoreCase(candidate.getProviderFilter())) {
                continue;
            }

            int score = score(player, normalizedQuery, candidate);
            if (score > 0) {
                matches.add(new SearchMatch(item, score));
            }
        }

        matches.sort(Comparator.comparingInt(SearchMatch::getScore)
                .reversed()
                .thenComparing(result -> result.getItem().getShop().getId())
                .thenComparing(result -> result.getItem().getId())
                .thenComparingInt(result -> result.getItem().getPage())
                .thenComparingInt(result -> result.getItem().getSlot()));
        return matches.stream()
                .limit(maxResults)
                .map(SearchMatch::getItem)
                .collect(Collectors.collectingAndThen(Collectors.toList(), results -> SearchResponse.accepted(parsedQuery.getQuery(), results)));
    }

    public boolean isSearchableItemType(ShopItem item) {
        if (item == null || item.getType() == null) {
            return false;
        }

        switch (item.getType()) {
            case ITEM:
                return item.getItem() != null && (item.getBuyPrice() > 0.0D || item.getSellPrice() > 0.0D);
            case COMMAND:
                return item.getItem() != null && item.getCommands() != null && !item.getCommands().isEmpty();
            case ENCHANTMENT:
                return item.getItem() != null && item.getEnchantment() != null && item.getBuyPrice() > 0.0D;
            case PERMISSION:
                return item.getItem() != null && item.getPermissions() != null && !item.getPermissions().isEmpty() && item.getBuyPrice() > 0.0D;
            default:
                return false;
        }
    }

    void rebuildIndex(Collection<Shop> shops) {
        List<SearchCandidate> rebuilt = new ArrayList<SearchCandidate>();
        if (shops != null) {
            for (Shop shop : shops) {
                if (shop == null) {
                    continue;
                }

                for (ShopItem item : shop.getShopItems()) {
                    if (!isSearchableItemType(item)) {
                        continue;
                    }

                    rebuilt.add(new SearchCandidate(shop, item, normalizeProviderFilter(item.getSourceProviderId()), this.baseCandidates(item)));
                }
            }
        }
        this.indexedCandidates = Collections.unmodifiableList(rebuilt);
    }

    private int score(Player player, String normalizedQuery, SearchCandidate candidate) {
        if (normalizedQuery.isEmpty()) {
            return 1;
        }

        SettingsSnapshot snapshot = Settings.getSnapshot();
        Settings.SearchMode mode = snapshot == null || snapshot.getMenuSettings() == null ? (Settings.searchMode == null ? Settings.SearchMode.FUZZY : Settings.searchMode) : toLegacyMode(snapshot.getMenuSettings().getSearchMode());
        ShopItem item = candidate.getItem();
        List<String> candidates = new ArrayList<String>(candidate.getCandidates());
        if (item.getPlaceholder() != null) {
            try {
                candidates.add(ItemUtils.formatItemName(item.getPlaceholder(), player));
            } catch (RuntimeException ignored) {
            }
        } else if (item.getItem() != null) {
            try {
                candidates.add(ItemUtils.formatItemName(item.getItem(), player));
            } catch (RuntimeException ignored) {
            }
        }

        String[] terms = normalizedQuery.split(" ");
        int bestScore = 0;
        for (String candidateText : candidates) {
            String normalizedCandidate = normalize(candidateText);
            if (normalizedCandidate.isEmpty()) {
                continue;
            }

            int score = scoreBaseMatch(normalizedCandidate, normalizedQuery, mode);
            int matchedTerms = 0;
            for (String term : terms) {
                if (term.isEmpty()) {
                    continue;
                }

                if (normalizedCandidate.contains(term)) {
                    score += 100;
                    matchedTerms++;
                } else if (allowsFuzzyMatching(mode) && isFuzzyTokenMatch(normalizedCandidate, term)) {
                    score += 35;
                }
            }

            if (matchedTerms == terms.length && mode != Settings.SearchMode.EXACT) {
                score += 150;
            }
            bestScore = Math.max(bestScore, score);
        }

        return bestScore;
    }

    private Settings.SearchMode toLegacyMode(com.zamin.zaminshop.config.settings.SettingsSearchMode mode) {
        if (mode == null) {
            return Settings.SearchMode.FUZZY;
        }

        switch (mode) {
            case EXACT:
                return Settings.SearchMode.EXACT;
            case SIMPLE:
                return Settings.SearchMode.SIMPLE;
            case SMART:
                return Settings.SearchMode.SMART;
            case FUZZY:
            default:
                return Settings.SearchMode.FUZZY;
        }
    }

    private int scoreBaseMatch(String candidate, String query, Settings.SearchMode mode) {
        if (candidate.equals(query)) {
            return 1000;
        }
        if (mode == Settings.SearchMode.EXACT) {
            return 0;
        }
        if (candidate.startsWith(query)) {
            return 700;
        }
        if (candidate.contains(query)) {
            return 500;
        }
        return 0;
    }

    private boolean allowsFuzzyMatching(Settings.SearchMode mode) {
        return mode == Settings.SearchMode.FUZZY || mode == Settings.SearchMode.SMART;
    }

    private boolean isFuzzyTokenMatch(String candidate, String term) {
        if (term.length() < 2) {
            return false;
        }

        for (String word : candidate.split(" ")) {
            if (word.startsWith(term) || term.length() >= 3 && word.contains(term.substring(0, term.length() - 1))) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }

        String cleaned = value;
        try {
            cleaned = ChatUtils.fixColors(value);
        } catch (RuntimeException ignored) {
        }

        return ChatColor.stripColor(cleaned)
                .toLowerCase(Locale.ROOT)
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private List<String> baseCandidates(ShopItem item) {
        return this.searchCandidateCache.computeIfAbsent(item, this::buildBaseCandidates);
    }

    private List<String> buildBaseCandidates(ShopItem item) {
        if (item == null) {
            return Collections.emptyList();
        }

        List<String> candidates = new ArrayList<>();
        Shop shop = item.getShop();
        if (shop != null) {
            candidates.add(shop.getId());
            candidates.add(shop.getName().replace("%page%", String.valueOf(item.getPage())));
        }

        candidates.add(item.getId());
        if (item.getItem() != null && item.getItem().getType() != null) {
            candidates.add(item.getItem().getType().name());
            try {
                candidates.add(ItemUtils.formatItemName(item.getItem(), null));
            } catch (RuntimeException ignored) {
            }
        }

        return candidates;
    }

    int getIndexedCandidateCount() {
        return this.indexedCandidates.size();
    }

    private int resolveMaxLength() {
        if (this.plugin == null || this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null) {
            return 32;
        }
        return Math.max(1, this.plugin.getConfigGuiSettings().getConfig().getInt("input.search.max-length", 32));
    }

    private boolean isSearchFilterEnabled(String path, boolean fallback) {
        if (this.plugin == null || this.plugin.getConfigGuiSettings() == null || this.plugin.getConfigGuiSettings().getConfig() == null) {
            return fallback;
        }

        return this.plugin.getConfigGuiSettings().getConfig().getBoolean(path, fallback);
    }

    private Collection<Shop> applyScopedShopFilter(Collection<Shop> shops, String scopeShopId) {
        if (scopeShopId == null || scopeShopId.trim().isEmpty()) {
            return shops;
        }

        List<Shop> scoped = new ArrayList<Shop>();
        for (Shop shop : shops) {
            if (scopeShopId.equalsIgnoreCase(shop.getId()) || scopeShopId.equalsIgnoreCase(shop.getLocalId())) {
                scoped.add(shop);
            }
        }
        return scoped;
    }

    private Collection<Shop> applyCategoryFilter(Collection<Shop> shops, String categoryFilter) {
        if (categoryFilter == null || categoryFilter.trim().isEmpty()) {
            return shops;
        }

        List<Shop> filtered = new ArrayList<Shop>();
        String normalizedFilter = normalize(categoryFilter);
        for (Shop shop : shops) {
            if (normalize(shop.getLocalId()).equals(normalizedFilter) || normalize(shop.getId()).equals(normalizedFilter)) {
                filtered.add(shop);
            }
        }
        return filtered;
    }

    private static Map<String, String> createProviderAliases() {
        Map<String, String> aliases = new HashMap<String, String>();
        aliases.put("itemsadder", "itemsadder");
        aliases.put("ia", "itemsadder");
        aliases.put("oraxen", "oraxen");
        aliases.put("nexo", "nexo");
        aliases.put("hdb", "headdatabase");
        aliases.put("headdatabase", "headdatabase");
        aliases.put("mmoitems", "mmoitems");
        return aliases;
    }

    private static String normalizeProviderFilter(String provider) {
        if (provider == null || provider.trim().isEmpty()) {
            return null;
        }
        return PROVIDER_ALIASES.get(provider.trim().toLowerCase(Locale.ROOT));
    }

    private boolean isProviderAvailable(String providerId) {
        if ("itemsadder".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("ItemsAdder");
        }
        if ("oraxen".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("Oraxen");
        }
        if ("nexo".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("Nexo");
        }
        if ("headdatabase".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("HeadDatabase");
        }
        if ("mmoitems".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("MMOItems");
        }
        return false;
    }

    public enum SearchStatus {
        OK,
        DISABLED,
        INVALID_QUERY,
        INVALID_PROVIDER,
        UNAVAILABLE_PROVIDER,
        INVALID_CATEGORY
    }

    public static final class SearchResponse {
        private final String query;
        private final List<ShopItem> results;
        private final SearchStatus status;

        private SearchResponse(String query, List<ShopItem> results, SearchStatus status) {
            this.query = query == null ? "" : query;
            this.results = results == null ? Collections.<ShopItem>emptyList() : Collections.unmodifiableList(new ArrayList<ShopItem>(results));
            this.status = status == null ? SearchStatus.OK : status;
        }

        private static SearchResponse accepted(String query, List<ShopItem> results) {
            return new SearchResponse(query, results, SearchStatus.OK);
        }

        private static SearchResponse rejected(String query, SearchStatus status) {
            return new SearchResponse(query, Collections.<ShopItem>emptyList(), status);
        }

        public boolean isAccepted() {
            return this.status == SearchStatus.OK;
        }

        public List<ShopItem> getResults() {
            return this.results;
        }

        public String getQuery() {
            return this.query;
        }

        public SearchStatus getStatus() {
            return this.status;
        }

        public String getMessage(ZaminShopPlugin plugin) {
            switch (this.status) {
                case INVALID_PROVIDER:
                    return plugin.getLanguageManager().get("MSG.SEARCH.INVALID.PROVIDER", "%query%", this.query);
                case UNAVAILABLE_PROVIDER:
                    return plugin.getLanguageManager().get("MSG.SEARCH.UNAVAILABLE.PROVIDER", "%query%", this.query);
                case INVALID_CATEGORY:
                    return plugin.getLanguageManager().get("MSG.SEARCH.INVALID.CATEGORY", "%query%", this.query);
                case INVALID_QUERY:
                    return plugin.getLanguageManager().get("MSG.SEARCH.INVALID.INPUT", "%query%", this.query);
                case DISABLED:
                    return com.zamin.zaminshop.config.Lang.MSG_SEARCH_DISABLED.toMsg();
                case OK:
                default:
                    return com.zamin.zaminshop.config.Lang.MSG_SEARCH_NO_RESULTS.toMsg().replace("%query%", this.query);
            }
        }
    }

    private static final class SearchMatch {
        private final ShopItem item;
        private final int score;

        private SearchMatch(ShopItem item, int score) {
            this.item = item;
            this.score = score;
        }

        private ShopItem getItem() {
            return item;
        }

        private int getScore() {
            return score;
        }
    }

    private static final class SearchCandidate {
        private final Shop shop;
        private final ShopItem item;
        private final String providerFilter;
        private final List<String> candidates;

        private SearchCandidate(Shop shop, ShopItem item, String providerFilter, List<String> candidates) {
            this.shop = shop;
            this.item = item;
            this.providerFilter = providerFilter;
            this.candidates = candidates == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(candidates));
        }

        private Shop getShop() {
            return this.shop;
        }

        private ShopItem getItem() {
            return this.item;
        }

        private String getProviderFilter() {
            return this.providerFilter;
        }

        private List<String> getCandidates() {
            return this.candidates;
        }
    }
}
