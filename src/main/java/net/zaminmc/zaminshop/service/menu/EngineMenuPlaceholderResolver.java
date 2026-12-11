package net.zaminmc.zaminshop.service.menu;

import java.util.Collections;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.libs.deluxemenus.placeholder.EnginePlaceholderResolver;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderService;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderSurface;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Bridges the embedded DeluxeMenus engine's placeholder pipeline to ZaminShop.
 *
 * <p>Resolution order for engine menu text:</p>
 * <ol>
 *   <li>{@code %zshop_*%} menu data placeholders from
 *       {@link EngineMenuDataService#getPendingTrade}</li>
 *   <li>ZaminShop internal context placeholders (kebab-case, with or without
 *       the {@code zaminshop-} prefix) plus language-file placeholders through
 *       {@link PlaceholderService}</li>
 *   <li>PlaceholderAPI, when installed (already applied inside
 *       {@link PlaceholderService#applyTextSurface})</li>
 * </ol>
 *
 * <p>The engine only calls this resolver while it is installed on
 * {@code DeluxeMenusEngine}; uninstalling it restores the plain PlaceholderAPI
 * pass for any other user of the engine classes.</p>
 */
public final class EngineMenuPlaceholderResolver implements EnginePlaceholderResolver {

    private final ZaminShopPlugin plugin;
    private final EngineMenuDataService menuData;
    private final PlaceholderService placeholderService;

    public EngineMenuPlaceholderResolver(ZaminShopPlugin plugin, EngineMenuDataService menuData, PlaceholderService placeholderService) {
        this.plugin = plugin;
        this.menuData = menuData;
        this.placeholderService = placeholderService;
    }

    @Nullable
    @Override
    public String resolve(@NotNull Player player, @NotNull String input) {
        String output = this.menuData == null ? input : this.menuData.replaceZshopTokens(player, input);

        PlaceholderService service = this.resolveService();
        if (service == null) {
            return output;
        }

        return service.applyTextSurface(player, output, Collections.<String, String>emptyMap(), PlaceholderSurface.MENU_TEXT);
    }

    private PlaceholderService resolveService() {
        if (this.placeholderService != null) {
            return this.placeholderService;
        }

        return this.plugin == null ? null : this.plugin.getPlaceholderService();
    }
}
