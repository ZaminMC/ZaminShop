package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import org.bukkit.Sound;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SoundUtils {

    /**
     * Resolves a sound from either a legacy enum constant name ({@code ENTITY_PLAYER_LEVELUP})
     * or a namespaced key ({@code entity.player.levelup},
     * {@code minecraft:entity.player.levelup}).
     * <p>
     * Below 1.21.3 Bukkit {@code Sound} is an enum, so {@code valueOf(...)} is used and the
     * Registry path is never touched ({@code org.bukkit.Registry} does not exist on old
     * servers). On 1.21.3+ the enum conversion turns {@code valueOf} into an interface
     * method reference that throws {@link IncompatibleClassChangeError}, so the registry
     * path from {@link RegistryUtils} is used instead.
     *
     * @return the sound, or {@code null} if no sound matches
     */
    public static @Nullable Sound getSound(@NotNull final String name) {
        if (!VersionHelper.HAS_INTERFACE_SOUND) {
            try {
                return Sound.valueOf(name);
            } catch (final IllegalArgumentException exception) {
                return null;
            }
        }
        return RegistryUtils.byNameOrKey(org.bukkit.Registry.SOUNDS, name);
    }
}
