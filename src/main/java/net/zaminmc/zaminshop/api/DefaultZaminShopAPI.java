package net.zaminmc.zaminshop.api;

import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.stream.Collectors;
import net.zaminmc.zaminshop.bootstrap.ZaminShopRuntime;
import net.zaminmc.zaminshop.feature.shop.Shop;
import org.bukkit.entity.Player;

final class DefaultZaminShopAPI implements ZaminShopAPI {
    private final ShopManager shopManager = new DefaultShopManager();

    @Override
    public ShopManager getShopManager() {
        return this.shopManager;
    }

    @Override
    public void openShopDirectory(Player player) {
        ZaminShopRuntime.openShopDirectory(player);
    }

    @Override
    public void openShop(Player player, String shopId, int page) {
        ZaminShopRuntime.openShop(player, shopId, page);
    }

    private static final class DefaultShopManager implements ShopManager {
        @Override
        public Collection<ShopCategory> getShops() {
            if (ZaminShopRuntime.getPlugin() == null || !ZaminShopRuntime.getPlugin().getShopManager().areShopsLoaded()) {
                return Collections.emptyList();
            }

            return ZaminShopRuntime.getPlugin().getShopManager().getShops().stream()
                .map(DefaultShopCategory::new)
                .collect(Collectors.toList());
        }

        @Override
        public Optional<ShopCategory> getShop(String id) {
            Shop shop = ZaminShopRuntime.getShop(id);
            return shop == null ? Optional.empty() : Optional.of(new DefaultShopCategory(shop));
        }

        @Override
        public void openShopDirectory(Player player) {
            ZaminShopRuntime.openShopDirectory(player);
        }

        @Override
        public void openShop(Player player, String id, int page) {
            ZaminShopRuntime.openShop(player, id, page);
        }
    }
}


