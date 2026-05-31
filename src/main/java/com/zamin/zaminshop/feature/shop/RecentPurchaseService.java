package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.ConfiguredListMenu;
import com.zamin.zaminshop.gui.menu.RecentTransactionsSession;
import com.zamin.zaminshop.service.recent.RecentTransactionEntry;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class RecentPurchaseService {

    private final ZaminShopPlugin plugin;
    private final ShopManager shopManager;

    public RecentPurchaseService(ZaminShopPlugin plugin, ShopManager shopManager) {
        this.plugin = plugin;
        this.shopManager = shopManager;
    }

    public Inventory renderRecentTransactions(Player player, RecentTransactionsSession session) {
        List<RecentTransactionEntry> entries = plugin.getRecentTransactionService().getEntries(player.getUniqueId());
        List<ConfiguredListMenu.Entry> resolvedEntries = new ArrayList<>();

        for (RecentTransactionEntry entry : entries) {
            Shop shop = shopManager.getShopById(entry.getShopId());
            if (shop == null || !shop.hasAccess(player) || shopManager.isShopWorldBlocked(player, shop)) {
                continue;
            }

            ShopItem item = shop.getShopItem(entry.getItemId());
            if (item == null || !shopManager.isSearchableItemType(item) || !shop.hasAccessToItem(player, item, false)) {
                continue;
            }

            resolvedEntries.add(new ConfiguredListMenu.Entry(item, entry));
            if (resolvedEntries.size() >= Settings.recentMenuMaxRecordsPerPlayer) {
                break;
            }
        }

        return new ConfiguredListMenu(plugin, ConfiguredListMenu.Kind.RECENT,
                shopManager.resolveListMenuDefinition("recent", plugin.getConfigRecentMenu()))
                .render(player, session, resolvedEntries);
    }
}
