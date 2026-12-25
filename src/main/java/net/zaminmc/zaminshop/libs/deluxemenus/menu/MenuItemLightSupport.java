package net.zaminmc.zaminshop.libs.deluxemenus.menu;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Light;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Optional;
import java.util.logging.Level;

/**
 * 1.17+ light-level support for menu items. This class must NEVER be linked below
 * 1.17: its local variables are typed {@code BlockDataMeta}/{@code BlockData}/
 * {@code Light}, and the bytecode verifier loads those classes while linking the
 * class even when every runtime gate would skip the code (stack-map frame types are
 * resolved during verification, not lazily at execution). {@code BlockData} does not
 * exist on 1.8.8-era servers, so an eager reference anywhere in {@link MenuItem} would
 * break the whole menu-item class with {@link NoClassDefFoundError}. Call sites are
 * short-circuited by {@code VersionHelper#hasAttributeModifiers()}.
 */
final class MenuItemLightSupport {

    private MenuItemLightSupport() {
    }

    static void applyLightLevel(
            final DeluxeMenusEngine plugin,
            final MenuHolder holder,
            final ItemStack itemStack,
            final ItemMeta itemMeta,
            final Optional<String> lightLevel
    ) {
        if (!(itemMeta instanceof BlockDataMeta)) {
            return;
        }
        final BlockDataMeta blockDataMeta = (BlockDataMeta) itemMeta;
        final BlockData blockData = blockDataMeta.getBlockData(itemStack.getType());
        if (blockData instanceof Light) {
            final Light light = (Light) blockData;
            final String parsedLightLevel = holder.setPlaceholdersAndArguments(lightLevel.get());
            try {
                final int lightLevelValue = Math.min(Integer.parseInt(parsedLightLevel), light.getMaximumLevel());
                light.setLevel(Math.max(lightLevelValue, 0));
                if (lightLevelValue < 0) {
                    plugin.debug(
                            DebugLevel.MEDIUM,
                            Level.WARNING,
                            "Invalid light level found for light block: " + parsedLightLevel + ". Setting to 0."
                    );
                }
                if (lightLevelValue > light.getMaximumLevel()) {
                    plugin.debug(
                            DebugLevel.MEDIUM,
                            Level.WARNING,
                            "Invalid light level found for light block: " + parsedLightLevel + ". Setting to " + light.getMaximumLevel() + "."
                    );
                }

                blockDataMeta.setBlockData(light);
            } catch (final Exception exception) {
                plugin.printStacktrace(
                        "Invalid light level found for light block: " + parsedLightLevel,
                        exception
                );
            }
        }
    }
}
