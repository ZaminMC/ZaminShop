package net.zaminmc.zaminshop.util;

import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Compatibility facade for older ZaminShop call sites.
 *
 * @deprecated Use the focused item services directly.
 */
@Deprecated
public final class ItemUtils {

    private ItemUtils() {
    }

    public static ItemStack loadSimpleItemStack(String materialName) {
        return ItemStackFactory.loadSimpleItemStack(materialName);
    }

    public static ItemStack loadItemStackFromConfig(ConfigurationSection rootConfig, String path) {
        return ItemStackFactory.loadItemStackFromConfig(rootConfig, path);
    }

    public static ItemStack loadItemStackFromSection(ConfigurationSection itemConfig, String path) {
        return ItemStackFactory.loadItemStackFromSection(itemConfig, path);
    }

    public static ItemStack applyViewerPlaceholders(Player player, ItemStack itemStack) {
        return ItemDisplayFormatter.applyViewerPlaceholders(player, itemStack);
    }

    public static ItemStack applyViewerPlaceholders(Player player, ItemStack itemStack, Map<String, String> placeholders) {
        return ItemDisplayFormatter.applyViewerPlaceholders(player, itemStack, placeholders);
    }

    public static String formatItemName(ItemStack itemStack, Player player) {
        return ItemDisplayFormatter.formatItemName(itemStack, player);
    }

    public static boolean compareItemStacks(
            ItemStack firstItem,
            ItemStack secondItem,
            boolean compareMeta,
            boolean compareModel,
            boolean compareDamage,
            boolean compareNbt
    ) {
        return ItemComparisonService.compare(firstItem, secondItem, compareMeta, compareModel, compareDamage, compareNbt);
    }

    public static boolean compareItemStacks(
            ItemStack firstItem,
            ItemStack secondItem,
            boolean compareMeta,
            boolean compareModel,
            boolean compareDamage,
            boolean compareNbt,
            boolean comparePotion
    ) {
        return ItemComparisonService.compare(
                firstItem,
                secondItem,
                compareMeta,
                compareModel,
                compareDamage,
                compareNbt,
                comparePotion
        );
    }

    public static boolean compareItemStacksIgnoringDisplayText(
            ItemStack firstItem,
            ItemStack secondItem,
            boolean compareMeta,
            boolean compareModel,
            boolean compareDamage,
            boolean compareNbt,
            boolean compareRepairCost,
            boolean comparePotion
    ) {
        return compareItemStacks(
                stripDisplayText(firstItem),
                stripDisplayText(secondItem),
                compareMeta,
                compareModel,
                compareDamage,
                compareNbt,
                compareRepairCost,
                comparePotion
        );
    }

    public static ItemStack stripDisplayText(ItemStack itemStack) {
        if (itemStack == null) {
            return null;
        }

        ItemStack copy = itemStack.clone();
        if (!copy.hasItemMeta()) {
            return copy;
        }

        ItemMeta meta = copy.getItemMeta();
        if (meta == null) {
            return copy;
        }

        if (meta.hasDisplayName()) {
            meta.setDisplayName(null);
        }
        if (meta.hasLore()) {
            meta.setLore(null);
        }
        copy.setItemMeta(meta);
        return copy;
    }

    public static boolean compareItemStacksForStacking(ItemStack firstItem, ItemStack secondItem) {
        return ItemComparisonService.compareForStacking(firstItem, secondItem);
    }

    public static boolean compareItemStacks(
            ItemStack firstItem,
            ItemStack secondItem,
            boolean compareMeta,
            boolean compareModel,
            boolean compareDamage,
            boolean compareNbt,
            boolean compareRepairCost,
            boolean comparePotion
    ) {
        return ItemComparisonService.compare(
                firstItem,
                secondItem,
                compareMeta,
                compareModel,
                compareDamage,
                compareNbt,
                compareRepairCost,
                comparePotion
        );
    }

    public static boolean canApplyEnchantment(ItemStack itemStack, Enchantment enchantment, boolean allowLevelIncrease) {
        return ItemMetadataService.canApplyEnchantment(itemStack, enchantment, allowLevelIncrease);
    }

    public static ItemStack stripItemMeta(ItemStack itemStack) {
        return ItemMetadataService.stripItemMeta(itemStack);
    }

    public static boolean isSpawner(ItemStack itemStack) {
        return ItemMetadataService.isSpawner(itemStack);
    }

    public static boolean isFirework(ItemStack itemStack) {
        return ItemMetadataService.isFirework(itemStack);
    }

    public static boolean isFireworkStar(ItemStack itemStack) {
        return ItemMetadataService.isFireworkStar(itemStack);
    }

    public static boolean isBanner(ItemStack itemStack) {
        return ItemMetadataService.isBanner(itemStack);
    }

    public static boolean isPlayerHead(ItemStack itemStack) {
        return ItemMetadataService.isPlayerHead(itemStack);
    }

    public static boolean isSpawnEgg(ItemStack itemStack) {
        return ItemMetadataService.isSpawnEgg(itemStack);
    }

    public static boolean isShield(ItemStack itemStack) {
        return ItemMetadataService.isShield(itemStack);
    }

    public static boolean isGoatHorn(ItemStack itemStack) {
        return ItemMetadataService.isGoatHorn(itemStack);
    }

    public static boolean isArmorPiece(ItemStack itemStack) {
        return ItemMetadataService.isArmorPiece(itemStack);
    }
}
