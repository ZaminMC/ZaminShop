package net.zaminmc.zaminshop.api;

import java.util.Collection;

/**
 * Public read-only shop category view.
 */
public interface ShopCategory {
    String getId();

    String getDisplayName();

    Collection<ShopItem> getItems();
}


