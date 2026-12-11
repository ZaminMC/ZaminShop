package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.ConfiguredListMenu;
import net.zaminmc.zaminshop.gui.menu.RecentTransactionsSession;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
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
        List<RecentTransactionEntry> entries = plugin.getRecentTransactionService().getEntries(player);
        List<ConfiguredListMenu.Entry> resolvedEntries = new ArrayList<>();
        int limit = Settings.resolveRecentMenuLimit(player);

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
            if (limit != Integer.MAX_VALUE && resolvedEntries.size() >= limit) {
                break;
            }
        }

        return new ConfiguredListMenu(plugin, ConfiguredListMenu.Kind.RECENT,
                shopManager.resolveListMenuDefinition("recent"))
                .render(player, session, resolvedEntries);
    }
}
