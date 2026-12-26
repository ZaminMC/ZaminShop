package net.zaminmc.zaminshop.libs.deluxemenus.dupe;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.dupe.marker.ItemMarker;
import net.zaminmc.zaminshop.libs.deluxemenus.dupe.marker.impl.NBTMenuItemMarker;
import net.zaminmc.zaminshop.libs.deluxemenus.dupe.marker.impl.PDCMenuItemMarker;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.VersionHelper;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Pattern;

/**
 * Mark inventory items created by DeluxeMenusEngine to prevent duplication. Marked items will be removed from all inventories
 * except the one they were created in.
 * <p>
 * The backing marker implementation is selected by server version: PDC-based on 1.16+,
 * item-nbt-api based below that (the PDC class is never loaded on legacy servers).
 */
public class MenuItemMarker implements ItemMarker {

    private final static String DEFAULT_MARK = "DM";
    private final static Pattern MARK_PATTERN = Pattern.compile("^[a-zA-Z0-9]+$");
    private final ItemMarker marker;
    private final String mark;

    public MenuItemMarker(@NotNull final DeluxeMenusEngine plugin) {
        this(plugin, DEFAULT_MARK);
    }

    public MenuItemMarker(@NotNull final DeluxeMenusEngine plugin, @NotNull final String mark) {
        this.mark = DEFAULT_MARK.equals(mark) || MARK_PATTERN.matcher(mark).matches() ? mark : DEFAULT_MARK;
        marker = VersionHelper.IS_PDC_AVAILABLE
                ? new PDCMenuItemMarker(plugin, this.mark)
                : new NBTMenuItemMarker(plugin, this.mark);
    }

    @Override
    public @NotNull ItemStack mark(@NotNull final ItemStack itemStack) {
        return marker.mark(itemStack);
    }

    @Override
    public @NotNull ItemStack unmark(@NotNull final ItemStack itemStack) {
        return marker.unmark(itemStack);
    }

    @Override
    public boolean isMarked(@NotNull final ItemStack itemStack) {
        return marker.isMarked(itemStack);
    }

    public @NotNull String getMark() {
        return mark;
    }
}
