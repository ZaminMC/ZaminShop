package net.zaminmc.zaminshop.api;

import java.util.Collection;
import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * Public shop access facade.
 */
public interface ShopManager {
    Collection<ShopCategory> getShops();

    Optional<ShopCategory> getShop(String id);

    void openShopDirectory(Player player);

    void openShop(Player player, String id, int page);
}


