package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ShopPriceService {

    private final ZaminShopPlugin plugin;

    public ShopPriceService(ZaminShopPlugin plugin) {
        this.plugin = plugin;
    }

    public void applyShopLore(ItemStack itemStack, Player player, Shop shop, ShopItem shopItem, double buyPrice, double sellPrice) {
        ShopItemType itemType = shopItem.getType();
        ItemMeta itemMeta = itemStack.getItemMeta();
        List<String> loreFormat = getLoreFormat(itemType);

        if (loreFormat != null) {
            List<String> renderedLore = new ArrayList<>(loreFormat);
            String buyText = buyPrice <= 0.0D ? Settings.buyPriceForUnsellablePlaceholder : ChatUtils.formatCurrencyString(shop, buyPrice);
            String sellText = sellPrice <= 0.0D ? Settings.sellPriceForUnsellablePlaceholder : ChatUtils.formatCurrencyString(shop, sellPrice);
            removeHiddenPriceLines(renderedLore, buyPrice, sellPrice);

            Map<String, String> pricePlaceholders = new HashMap<>();
            pricePlaceholders.put("%buy%", buyText);
            pricePlaceholders.put("%sell%", sellText);

            for (int index = 0; index < renderedLore.size(); index++) {
                renderedLore.set(index, ChatUtils.fixColors(PlaceholderUtils.apply(player, renderedLore.get(index), pricePlaceholders)));
            }

            if (itemType == ShopItemType.PERMISSION) {
                applyPermissionOwnershipLore(renderedLore, player, shopItem);
            }

            if (shopItem.getBelowLore() != null && !shopItem.getBelowLore().isEmpty()) {
                List<String> extraLore = PlaceholderUtils.apply(player, shopItem.getBelowLore(), pricePlaceholders);
                renderedLore.addAll(ChatUtils.fixColors(extraLore));
            }

            if (itemMeta.hasLore()) {
                List<String> existingLore = itemMeta.getLore();
                existingLore.addAll(renderedLore);
                itemMeta.setLore(existingLore);
            } else {
                itemMeta.setLore(renderedLore);
            }
            itemStack.setItemMeta(itemMeta);
        }

        if (isItemBlockedByOverwatcher(shopItem)) {
            appendOverwatcherLore(itemStack);
        }
    }

    private List<String> getLoreFormat(ShopItemType itemType) {
        switch (itemType) {
            case ITEM:
                return Settings.shopItemLoreFormatItem;
            case PERMISSION:
                return Settings.shopItemLoreFormatPermission;
            case ENCHANTMENT:
                return Settings.shopItemLoreFormatEnchantment;
            case COMMAND:
                return Settings.shopItemLoreFormatCommand;
            default:
                return null;
        }
    }

    private void removeHiddenPriceLines(List<String> lore, double buyPrice, double sellPrice) {
        ListIterator<String> iterator = lore.listIterator();
        while (iterator.hasNext()) {
            String line = iterator.next();
            String normalizedLine = line.toLowerCase();
            if (Settings.hideBuyPriceForUnbuyable && buyPrice <= 0.0D && normalizedLine.contains("%buy%")) {
                iterator.remove();
                continue;
            }
            if (Settings.hideSellPriceForUnsellable && sellPrice <= 0.0D && isSellPriceLine(normalizedLine)) {
                iterator.remove();
            }
        }
    }

    private boolean isSellPriceLine(String normalizedLine) {
        return normalizedLine.contains("%sell%")
                || normalizedLine.contains("%sellall%")
                || normalizedLine.contains("sell-all")
                || normalizedLine.contains("sell all")
                || normalizedLine.contains("sellall");
    }

    private void applyPermissionOwnershipLore(List<String> lore, Player player, ShopItem shopItem) {
        boolean missingAnyPermission = true;
        for (ShopItemPermission permission : shopItem.getPermissions()) {
            if (permission.has(player)) {
                missingAnyPermission = false;
                break;
            }
        }

        if (missingAnyPermission) {
            if (!Lang.SHOP_PERMISSION_ALREADYOWNED.toString().isEmpty()) {
                for (int index = 0; index < lore.size(); index++) {
                    lore.set(index, lore.get(index).replace("%owned%", Lang.SHOP_PERMISSION_ALREADYOWNED.toString()));
                }
            }
            return;
        }

        ListIterator<String> iterator = lore.listIterator();
        while (iterator.hasNext()) {
            String line = iterator.next();
            if (!line.toLowerCase().contains("%owned%")) {
                continue;
            }
            if (Lang.SHOP_PERMISSION_NOTOWNED.toString().isEmpty()) {
                iterator.remove();
            } else {
                iterator.set(line.replace("%owned%", Lang.SHOP_PERMISSION_NOTOWNED.toString()));
            }
        }
    }

    private boolean isItemBlockedByOverwatcher(ShopItem item) {
        return plugin.getOverwatcherService() != null && plugin.getOverwatcherService().isItemBlocked(item);
    }

    private void appendOverwatcherLore(ItemStack itemStack) {
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return;
        }

        List<String> lore = itemMeta.hasLore() ? new ArrayList<>(itemMeta.getLore()) : new ArrayList<>();
        lore.add(Lang.MSG_OVERWATCHER_ITEM_DISABLED_LORE.toString());
        itemMeta.setLore(lore);
        itemStack.setItemMeta(itemMeta);
    }
}
