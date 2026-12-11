package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopItemLookupService {

    public List<ShopItem> findAll(Player player, Collection<Shop> shops, ItemStack itemStack) {
        List<ShopItem> matchingItems = new ArrayList<>();
        for (Shop shop : shops) {
            if (shop.hasAccess(player)) {
                matchingItems.addAll(shop.findShopItems(player, itemStack));
            }
        }
        return matchingItems;
    }

    public ShopItem find(Player player, Collection<Shop> shops, ItemStack itemStack, boolean compareStackSize) {
        if (Settings.sellAllFindMaxSellPrice) {
            return findHighestSellPrice(player, shops, itemStack, compareStackSize);
        }

        for (Shop shop : shops) {
            if (!shop.hasAccess(player)) {
                continue;
            }

            ShopItem matchedItem = shop.findShopItem(player, itemStack, compareStackSize);
            if (matchedItem != null) {
                return matchedItem;
            }
        }
        return null;
    }

    public ShopItem find(Collection<Shop> shops, ItemStack itemStack, boolean compareStackSize) {
        if (Settings.sellAllFindMaxSellPrice) {
            ShopItem bestMatch = null;
            for (Shop shop : shops) {
                ShopItem matchedItem = shop.findShopItem(itemStack, compareStackSize);
                if (matchedItem != null && (bestMatch == null || bestMatch.getSellPrice() < matchedItem.getSellPrice())) {
                    bestMatch = matchedItem;
                }
            }
            return bestMatch;
        }

        for (Shop shop : shops) {
            ShopItem matchedItem = shop.findShopItem(itemStack, compareStackSize);
            if (matchedItem != null) {
                return matchedItem;
            }
        }
        return null;
    }

    private ShopItem findHighestSellPrice(Player player, Collection<Shop> shops, ItemStack itemStack, boolean compareStackSize) {
        ShopItem bestMatch = null;
        double bestSellPrice = 0.0D;
        for (Shop shop : shops) {
            if (!shop.hasAccess(player)) {
                continue;
            }

            ShopItem matchedItem = shop.findShopItem(player, itemStack, compareStackSize);
            if (matchedItem == null) {
                continue;
            }

            double sellPrice = matchedItem.getSellPrice(player);
            if (bestMatch == null || bestSellPrice < sellPrice) {
                bestMatch = matchedItem;
                bestSellPrice = sellPrice;
            }
        }
        return bestMatch;
    }
}
