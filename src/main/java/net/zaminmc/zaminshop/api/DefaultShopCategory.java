package net.zaminmc.zaminshop.api;

import java.util.Collection;
import java.util.stream.Collectors;
import net.zaminmc.zaminshop.feature.shop.Shop;

final class DefaultShopCategory implements ShopCategory {
    private final Shop shop;

    DefaultShopCategory(Shop shop) {
        this.shop = shop;
    }

    @Override
    public String getId() {
        return this.shop.getId();
    }

    @Override
    public String getDisplayName() {
        return this.shop.getName();
    }

    @Override
    public Collection<ShopItem> getItems() {
        return this.shop.getShopItems().stream()
            .map(DefaultShopItem::new)
            .collect(Collectors.toList());
    }
}


