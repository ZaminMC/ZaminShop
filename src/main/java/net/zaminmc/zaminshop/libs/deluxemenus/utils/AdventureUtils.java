package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.chat.ComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Legacy replacement for the upstream Adventure-based text utility.
 * <p>
 * ZaminShop must run on Spigot 1.8.8, where any loaded class referencing
 * {@code net.kyori.adventure} types fails to link. This shim therefore keeps the public
 * entry points the engine used, but works purely with legacy strings and the
 * bungeecord-chat {@link BaseComponent} API ({@code Player#spigot()#sendMessage} exists on
 * every supported Spigot version from 1.8.8 onwards).
 */
public final class AdventureUtils {

    private AdventureUtils() {
        throw new AssertionError("Util classes should not be initialized");
    }

    /**
     * Sends a legacy JSON chat message ({@code [json]} / {@code [jsonbroadcast]} actions).
     * Falls back to the raw text when the payload is not valid component JSON.
     */
    public static void sendJson(@NotNull final CommandSender sender, @NotNull final String json) {
        if (!(sender instanceof Player)) {
            // The console has no component channel on legacy servers; send the plain text.
            sender.sendMessage(json);
            return;
        }

        final Player player = (Player) sender;
        try {
            final BaseComponent[] components = ComponentSerializer.parse(json);
            player.spigot().sendMessage(components);
        } catch (final Exception exception) {
            player.sendMessage(json);
        }
    }

    /**
     * Sends a message to every online player. The console is deliberately not included.
     * The message is expected to already carry translated legacy section color codes
     * (see {@link StringUtils#legacyColor(String)}).
     */
    public static void broadcast(@NotNull final String message) {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
        }
    }

    /**
     * Broadcasts a legacy JSON chat message to every online player.
     */
    public static void broadcastJson(@NotNull final String json) {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            sendJson(player, json);
        }
    }

    /**
     * Convenience helper for building clickable JSON payloads from legacy text when a
     * caller needs a plain component. Returns {@code null} when {@code text} is empty.
     */
    public static @NotNull BaseComponent[] legacyTextToComponents(@NotNull final String text) {
        return TextComponent.fromLegacyText(text, net.md_5.bungee.api.ChatColor.WHITE);
    }
}
