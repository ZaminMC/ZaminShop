package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.service.favorite.FavoriteEntry;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * Resolves the favorite rows shown in the engine favorites menu. Rendering
 * itself lives in the engine menu config; the row data comes from
 * {@code EngineMenuDataService#prepareList}.
 */
public class FavoriteShopService {

    private final ZaminShopPlugin plugin;
    private final ShopManager shopManager;

    public FavoriteShopService(ZaminShopPlugin plugin, ShopManager shopManager) {
        this.plugin = plugin;
        this.shopManager = shopManager;
    }

    /** Resolves the accessible favorite entries in favorite order (no pagination). */
    public List<FavoriteEntry> resolveFavoriteRows(Player player) {
        List<FavoriteEntry> rows = new java.util.ArrayList<FavoriteEntry>();
        int limit = net.zaminmc.zaminshop.config.Settings.resolveFavoriteMenuLimit(player);
        for (FavoriteEntry entry : plugin.getFavoriteService().getEntries(player)) {
            Shop shop = shopManager.getShopById(entry.getShopId());
            if (shop == null || !shop.hasAccess(player) || shopManager.isShopWorldBlocked(player, shop)) {
                continue;
            }

            ShopItem item = shop.getShopItem(entry.getItemId());
            if (item == null || !shopManager.isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
                continue;
            }

            rows.add(entry);
            if (limit != Integer.MAX_VALUE && rows.size() >= limit) {
                break;
            }
        }
        return rows;
    }

}
