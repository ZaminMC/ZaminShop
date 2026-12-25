package net.zaminmc.zaminshop.libs.deluxemenus.menu;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.CustomModelDataComponent;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.ModernItemMetaReflect;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.StringUtils;
import org.bukkit.Color;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

/**
 * 1.21.4+ CustomModelDataComponent support for menu items. This class must NEVER be
 * linked below 1.21.4: its local variables are typed
 * {@code org.bukkit.inventory.meta.components.CustomModelDataComponent}, and the
 * bytecode verifier resolves those stack-map frame types while linking even when every
 * runtime gate would skip the code — the type does not exist on 1.8.8-era servers, so
 * an eager reference anywhere in {@link MenuItem} would break the whole menu-item
 * class with {@link NoClassDefFoundError}. Call sites are short-circuited by
 * {@code VersionHelper.IS_CUSTOM_MODEL_DATA_COMPONENT}.
 */
final class MenuItemComponentSupport {

    private MenuItemComponentSupport() {
    }

    static void applyCustomModelDataComponent(
            final DeluxeMenusEngine plugin,
            final MenuHolder holder,
            final ItemMeta itemMeta,
            final Optional<CustomModelDataComponent> component
    ) {
        if (!component.isPresent()) {
            return;
        }

        final Object bukkitComponent = ModernItemMetaReflect.getCustomModelDataComponent(itemMeta);
        if (bukkitComponent == null) {
            return;
        }

        final CustomModelDataComponent unparsed = component.get();
        final List<Object> colors = unparsed.colors().isEmpty() ? null : new ArrayList<>();
        if (colors != null) {
            for (final String unparsedColor : unparsed.colors()) {
                final Color color = parseRGBColor(plugin, holder.setPlaceholdersAndArguments(unparsedColor));
                if (color != null) {
                    colors.add(color);
                }
            }
        }
        final List<Boolean> flags = unparsed.flags().isEmpty() ? null : new ArrayList<>();
        if (flags != null) {
            for (final String unparsedFlag : unparsed.flags()) {
                flags.add(Boolean.parseBoolean(holder.setPlaceholdersAndArguments(unparsedFlag)));
            }
        }
        final List<Float> floats = unparsed.floats().isEmpty() ? null : new ArrayList<>();
        if (floats != null) {
            for (final String unparsedFloat : unparsed.floats()) {
                try {
                    floats.add(Float.parseFloat(holder.setPlaceholdersAndArguments(unparsedFloat)));
                } catch (final NumberFormatException ignored) {
                }
            }
        }
        final List<String> strings = unparsed.strings().isEmpty() ? null : new ArrayList<>();
        if (strings != null) {
            for (final String unparsedString : unparsed.strings()) {
                strings.add(holder.setPlaceholdersAndArguments(unparsedString));
            }
        }
        ModernItemMetaReflect.applyCustomModelDataComponent(bukkitComponent, colors, flags, floats, strings);
    }

    /** Mirrors MenuItem#parseRGBColor, including its invalid-input debug warning. */
    private static Color parseRGBColor(final DeluxeMenusEngine plugin, final String input) {
        final Color color = StringUtils.parseRGBColor(input);
        if (color == null) {
            plugin.debug(
                    DebugLevel.HIGHEST,
                    Level.WARNING,
                    "Invalid RGB color found: " + input
            );
        }
        return color;
    }
}
