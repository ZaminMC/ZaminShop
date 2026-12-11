package net.zaminmc.zaminshop.libs.deluxemenus.placeholder;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Seam between the embedded DeluxeMenus engine and the host plugin's own
 * placeholder resolution.
 * <p>
 * Upstream DeluxeMenus only ever resolved placeholders through PlaceholderAPI.
 * The embedded engine runs inside ZaminShop, whose menus additionally use
 * ZaminShop's internal context placeholders and {@code %zshop_*%} menu data
 * placeholders that must resolve without PlaceholderAPI being installed. The
 * host installs a resolver on {@code DeluxeMenusEngine} at startup; while one
 * is installed {@code StringUtils#replacePlaceholders} delegates to it and the
 * built-in PlaceholderAPI pass stays as the fallback for hosts that never
 * install a resolver, so engine behavior is unchanged for any other user of
 * the engine classes.
 */
public interface EnginePlaceholderResolver {

    /**
     * Resolves placeholders in the given text for the given viewer.
     *
     * @param player the viewer (never null when called from the engine)
     * @param input the raw text with placeholders
     * @return the resolved text; {@code null} lets the engine fall back to its
     *         own (PlaceholderAPI) resolution
     */
    @Nullable
    String resolve(@NotNull Player player, @NotNull String input);
}
