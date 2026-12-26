package net.zaminmc.zaminshop.api;

import org.bukkit.inventory.ItemStack;

/**
 * Public read-only shop item view.
 */
public interface ShopItem {
    String getId();

    ItemStack getItemStack();

    double getBuyPrice();

    double getSellPrice();
}


