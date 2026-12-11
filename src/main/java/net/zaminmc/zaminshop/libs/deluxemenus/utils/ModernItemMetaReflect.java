package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Reflection bridge for ItemMeta APIs that exist on newer servers but are missing from
 * (a) the Spigot/Paper 1.20.4 API ZaminShop compiles against, or (b) legacy servers down
 * to 1.8.8 where loading the method reference would throw {@link NoSuchMethodError}.
 * <p>
 * Every helper degrades to a no-op (or {@code null}) when the API is unavailable, which is
 * semantically correct: the affected item components simply did not exist in those
 * Minecraft versions. Callers should still gate on the matching
 * {@link VersionHelper} flags so the reflective call is not attempted needlessly.
 */
public final class ModernItemMetaReflect {

    private ModernItemMetaReflect() {
        throw new AssertionError("Util classes should not be initialized");
    }

    /**
     * {@code ItemMeta#setHideTooltip(boolean)} - 1.20.5+.
     */
    public static void setHideTooltip(@NotNull final ItemMeta meta, final boolean value) {
        invokeVoid(meta, "setHideTooltip", new Class<?>[]{boolean.class}, value);
    }

    /**
     * {@code ItemMeta#setEnchantmentGlintOverride(boolean)} - 1.20.5+.
     */
    public static void setEnchantmentGlintOverride(@NotNull final ItemMeta meta, final boolean value) {
        invokeVoid(meta, "setEnchantmentGlintOverride", new Class<?>[]{boolean.class}, value);
    }

    /**
     * {@code ItemMeta#setRarity(ItemRarity)} - 1.20.5+. {@code org.bukkit.inventory.ItemRarity}
     * is not on the 1.20.4 compile classpath, so the enum is resolved reflectively.
     */
    public static void setRarity(@NotNull final ItemMeta meta, @NotNull final String rarityName) {
        try {
            final Class<?> rarityClass = Class.forName("org.bukkit.inventory.ItemRarity");
            final Object rarity = rarityClass.getMethod("valueOf", String.class).invoke(null, rarityName);
            ItemMeta.class.getMethod("setRarity", rarityClass).invoke(meta, rarity);
        } catch (final Throwable throwable) {
            // Rarity does not exist on this server; ignore.
        }
    }

    /**
     * {@code ItemMeta#setTooltipStyle(NamespacedKey)} - 1.21.2+.
     */
    public static void setTooltipStyle(@NotNull final ItemMeta meta, @NotNull final NamespacedKey key) {
        invokeVoid(meta, "setTooltipStyle", new Class<?>[]{NamespacedKey.class}, key);
    }

    /**
     * {@code ItemMeta#setItemModel(NamespacedKey)} - 1.21.2+.
     */
    public static void setItemModel(@NotNull final ItemMeta meta, @NotNull final NamespacedKey key) {
        invokeVoid(meta, "setItemModel", new Class<?>[]{NamespacedKey.class}, key);
    }

    /**
     * {@code ItemMeta#getCustomModelDataComponent()} - 1.21.4+.
     *
     * @return the component object, or {@code null} when the API is unavailable
     */
    public static @Nullable Object getCustomModelDataComponent(@NotNull final ItemMeta meta) {
        try {
            return ItemMeta.class.getMethod("getCustomModelDataComponent").invoke(meta);
        } catch (final Throwable throwable) {
            return null;
        }
    }

    /**
     * Checks whether a (reflectively obtained) Bukkit custom model data component has all
     * of its lists empty. Returns {@code true} for {@code null} (API unavailable).
     */
    public static boolean isCustomModelDataComponentEmpty(@Nullable final Object component) {
        if (component == null) {
            return true;
        }
        return getList(component, "getColors").isEmpty()
                && getList(component, "getFlags").isEmpty()
                && getList(component, "getFloats").isEmpty()
                && getList(component, "getStrings").isEmpty();
    }

    /**
     * Applies the wrapper values onto a (reflectively obtained) Bukkit custom model data
     * component. Empty wrapper lists are skipped, mirroring the upstream logic.
     */
    public static void applyCustomModelDataComponent(
            @NotNull final Object component,
            @Nullable final List<Object> colors,
            @Nullable final List<Boolean> flags,
            @Nullable final List<Float> floats,
            @Nullable final List<String> strings
    ) {
        if (colors != null && !colors.isEmpty()) {
            try {
                component.getClass().getMethod("setColors", List.class).invoke(component, colors);
            } catch (final Throwable ignored) {
            }
        }
        if (flags != null && !flags.isEmpty()) {
            try {
                component.getClass().getMethod("setFlags", List.class).invoke(component, flags);
            } catch (final Throwable ignored) {
            }
        }
        if (floats != null && !floats.isEmpty()) {
            try {
                component.getClass().getMethod("setFloats", List.class).invoke(component, floats);
            } catch (final Throwable ignored) {
            }
        }
        if (strings != null && !strings.isEmpty()) {
            try {
                component.getClass().getMethod("setStrings", List.class).invoke(component, strings);
            } catch (final Throwable ignored) {
            }
        }
    }

    /**
     * Reads a list property off a reflectively obtained component; never null.
     */
    @SuppressWarnings("unchecked")
    public static @NotNull <T> List<T> getList(@NotNull final Object component, @NotNull final String getter) {
        try {
            final Object result = component.getClass().getMethod(getter).invoke(component);
            if (result instanceof List) {
                return (List<T>) result;
            }
        } catch (final Throwable ignored) {
        }
        return java.util.Collections.emptyList();
    }

    /**
     * Reads the element at a list index off a reflectively obtained component; null when unavailable.
     */
    @SuppressWarnings("unchecked")
    public static @Nullable <T> T getListItem(@NotNull final Object component, @NotNull final String getter, final int index) {
        final List<T> list = getList(component, getter);
        if (index >= 0 && index < list.size()) {
            return list.get(index);
        }
        return null;
    }

    private static void invokeVoid(@NotNull final ItemMeta meta, @NotNull final String method,
                                   @NotNull final Class<?>[] parameterTypes, @Nullable final Object value) {
        try {
            ItemMeta.class.getMethod(method, parameterTypes).invoke(meta, value);
        } catch (final Throwable throwable) {
            // API not available on this server; ignore.
        }
    }
}
