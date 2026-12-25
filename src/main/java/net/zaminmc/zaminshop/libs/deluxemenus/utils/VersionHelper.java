package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.event.inventory.InventoryType;

/**
 * Class for detecting server version.
 *
 * @author Matt from triumph-gui
 */
public final class VersionHelper {

    // Main hand / off hand inventory accessors
    private static final int V1_9 = 10900;
    // ItemMeta#setUnbreakable
    private static final int V1_11 = 11100;
    // Damageable / BlockDataMeta / ArmorMeta style item meta interfaces, SHIELD material
    private static final int V1_13 = 11300;
    // EntityPickupItemEvent
    private static final int V1_12 = 11200;
    // PersistentDataContainer on Player / ItemMeta (PDC itself landed in 1.14; PDC#has(NamespacedKey) needs 1.16)
    private static final int V1_16 = 11600;
    // Paper PlayerProfile API (Bukkit.createProfile, OfflinePlayer#getPlayerProfile)
    private static final int V1_16_5 = 11605;
    // ItemMeta#setAttributeModifiers / ArmorTrim materials
    private static final int V1_17 = 11700;
    // org.bukkit.inventory.meta.trim types exist, Registry.TRIM_MATERIAL resolves
    private static final int V1_19_4 = 11904;
    // ItemMeta#setRarity / setHideTooltip / setEnchantmentGlintOverride
    private static final int V1_20_5 = 12005;
    // Sound / PatternType converted from enum to interface
    private static final int V1_21_3 = 12103;
    // Custom Model Data Component
    private static final int V1_21_4 = 12104;
    // Tooltip Style & Item Model
    private static final int V1_21_2 = 12102;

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

    /**
     * Chest-like container types by NAME, resolved lazily per server. Referencing the
     * enum constants directly in a static initializer crashes legacy servers:
     * {@code InventoryType.BARREL}/{@code LECTERN} (1.14) and {@code SHULKER_BOX}
     * (1.11) do not exist on 1.8.8-era servers, so {@code VersionHelper.<clinit>}
     * used to throw {@link NoSuchFieldError} before this class was usable at all.
     */
    private static final String[] CHEST_INVENTORY_TYPE_NAMES = {
            "BARREL", "CHEST", "CRAFTING", "CREATIVE", "ENDER_CHEST", "LECTERN",
            "MERCHANT", "SHULKER_BOX"
    };

    private static volatile List<InventoryType> CHEST_INVENTORY_TYPES = null;

    private static List<InventoryType> chestInventoryTypes() {
        List<InventoryType> resolved = CHEST_INVENTORY_TYPES;
        if (resolved == null) {
            final List<InventoryType> types = new ArrayList<>();
            for (final String name : CHEST_INVENTORY_TYPE_NAMES) {
                try {
                    types.add(InventoryType.valueOf(name));
                } catch (final IllegalArgumentException unknownOnLegacyServers) {
                    // Older servers (1.8.8) do not know newer container types; skip them.
                }
            }
            CHEST_INVENTORY_TYPES = resolved = types;
        }
        return resolved;
    }

    public static List<InventoryType> getValidInventoryTypes() {
        if (VALID_INVENTORY_TYPES != null) return VALID_INVENTORY_TYPES;

        final List<InventoryType> validInventoryTypes = new ArrayList<>();

        for (final InventoryType inventoryType : InventoryType.values()) {
            if (inventoryType != InventoryType.CHEST && chestInventoryTypes().contains(inventoryType)) continue;
            validInventoryTypes.add(inventoryType);
        }

        VALID_INVENTORY_TYPES = validInventoryTypes;
        return VALID_INVENTORY_TYPES;
    }

    /**
     * Gets the current server version as a monotonic number
     * ({@code major * 10000 + minor * 100 + patch}), for example
     * 1.8.8 → 10808, 1.16.5 → 11605, 1.21.10 → 12110, 26.4 → 260400.
     * The old "1.16.5 → 1165" scheme was not monotonic across the 1.8/1.9
     * boundary (1.8.8 became 188, wrongly passing every gate up to 1.19),
     * which made legacy servers classload modern Bukkit classes.
     */
    private static int getCurrentVersion() {
        // No need to cache since will only run once
        final int version = ServerVersionNumber.parse(Bukkit.getBukkitVersion());

        // Should never fail
        if (version < 0) throw new RuntimeException("Could not retrieve server version!");

        return version;
    }

}
