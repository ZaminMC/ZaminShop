package net.zaminmc.zaminshop.libs.deluxemenus.requirement;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.ItemHook;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.MenuHolder;
import net.zaminmc.zaminshop.libs.deluxemenus.requirement.wrappers.ItemWrapper;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.ModernItemMetaReflect;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.StringUtils;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.VersionHelper;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@SuppressWarnings("UnstableApiUsage")
public class HasItemRequirement extends Requirement {

    private final DeluxeMenusEngine plugin;
    private final ItemWrapper wrapper;
    private final boolean invert;

    public HasItemRequirement(final DeluxeMenusEngine plugin, final ItemWrapper wrapper, final boolean invert) {
        this.plugin = plugin;
        this.wrapper = wrapper;
        this.invert = invert;
    }

    @Override
    public boolean evaluate(MenuHolder holder) {
        String materialName = holder.setPlaceholdersAndArguments(wrapper.getMaterial());
        Material material = DeluxeMenusEngine.MATERIALS.get(materialName.toUpperCase());
        ItemHook pluginHook = null;
        if (material == null) {
            pluginHook = plugin.getItemHooks().values()
                    .stream()
                    .filter(x -> materialName.toLowerCase().startsWith(x.getPrefix()))
                    .findFirst()
                    .orElse(null);
            if (pluginHook == null) return invert;
        }

        if (material == Material.AIR) return invert == (holder.getViewer().getInventory().firstEmpty() == -1);

        ItemStack[] armor = wrapper.checkArmor() ? holder.getViewer().getInventory().getArmorContents() : null;
        ItemStack[] offHand = wrapper.checkOffhand() ? holder.getViewer().getInventory().getExtraContents() : null;
        ItemStack[] inventory = holder.getViewer().getInventory().getStorageContents();

        int total = 0;
        for (ItemStack itemToCheck : inventory) {
            if (!isRequiredItem(itemToCheck, holder, material, pluginHook)) continue;
            total += itemToCheck.getAmount();
        }

        if (offHand != null) {
            for (ItemStack itemToCheck : offHand) {
                if (!isRequiredItem(itemToCheck, holder, material, pluginHook)) continue;
                total += itemToCheck.getAmount();
            }
        }

        if (armor != null) {
            for (ItemStack itemToCheck : armor) {
                if (!isRequiredItem(itemToCheck, holder, material, pluginHook)) continue;
                total += itemToCheck.getAmount();
            }
        }

        return invert == (total < wrapper.getAmount());
    }

    private boolean isRequiredItem(ItemStack itemToCheck, MenuHolder holder, Material material, ItemHook pluginHook) {
        if (itemToCheck == null || itemToCheck.getType() == Material.AIR) return false;

        if (pluginHook != null) {
            if (!pluginHook.itemMatchesIdentifiers(itemToCheck, holder.setPlaceholdersAndArguments(wrapper.getMaterial().substring(pluginHook.getPrefix().length()))))
                return false;
        } else if (wrapper.getMaterial() != null && itemToCheck.getType() != material) return false;
        if (wrapper.hasData() && itemToCheck.getDurability() != wrapper.getData()) return false;

        ItemMeta metaToCheck = itemToCheck.getItemMeta();
        if (wrapper.isStrict()) {
            if (metaToCheck != null) {
                if (VersionHelper.HAS_CUSTOM_MODEL_DATA && metaToCheck.hasCustomModelData()) {
                    return false;
                }
                if (VersionHelper.IS_CUSTOM_MODEL_DATA_COMPONENT
                        && !ModernItemMetaReflect.isCustomModelDataComponentEmpty(ModernItemMetaReflect.getCustomModelDataComponent(metaToCheck))) {
                    return false;
                }
                if (metaToCheck.hasLore()) return false;
                return !metaToCheck.hasDisplayName();
            }
        } else {
            if (metaToCheck == null) {
                if (wrapper.getCustomData() != 0 || wrapper.getName() != null || wrapper.getLore() != null || wrapper.getLoreList() != null) {
                    return false;
                }

                if (VersionHelper.IS_CUSTOM_MODEL_DATA_COMPONENT && !isEmptyModelData(wrapper.getCustomModelDataComponent())) {
                    return false;
                }
            }

            if (VersionHelper.HAS_CUSTOM_MODEL_DATA && wrapper.getCustomData() != 0) {
                if (!metaToCheck.hasCustomModelData()) return false;
                if (metaToCheck.getCustomModelData() != wrapper.getCustomData()) return false;
            }

            if (VersionHelper.IS_CUSTOM_MODEL_DATA_COMPONENT
                    && !isEmptyModelData(wrapper.getCustomModelDataComponent())
                    && !itemModelComponentContains(holder, ModernItemMetaReflect.getCustomModelDataComponent(metaToCheck), wrapper.getCustomModelDataComponent())) {
                return false;
            }

            if (wrapper.getName() != null) {
                if (!metaToCheck.hasDisplayName()) return false;

                String name = StringUtils.legacyColor(holder.setPlaceholdersAndArguments(wrapper.getName()));
                String nameToCheck = StringUtils.legacyColor(holder.setPlaceholdersAndArguments(metaToCheck.getDisplayName()));

                if (wrapper.checkNameContains() && wrapper.checkNameIgnoreCase()) {
                    if (!org.apache.commons.lang3.StringUtils.containsIgnoreCase(nameToCheck, name)) return false;
                } else if (wrapper.checkNameContains()) {
                    if (!nameToCheck.contains(name)) return false;
                } else if (wrapper.checkNameIgnoreCase()) {
                    if (!nameToCheck.equalsIgnoreCase(name)) return false;
                } else if (!nameToCheck.equals(name)) {
                    return false;
                }
            }

            if (wrapper.getLoreList() != null) {
                List<String> loreX = legacyLore(metaToCheck);
                if (loreX == null) return false;

                String lore = wrapper.getLoreList().stream().map(holder::setPlaceholdersAndArguments).map(StringUtils::legacyColor).collect(Collectors.joining("&&"));
                String loreToCheck = loreX.stream().map(holder::setPlaceholdersAndArguments).map(StringUtils::legacyColor).collect(Collectors.joining("&&"));

                if (wrapper.checkLoreContains() && wrapper.checkLoreIgnoreCase()) {
                    if (!org.apache.commons.lang3.StringUtils.containsIgnoreCase(loreToCheck, lore)) return false;
                } else if (wrapper.checkLoreContains()) {
                    if (!loreToCheck.contains(lore)) return false;
                } else if (wrapper.checkLoreIgnoreCase()) {
                    if (!loreToCheck.equalsIgnoreCase(lore)) return false;
                } else if (!loreToCheck.equals(lore)) {
                    return false;
                }
            }

            if (wrapper.getLore() != null) {
                List<String> loreX = legacyLore(metaToCheck);
                if (loreX == null) return false;

                String lore = StringUtils.legacyColor(holder.setPlaceholdersAndArguments(wrapper.getLore()));
                String loreToCheck = loreX.stream().map(holder::setPlaceholdersAndArguments).map(StringUtils::legacyColor).collect(Collectors.joining("&&"));

                if (wrapper.checkLoreContains() && wrapper.checkLoreIgnoreCase()) {
                    return org.apache.commons.lang3.StringUtils.containsIgnoreCase(loreToCheck, lore);
                } else if (wrapper.checkLoreContains()) {
                    return loreToCheck.contains(lore);
                } else if (wrapper.checkLoreIgnoreCase()) {
                    return loreToCheck.equalsIgnoreCase(lore);
                } else return loreToCheck.equals(lore);
            }
        }
        return true;
    }

    private @Nullable List<String> legacyLore(@NotNull final ItemMeta meta) {
        return meta.getLore();
    }

    private boolean isEmptyModelData(@NotNull final net.zaminmc.zaminshop.libs.deluxemenus.menu.options.CustomModelDataComponent modelData) {
        return modelData.colors().isEmpty() && modelData.flags().isEmpty() && modelData.floats().isEmpty() && modelData.strings().isEmpty();
    }

    /**
     * Compares the wrapper component against a (reflectively obtained) Bukkit custom model
     * data component. Empty wrapper lists are skipped, mirroring upstream behavior; the
     * {@code bukkitComponent} is {@code null} when the server has no such API.
     */
    private boolean itemModelComponentContains(MenuHolder holder, @Nullable final Object bukkitComponent, @NotNull final net.zaminmc.zaminshop.libs.deluxemenus.menu.options.CustomModelDataComponent wrapper) {
        if (bukkitComponent == null) {
            return true;
        }

        if (!wrapper.colors().isEmpty()) {
            final List<Color> colors = wrapper.colors()
                    .stream()
                    .map(holder::setPlaceholdersAndArguments)
                    .map(StringUtils::parseRGBColor)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            final List<Color> presentColors = ModernItemMetaReflect.getList(bukkitComponent, "getColors");
            for (Color color : colors) {
                if (!presentColors.contains(color)) {
                    return false;
                }
            }
        }

        if (!wrapper.flags().isEmpty()) {
            final List<Boolean> flags = wrapper.flags()
                    .stream()
                    .map(holder::setPlaceholdersAndArguments)
                    .map(Boolean::parseBoolean)
                    .collect(Collectors.toList());

            final List<Boolean> presentFlags = ModernItemMetaReflect.getList(bukkitComponent, "getFlags");
            for (Boolean flag : flags) {
                if (!presentFlags.contains(flag)) {
                    return false;
                }
            }
        }

        if (!wrapper.floats().isEmpty()) {
            final List<Float> floats = wrapper.floats()
                    .stream()
                    .map(holder::setPlaceholdersAndArguments)
                    .map(Float::parseFloat)
                    .collect(Collectors.toList());

            final List<Float> presentFloats = ModernItemMetaReflect.getList(bukkitComponent, "getFloats");
            for (Float floatValue : floats) {
                if (!presentFloats.contains(floatValue)) {
                    return false;
                }
            }
        }

        if (!wrapper.strings().isEmpty()) {
            final List<String> strings = wrapper.strings()
                    .stream()
                    .map(holder::setPlaceholdersAndArguments)
                    .collect(Collectors.toList());

            final List<String> presentStrings = ModernItemMetaReflect.getList(bukkitComponent, "getStrings");
            for (String string : strings) {
                if (!presentStrings.contains(string)) {
                    return false;
                }
            }
        }

        return true;
    }
}
