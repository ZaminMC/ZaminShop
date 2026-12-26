package net.zaminmc.zaminshop.libs.deluxemenus.listener;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import org.jetbrains.annotations.NotNull;

public abstract class Listener implements org.bukkit.event.Listener {
    protected final DeluxeMenusEngine plugin;

    public Listener(@NotNull final DeluxeMenusEngine plugin) {
        this.plugin = plugin;
    }

    public void register() {
        // The engine is not a Plugin itself; register under the host plugin so
        // Bukkit accepts the registration.
        this.plugin.getServer().getPluginManager().registerEvents(this, this.plugin.getHostPlugin());
    }
}
