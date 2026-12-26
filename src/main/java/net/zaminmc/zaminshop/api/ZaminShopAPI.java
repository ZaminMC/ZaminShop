package net.zaminmc.zaminshop.api;

import org.bukkit.entity.Player;

/**
 * Stable public entry point for addon developers.
 */
public interface ZaminShopAPI {
    ShopManager getShopManager();

    void openShopDirectory(Player player);

    void openShop(Player player, String shopId, int page);
}


