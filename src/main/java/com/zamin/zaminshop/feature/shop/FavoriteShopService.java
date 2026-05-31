package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.ConfiguredListMenu;
import com.zamin.zaminshop.gui.menu.FavoritesSession;
import com.zamin.zaminshop.service.favorite.FavoriteEntry;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class FavoriteShopService {

    private final ZaminShopPlugin plugin;
    private final ShopManager shopManager;

    public FavoriteShopService(ZaminShopPlugin plugin, ShopManager shopManager) {
        this.plugin = plugin;
        this.shopManager = shopManager;
    }

    public Inventory renderFavorites(Player player, FavoritesSession session) {
        List<FavoriteEntry> entries = plugin.getFavoriteService().getEntries(player.getUniqueId());
        List<ConfiguredListMenu.Entry> results = new ArrayList<>();

        for (FavoriteEntry entry : entries) {
            Shop shop = shopManager.getShopById(entry.getShopId());
            if (shop == null || !shop.hasAccess(player) || shopManager.isShopWorldBlocked(player, shop)) {
                continue;
            }

            ShopItem item = shop.getShopItem(entry.getItemId());
            if (item == null || !shopManager.isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
                continue;
            }

            results.add(new ConfiguredListMenu.Entry(item, null));
        }

        return new ConfiguredListMenu(plugin, ConfiguredListMenu.Kind.FAVORITES,
                shopManager.resolveListMenuDefinition("favorites", plugin.getConfigFavoritesMenu()))
                .render(player, session, results);
    }
}
