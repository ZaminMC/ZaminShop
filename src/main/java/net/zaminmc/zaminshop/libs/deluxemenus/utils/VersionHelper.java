package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import com.google.common.primitives.Ints;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.event.inventory.InventoryType;

/**
 * Class for detecting server version.
 *
 * @author Matt from triumph-gui
 */
public final class VersionHelper {

    // Main hand / off hand inventory accessors
    private static final int V1_9 = 1_9;
    // ItemMeta#setUnbreakable
    private static final int V1_11 = 1_11;
    // Damageable / BlockDataMeta / ArmorMeta style item meta interfaces, SHIELD material
    private static final int V1_13 = 1_13;
    // EntityPickupItemEvent
    private static final int V1_12 = 1_12;
    // PersistentDataContainer on Player / ItemMeta (PDC itself landed in 1.14; PDC#has(NamespacedKey) needs 1.16)
    private static final int V1_16 = 1_16;
    // Paper PlayerProfile API (Bukkit.createProfile, OfflinePlayer#getPlayerProfile)
    private static final int V1_16_5 = 1_16_5;
    // ItemMeta#setAttributeModifiers / ArmorTrim materials
    private static final int V1_17 = 1_17;
    // org.bukkit.inventory.meta.trim types exist, Registry.TRIM_MATERIAL resolves
    private static final int V1_19_4 = 1_19_4;
    // ItemMeta#setRarity / setHideTooltip / setEnchantmentGlintOverride
    private static final int V1_20_5 = 1_20_5;
    // Sound / PatternType converted from enum to interface
    private static final int V1_21_3 = 1_21_3;
    // Custom Model Data Component
    private static final int V1_21_4 = 1_21_4;
    // Tooltip Style & Item Model
    private static final int V1_21_2 = 1_21_2;

    public static final int CURRENT_VERSION = getCurrentVersion();

    /**
     * Checks if the current version includes the setTooltipStyle and setItemModel
     */
    public static final boolean HAS_TOOLTIP_STYLE = CURRENT_VERSION >= V1_21_2;

    public static final boolean IS_CUSTOM_MODEL_DATA_COMPONENT = CURRENT_VERSION >= V1_21_4;

    /**
     * Bukkit {@code Sound} and {@code PatternType} are still enums below this version, so
     * {@code valueOf(...)} is safe and the Registry path (which can throw
     * {@link IncompatibleClassChangeError} against an enum) must not be used.
     */
    public static final boolean HAS_INTERFACE_SOUND = CURRENT_VERSION >= V1_21_3;
    public static final boolean HAS_INTERFACE_PATTERN_TYPE = CURRENT_VERSION >= V1_20_5;

    /**
     * {@code ItemMeta#hasCustomModelData()} / {@code #getCustomModelData()} need 1.14+.
     */
    public static final boolean HAS_CUSTOM_MODEL_DATA = CURRENT_VERSION >= V1_13;

    /**
     * PersistentDataContainer is required for item marking and player meta. The marker and
     * meta handler are never loaded below this version.
     */
    public static final boolean IS_PDC_AVAILABLE = CURRENT_VERSION >= V1_16;

    /**
     * Paper's {@code PlayerProfile} API used by {@code SkullUtils}; head hooks are only
     * registered on servers that provide it.
     */
    public static boolean hasPaperProfileApi() {
        return CURRENT_VERSION >= V1_16_5;
    }

    public static boolean hasMainHand() {
        return CURRENT_VERSION >= V1_9;
    }

    public static boolean hasUnbreakableMeta() {
        return CURRENT_VERSION >= V1_11;
    }

    public static boolean hasModernItemMetaInterfaces() {
        return CURRENT_VERSION >= V1_13;
    }

    public static boolean hasPickupItemEvent() {
        return CURRENT_VERSION >= V1_12;
    }

    public static boolean hasAttributeModifiers() {
        return CURRENT_VERSION >= V1_17;
    }

    public static boolean hasArmorTrim() {
        return CURRENT_VERSION >= V1_19_4;
    }

    public static boolean hasModernItemProperties() {
        return CURRENT_VERSION >= V1_20_5;
    }

    /**
     * Paper's {@code Bukkit.getCommandMap()} / {@code CommandMap#getKnownCommands()}.
     */
    public static boolean hasCommandMapAccess() {
        return CURRENT_VERSION >= V1_13;
    }

    private static List<InventoryType> VALID_INVENTORY_TYPES = null;

    private static final List<InventoryType> CHEST_INVENTORY_TYPES = Arrays.asList(
            InventoryType.BARREL,
            InventoryType.CHEST,
            InventoryType.CRAFTING,
            InventoryType.CREATIVE,
            InventoryType.ENDER_CHEST,
            InventoryType.LECTERN,
            InventoryType.MERCHANT,
            InventoryType.SHULKER_BOX
    );

    public static List<InventoryType> getValidInventoryTypes() {
        if (VALID_INVENTORY_TYPES != null) return VALID_INVENTORY_TYPES;

        final List<InventoryType> validInventoryTypes = new ArrayList<>();

        for (final InventoryType inventoryType : InventoryType.values()) {
            if (inventoryType != InventoryType.CHEST && CHEST_INVENTORY_TYPES.contains(inventoryType)) continue;
            validInventoryTypes.add(inventoryType);
        }

        VALID_INVENTORY_TYPES = validInventoryTypes;
        return VALID_INVENTORY_TYPES;
    }

    /**
     * Gets the current server version
     *
     * @return A protocol like number representing the version, for example 1.16.5 - 1165
     */
    private static int getCurrentVersion() {
        // No need to cache since will only run once
        final Matcher matcher = Pattern.compile("(?<version>\\d+\\.\\d+)(?<patch>\\.\\d+)?").matcher(Bukkit.getBukkitVersion());

        final StringBuilder stringBuilder = new StringBuilder();
        if (matcher.find()) {
            stringBuilder.append(matcher.group("version").replace(".", ""));
            final String patch = matcher.group("patch");
            if (patch == null) stringBuilder.append("0");
            else stringBuilder.append(patch.replace(".", ""));
        }

        //noinspection UnstableApiUsage
        final Integer version = Ints.tryParse(stringBuilder.toString());

        // Should never fail
        if (version == null) throw new RuntimeException("Could not retrieve server version!");

        return version;
    }

}
