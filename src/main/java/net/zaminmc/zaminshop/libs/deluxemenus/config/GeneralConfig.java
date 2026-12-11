package net.zaminmc.zaminshop.libs.deluxemenus.config;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import org.jetbrains.annotations.NotNull;

/**
 * Engine-owned settings for the embedded DeluxeMenus engine. Unlike upstream the
 * engine has no plugin config.yml of its own: the values come from the engine
 * configuration file owned by the engine ({@code gui/deluxemenus/config.yml}
 * inside the host data folder). Only the options still used by the engine remain
 * (debug level, ephemeral cooldown cap, italic suppression); the update checker
 * and menus-list options were deleted along with their features.
 */
public class GeneralConfig {
    private final DeluxeMenusEngine plugin;

    private DebugLevel debugLevel = getDefaultDebugLevel();
    private int maxEphemeralCooldownSeconds = -1;
    private boolean suppressDefaultItalics = true;

    public GeneralConfig(final @NotNull DeluxeMenusEngine plugin) {
        this.plugin = plugin;
    }

    public void load() {
        debugLevel = loadDebugLevel();
        maxEphemeralCooldownSeconds = plugin.getConfig().getInt("max_ephemeral_cooldown_seconds", maxEphemeralCooldownSeconds);
        suppressDefaultItalics = plugin.getConfig().getBoolean("suppress_default_italics", true);
    }

    public void reload() {
        plugin.reloadConfig();
        load();
    }

    public DebugLevel debugLevel() {
        return debugLevel;
    }

    /**
     * The longest duration the {@code [ephemeralcooldown]} action is allowed to set, in seconds.
     * A value of zero or less means there is no maximum.
     */
    public int maxEphemeralCooldownSeconds() {
        return maxEphemeralCooldownSeconds;
    }

    public boolean suppressDefaultItalics() {
        return suppressDefaultItalics;
    }

    private @NotNull DebugLevel loadDebugLevel() {
        String configDebugLevel = plugin.getConfig().getString("debug", "LOW");

        if (configDebugLevel.equalsIgnoreCase("true")) {
            configDebugLevel = "LOWEST";
            plugin.getConfig().set("debug", "LOWEST");
        }

        if (configDebugLevel.equalsIgnoreCase("false")) {
            configDebugLevel = "HIGHEST";
            plugin.getConfig().set("debug", "HIGHEST");
        }

        final DebugLevel debugLevel = DebugLevel.getByName(configDebugLevel);
        return debugLevel == null ? getDefaultDebugLevel() : debugLevel;
    }

    private DebugLevel getDefaultDebugLevel() {
        return DebugLevel.LOW;
    }
}
