package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class ShopSearchService {

    private final ShopPermissionService permissionService;
    private final Map<ShopItem, List<String>> searchCandidateCache = Collections.synchronizedMap(new WeakHashMap<ShopItem, List<String>>());

    public ShopSearchService(ShopPermissionService permissionService) {
        this.permissionService = permissionService;
    }

    public List<ShopItem> search(Player player, Collection<Shop> shops, String query) {
        if (!Settings.searchEnabled || query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedQuery = normalize(query);
        List<SearchMatch> matches = new ArrayList<>();
        for (Shop shop : shops) {
            if (!shop.hasAccess(player) || permissionService.isWorldBlocked(player, shop)) {
                continue;
            }

            for (ShopItem item : shop.getShopItems()) {
                if (!isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
                    continue;
                }

                int score = score(player, normalizedQuery, item);
                if (score > 0) {
                    matches.add(new SearchMatch(item, score));
                }
            }
        }

        matches.sort(Comparator.comparingInt(SearchMatch::getScore)
                .reversed()
                .thenComparing(result -> result.getItem().getShop().getId())
                .thenComparing(result -> result.getItem().getId())
                .thenComparingInt(result -> result.getItem().getPage())
                .thenComparingInt(result -> result.getItem().getSlot()));
        return matches.stream()
                .limit(Settings.searchMaxResults)
                .map(SearchMatch::getItem)
                .collect(Collectors.toList());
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

    private int score(Player player, String normalizedQuery, ShopItem item) {
        if (normalizedQuery.isEmpty()) {
            return 0;
        }

        Settings.SearchMode mode = Settings.searchMode == null ? Settings.SearchMode.FUZZY : Settings.searchMode;
        List<String> candidates = new ArrayList<>(this.baseCandidates(item));
        if (item.getPlaceholder() != null) {
            candidates.add(ItemUtils.formatItemName(item.getPlaceholder(), player));
        } else if (item.getItem() != null) {
            candidates.add(ItemUtils.formatItemName(item.getItem(), player));
        }

        String[] terms = normalizedQuery.split(" ");
        int bestScore = 0;
        for (String candidate : candidates) {
            String normalizedCandidate = normalize(candidate);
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

        return ChatColor.stripColor(ChatUtils.fixColors(value))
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
            candidates.add(shop.getName(item.getPage()));
        }

        candidates.add(item.getId());
        if (item.getItem() != null && item.getItem().getType() != null) {
            candidates.add(item.getItem().getType().name());
            candidates.add(ItemUtils.formatItemName(item.getItem(), null));
        }

        return candidates;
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
}
