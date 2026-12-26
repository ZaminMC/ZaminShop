package net.zaminmc.zaminshop.libs.deluxemenus.menu;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.MenuItemOptions;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.RegistryUtils;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

import java.util.Optional;
import java.util.logging.Level;

/**
 * 1.19.4+ armor trim support for menu items. This class must NEVER be linked below
 * 1.19.4: its local variables are typed {@code TrimMaterial}/{@code TrimPattern}/
 * {@code ArmorTrim}/{@code ArmorMeta}, and the bytecode verifier resolves those
 * stack-map frame types while linking even when every runtime gate would skip the
 * code — those types do not exist on 1.8.8-era servers, so an eager reference anywhere
 * in {@link MenuItem} would break the whole menu-item class with
 * {@link NoClassDefFoundError}. Call sites are short-circuited by
 * {@code VersionHelper#hasArmorTrim()}.
 */
final class MenuItemArmorTrimSupport {

    private MenuItemArmorTrimSupport() {
    }

    static void applyTrim(
            final DeluxeMenusEngine plugin,
            final MenuHolder holder,
            final ItemStack itemStack,
            final ItemMeta itemMeta,
            final MenuItemOptions options
    ) {
        final Optional<String> trimMaterialName = options.trimMaterial();
        final Optional<String> trimPatternName = options.trimPattern();

        if (trimMaterialName.isPresent() && trimPatternName.isPresent()) {
            final TrimMaterial trimMaterial = RegistryUtils.byNameOrKey(org.bukkit.Registry.TRIM_MATERIAL, holder.setPlaceholdersAndArguments(trimMaterialName.get()));
            final TrimPattern trimPattern = RegistryUtils.byNameOrKey(org.bukkit.Registry.TRIM_PATTERN, holder.setPlaceholdersAndArguments(trimPatternName.get()));

            if (trimMaterial != null && trimPattern != null) {
                final ArmorTrim armorTrim = new ArmorTrim(trimMaterial, trimPattern);
                final ArmorMeta armorMeta = (ArmorMeta) itemMeta;
                armorMeta.setTrim(armorTrim);
                itemStack.setItemMeta(armorMeta);
            } else {
                if (trimMaterial == null) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Trim material " + trimMaterialName.get() + " is not a valid!"
                    );
                }

                if (trimPattern == null) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.WARNING,
                            "Trim pattern " + trimPatternName.get() + " is not a valid!"
                    );
                }
            }
        } else if (trimMaterialName.isPresent()) {
            plugin.debug(
                    DebugLevel.HIGHEST,
                    Level.WARNING,
                    "Trim pattern is not set for item with trim material " + trimMaterialName.get()
            );
        } else if (trimPatternName.isPresent()) {
            plugin.debug(
                    DebugLevel.HIGHEST,
                    Level.WARNING,
                    "Trim material is not set for item with trim pattern " + trimPatternName.get()
            );
        }
    }
}
