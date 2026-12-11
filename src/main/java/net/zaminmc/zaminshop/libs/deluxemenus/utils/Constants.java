package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import com.google.common.collect.ImmutableMap;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.zaminmc.zaminshop.libs.deluxemenus.utils.VersionHelper;

public final class Constants {
    private Constants() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static final String MAIN_HAND = "main_hand";
    public static final String OFF_HAND = "off_hand";
    public static final String HELMET = "armor_helmet";
    public static final String CHESTPLATE = "armor_chestplate";
    public static final String LEGGINGS = "armor_leggings";
    public static final String BOOTS = "armor_boots";

    public static final List<String> PLAYER_ITEMS = Arrays.asList(MAIN_HAND, OFF_HAND, HELMET, CHESTPLATE, LEGGINGS, BOOTS);

    public static final String NAMED_HEAD_PREFIX = "head-";
    public static final String TEXTURE_HEAD_PREFIX = "texture-";
    public static final String BASE64_HEAD_PREFIX = "basehead-";
    public static final String HDB_HEAD_PREFIX = "hdb-";
    public static final String HEADDB_HEAD_PREFIX = "headdb-";

    public static final String NAMED_HEAD_TYPE = "namedhead";
    public static final String TEXTURE_HEAD_TYPE = "texture";
    public static final String BASE64_HEAD_TYPE = "basehead";
    public static final String HDB_HEAD_TYPE = "hdb";
    public static final String HEADDB_HEAD_TYPE = "headdb";

    public static final String STACK_PREFIX = "stack-";
    public static final String PLACEHOLDER_PREFIX = "placeholder-";
    public static final String WATER_BOTTLE = "water_bottle";

    /**
     * A map between a slot name and the method used to get that item from a player's inventory.
     * <p>
     * On 1.8.8 {@code PlayerInventory#getItemInMainHand()} / {@code #getItemInOffHand()} do not
     * exist, so the accessors for {@code main_hand} / {@code off_hand} are selected at class
     * init time: only the branch matching the running version is bootstrapped, meaning the
     * modern method references are never resolved on a legacy server.
     */
    public static final Map<String, Function<PlayerInventory, ItemStack>> INVENTORY_ITEM_ACCESSORS;

    static {
        final ImmutableMap.Builder<String, Function<PlayerInventory, ItemStack>> builder = ImmutableMap.builder();
        builder.put(HELMET, PlayerInventory::getHelmet);
        builder.put(CHESTPLATE, PlayerInventory::getChestplate);
        builder.put(LEGGINGS, PlayerInventory::getLeggings);
        builder.put(BOOTS, PlayerInventory::getBoots);
        if (VersionHelper.hasMainHand()) {
            builder.put(MAIN_HAND, PlayerInventory::getItemInMainHand);
            builder.put(OFF_HAND, PlayerInventory::getItemInOffHand);
        } else {
            // Legacy: the single held slot acts as the "main hand"; off-hand items do not exist.
            builder.put(MAIN_HAND, PlayerInventory::getItemInHand);
            builder.put(OFF_HAND, inventory -> new ItemStack(org.bukkit.Material.AIR));
        }
        INVENTORY_ITEM_ACCESSORS = builder.build();
    }
}
