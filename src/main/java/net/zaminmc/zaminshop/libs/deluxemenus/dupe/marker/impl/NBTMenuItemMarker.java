package net.zaminmc.zaminshop.libs.deluxemenus.dupe.marker.impl;

import de.tr7zw.changeme.nbtapi.NBTItem;
import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.dupe.marker.ItemMarker;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Legacy-safe item marker used on servers below 1.16 where the Bukkit
 * {@code PersistentDataContainer} API is unavailable. It relies on ZaminShop's shaded
 * item-nbt-api, which supports all versions down to 1.8.8. The class is only ever
 * instantiated by {@code MenuItemMarker} when the runtime version check fails for
 * {@link PDCMenuItemMarker}.
 */
public class NBTMenuItemMarker implements ItemMarker {

    private final String mark;

    public NBTMenuItemMarker(@NotNull final DeluxeMenusEngine plugin, @NotNull final String mark) {
        this.mark = mark;
    }

    @Override
    public @NotNull ItemStack mark(@NotNull final ItemStack itemStack) {
        final NBTItem nbt = new NBTItem(itemStack);
        nbt.setByte(mark, (byte) 1);
        return nbt.getItem();
    }

    @Override
    public @NotNull ItemStack unmark(@NotNull final ItemStack itemStack) {
        final NBTItem nbt = new NBTItem(itemStack);
        nbt.removeKey(mark);
        return nbt.getItem();
    }

    @Override
    public boolean isMarked(@NotNull final ItemStack itemStack) {
        final NBTItem nbt = new NBTItem(itemStack, true);
        return nbt.hasKey(mark);
    }
}
