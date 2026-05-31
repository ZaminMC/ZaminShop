package com.zamin.zaminshop.api;

final class DefaultShopItem implements ShopItem {
    private final com.zamin.zaminshop.feature.shop.item.ShopItem item;

    DefaultShopItem(com.zamin.zaminshop.feature.shop.item.ShopItem item) {
        this.item = item;
    }

    @Override
    public String getId() {
        return this.item.getId();
    }

    @Override
    public org.bukkit.inventory.ItemStack getItemStack() {
        return this.item.getItem();
    }

    @Override
    public double getBuyPrice() {
        return this.item.getBuyPrice();
    }

    @Override
    public double getSellPrice() {
        return this.item.getSellPrice();
    }
}


