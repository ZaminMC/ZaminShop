package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.settings.SettingsSnapshot;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.PluginUtils;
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
import java.util.stream.Collectors;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class ShopSearchService {
    private static final Map<String, String> PROVIDER_ALIASES = createProviderAliases();

    // Shop id/name matches rank below every item-name signal so searching a
    // category name no longer floods results with every item inside it.
    private static final int SHOP_NAME_SCORE = 60;

    private final ZaminShopPlugin plugin;
    private final ShopPermissionService permissionService;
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

            int score = score(normalizedQuery, candidate);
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

                    rebuilt.add(new SearchCandidate(shop, item, normalizeProviderFilter(item.getSourceProviderId()), buildItemCandidates(item), buildShopCandidates(shop)));
                }
            }
        }
        this.indexedCandidates = Collections.unmodifiableList(rebuilt);
    }

    /**
     * Scores a pre-normalized candidate set. All expensive work (item name
     * formatting, color stripping) happened at index time; matching here is pure
     * string work so a search cannot stall the server thread on large shops.
     */
    private int score(String normalizedQuery, SearchCandidate candidate) {
        if (normalizedQuery.isEmpty()) {
            return 1;
        }

        SettingsSnapshot snapshot = Settings.getSnapshot();
        Settings.SearchMode mode = snapshot == null || snapshot.getMenuSettings() == null ? (Settings.searchMode == null ? Settings.SearchMode.FUZZY : Settings.searchMode) : toLegacyMode(snapshot.getMenuSettings().getSearchMode());
        String[] terms = normalizedQuery.split(" ");
        int bestScore = 0;
        for (String candidateText : candidate.getItemCandidates()) {
            int score = scoreBaseMatch(candidateText, normalizedQuery, mode);
            int matchedTerms = 0;
            for (String term : terms) {
                if (term.isEmpty()) {
                    continue;
                }

                if (candidateText.contains(term)) {
                    score += 100;
                    matchedTerms++;
                } else if (allowsFuzzyMatching(mode) && isFuzzyTokenMatch(candidateText, term)) {
                    score += 35;
                }
            }

            if (matchedTerms == terms.length && mode != Settings.SearchMode.EXACT) {
                score += 150;
            }
            bestScore = Math.max(bestScore, score);
        }

        if (bestScore == 0) {
            for (String candidateText : candidate.getShopCandidates()) {
                if (candidateText.contains(normalizedQuery)) {
                    return SHOP_NAME_SCORE;
                }
            }
        }

        return bestScore;
    }

    private Settings.SearchMode toLegacyMode(net.zaminmc.zaminshop.config.settings.SettingsSearchMode mode) {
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
        // Short terms must match exactly; longer terms tolerate one or two typos
        // so "daimond" still finds "diamond" without flooding results.
        int allowedDistance = term.length() >= 7 ? 2 : (term.length() >= 4 ? 1 : 0);
        if (allowedDistance == 0) {
            return false;
        }

        for (String word : candidate.split(" ")) {
            if (Math.abs(word.length() - term.length()) > allowedDistance) {
                continue;
            }

            if (withinEditDistance(word, term, allowedDistance)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Bounded Damerau-Levenshtein check with an early cutoff. Returns true when
     * {@code term} needs at most {@code allowedDistance} edits (insert, delete,
     * substitute, transpose) to turn into {@code word}.
     */
    private static boolean withinEditDistance(String word, String term, int allowedDistance) {
        int wordLength = word.length();
        int termLength = term.length();
        int[] previousRow = new int[termLength + 1];
        int[] currentRow = new int[termLength + 1];
        for (int column = 0; column <= termLength; column++) {
            previousRow[column] = column;
        }

        for (int row = 1; row <= wordLength; row++) {
            currentRow[0] = row;
            int rowMinimum = row;
            for (int column = 1; column <= termLength; column++) {
                int substitutionCost = word.charAt(row - 1) == term.charAt(column - 1) ? 0 : 1;
                int distance = Math.min(
                    Math.min(previousRow[column] + 1, currentRow[column - 1] + 1),
                    previousRow[column - 1] + substitutionCost
                );
                if (row > 1 && column > 1
                        && word.charAt(row - 1) == term.charAt(column - 2)
                        && word.charAt(row - 2) == term.charAt(column - 1)) {
                    distance = Math.min(distance, previousRow[column - 2] + 1);
                }

                currentRow[column] = distance;
                if (distance < rowMinimum) {
                    rowMinimum = distance;
                }
            }

            if (rowMinimum > allowedDistance) {
                return false;
            }

            int[] swap = previousRow;
            previousRow = currentRow;
            currentRow = swap;
        }

        return previousRow[termLength] <= allowedDistance;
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

      // Fold diacritics and keep letters and digits from every script so
      // translated item names stay searchable on non-English servers. The old
      // ASCII-only filter emptied Cyrillic, Greek, CJK, and Arabic names.
      String folded = java.text.Normalizer.normalize(ChatColor.stripColor(cleaned), java.text.Normalizer.Form.NFKD)
         .replaceAll("\\p{M}+", "")
         .toLowerCase(Locale.ROOT);
      StringBuilder normalized = new StringBuilder(folded.length());
      boolean wordBoundary = false;
      for (int index = 0; index < folded.length(); index++) {
         char character = folded.charAt(index);
         if (character == '_' || character == '-') {
            wordBoundary = true;
            continue;
         }

         if (Character.isLetterOrDigit(character)) {
            if (wordBoundary && normalized.length() > 0) {
               normalized.append(' ');
            }
            wordBoundary = false;
            normalized.append(character);
         } else if (!Character.isWhitespace(character) || normalized.length() > 0) {
            // Symbols, emoji, and separators split words instead of becoming noise.
            wordBoundary = normalized.length() > 0;
         }
      }

      return normalized.toString().replaceAll("\\s+", " ").trim();
   }

    /**
     * Builds the normalized searchable text for one item at index time: item id,
     * material name, and the configured display name. Formatted once here instead
     * of per player query so searching stays cheap.
     */
    private List<String> buildItemCandidates(ShopItem item) {
        List<String> candidates = new ArrayList<String>();
        candidates.add(normalize(item.getId()));
        if (item.getItem() != null && item.getItem().getType() != null) {
            candidates.add(normalize(item.getItem().getType().name()));
            try {
                candidates.add(normalize(ItemUtils.formatItemName(item.getItem(), null)));
            } catch (RuntimeException ignored) {
                // A broken item stack must not break the whole index rebuild.
            }
        }

        if (item.getPlaceholder() != null) {
            try {
                candidates.add(normalize(ItemUtils.formatItemName(item.getPlaceholder(), null)));
            } catch (RuntimeException ignored) {
                // Same as above: display rendering problems stay isolated.
            }
        }

        candidates.removeIf(text -> text == null || text.isEmpty());
        return candidates;
    }

    private List<String> buildShopCandidates(Shop shop) {
        if (shop == null) {
            return Collections.emptyList();
        }

        List<String> candidates = new ArrayList<String>();
        candidates.add(normalize(shop.getId()));
        try {
            candidates.add(normalize(shop.getName().replace("%page%", "1")));
        } catch (RuntimeException ignored) {
            // Shop titles with placeholders are skipped for matching only.
        }

        candidates.removeIf(text -> text == null || text.isEmpty());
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
        aliases.put("qualityarmory", "qualityarmory");
        aliases.put("qa", "qualityarmory");
        aliases.put("craftengine", "craftengine");
        aliases.put("brewery", "breweryx");
        aliases.put("breweryx", "breweryx");
        aliases.put("executableblocks", "executableblocks");
        aliases.put("eb", "executableblocks");
        aliases.put("executableitems", "executableitems");
        aliases.put("ei", "executableitems");
        aliases.put("slimefun", "slimefun");
        aliases.put("mythicmobs", "mythicmobs");
        aliases.put("weaponmechanics", "weaponmechanics");
        aliases.put("wm", "weaponmechanics");
        aliases.put("crackshot", "crackshot");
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
        if ("qualityarmory".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("QualityArmory");
        }
        if ("craftengine".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("CraftEngine");
        }
        if ("breweryx".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("BreweryX");
        }
        if ("executableblocks".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("ExecutableBlocks");
        }
        if ("executableitems".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("ExecutableItems");
        }
        if ("slimefun".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("Slimefun");
        }
        if ("mythicmobs".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("MythicMobs");
        }
        if ("weaponmechanics".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("WeaponMechanics");
        }
        if ("crackshot".equals(providerId)) {
            return PluginUtils.isPluginInstalledAndEnabled("CrackShot");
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
                    return plugin.getLanguageManager().get("messages.search.invalid-provider", "%query%", this.query);
                case UNAVAILABLE_PROVIDER:
                    return plugin.getLanguageManager().get("messages.search.unavailable-provider", "%query%", this.query);
                case INVALID_CATEGORY:
                    return plugin.getLanguageManager().get("messages.search.invalid-category", "%query%", this.query);
                case INVALID_QUERY:
                    return plugin.getLanguageManager().get("messages.search.invalid-input", "%query%", this.query);
                case DISABLED:
                    return net.zaminmc.zaminshop.config.Lang.MSG_SEARCH_DISABLED.toMsg();
                case OK:
                default:
                    return net.zaminmc.zaminshop.config.Lang.MSG_SEARCH_NO_RESULTS.toMsg().replace("%query%", this.query);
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
        private final List<String> itemCandidates;
        private final List<String> shopCandidates;

        private SearchCandidate(Shop shop, ShopItem item, String providerFilter, List<String> itemCandidates, List<String> shopCandidates) {
            this.shop = shop;
            this.item = item;
            this.providerFilter = providerFilter;
            this.itemCandidates = itemCandidates == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(itemCandidates));
            this.shopCandidates = shopCandidates == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(shopCandidates));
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

        private List<String> getItemCandidates() {
            return this.itemCandidates;
        }

        private List<String> getShopCandidates() {
            return this.shopCandidates;
        }
    }
}
