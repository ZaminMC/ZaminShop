package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;

public class RecentPurchaseService {

    private final ZaminShopPlugin plugin;
    private final ShopManager shopManager;

    public RecentPurchaseService(ZaminShopPlugin plugin, ShopManager shopManager) {
        this.plugin = plugin;
        this.shopManager = shopManager;
    }

}
