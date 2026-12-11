package net.zaminmc.zaminshop.libs.deluxemenus.events;

import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

public class DeluxeMenusOpenMenuEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final MenuHolder holder;

    public DeluxeMenusOpenMenuEvent(Player player, MenuHolder holder) {
        super(player);
        this.holder = holder;
    }

    public MenuHolder getHolder() {
        return holder;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
