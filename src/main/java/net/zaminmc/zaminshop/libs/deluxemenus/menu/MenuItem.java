package net.zaminmc.zaminshop.libs.deluxemenus.menu;

import net.zaminmc.zaminshop.libs.deluxemenus.DeluxeMenusEngine;
import net.zaminmc.zaminshop.libs.deluxemenus.hooks.ItemHook;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.HeadType;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.LoreAppendMode;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.MenuItemOptions;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.options.CustomModelDataComponent;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.DebugLevel;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.ItemUtils;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.ModernItemMetaReflect;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.RegistryUtils;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.StringUtils;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.VersionHelper;
import com.google.common.collect.ImmutableMultimap;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Banner;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Light;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.logging.Level;
import java.util.stream.Collectors;

import static net.zaminmc.zaminshop.libs.deluxemenus.utils.Constants.INVENTORY_ITEM_ACCESSORS;
import static net.zaminmc.zaminshop.libs.deluxemenus.utils.Constants.PLACEHOLDER_PREFIX;
import static net.zaminmc.zaminshop.libs.deluxemenus.utils.Constants.STACK_PREFIX;

public class MenuItem {

    private final DeluxeMenusEngine plugin;
    private final MenuItemOptions options;

    public MenuItem(@NotNull final DeluxeMenusEngine plugin, @NotNull final MenuItemOptions options) {
        this.plugin = plugin;
        this.options = options;
    }

    public static ItemStack base64ToItemStack(String data) {
        try {
            byte[] bytes = Base64.getDecoder().decode(data);
            ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes);
            BukkitObjectInputStream dataInput = new BukkitObjectInputStream(inputStream);
            dataInput.close();
            Object object = dataInput.readObject();
            if (object instanceof ItemStack) {
                return (ItemStack) object;
            }
            return null;
        } catch (IllegalArgumentException e) {
            return null;
        } catch (IOException e) {
            return null;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }
    public ItemStack getItemStack(@NotNull final MenuHolder holder) {
        final Player viewer = holder.getViewer();

        ItemStack itemStack = null;
        int amount = 1;

        String stringMaterial = this.options.material();
        String lowercaseStringMaterial = stringMaterial.toLowerCase(Locale.ROOT);

        if (ItemUtils.isPlaceholderOption(lowercaseStringMaterial)) {
            stringMaterial = holder.setPlaceholdersAndArguments(stringMaterial.substring(PLACEHOLDER_PREFIX.length()));
            lowercaseStringMaterial = stringMaterial.toLowerCase(Locale.ENGLISH);
        }
        if (ItemUtils.isItemStackOption(lowercaseStringMaterial)) {
            stringMaterial = holder.setPlaceholdersAndArguments(stringMaterial.substring(STACK_PREFIX.length()));
            ItemStack base64Item = base64ToItemStack(stringMaterial);
            if (base64Item != null) {
                itemStack = base64Item;
                amount = itemStack.getAmount();
                lowercaseStringMaterial = itemStack.getType().toString().toLowerCase(Locale.ENGLISH);
            }
        }


        if (ItemUtils.isPlayerItem(lowercaseStringMaterial)) {
            final ItemStack playerItem = INVENTORY_ITEM_ACCESSORS.get(lowercaseStringMaterial).apply(viewer.getInventory());

            if (playerItem == null || playerItem.getType() == Material.AIR) {
                return new ItemStack(Material.AIR);
            }

            itemStack = playerItem.clone();
            amount = playerItem.getAmount();
        }

        final int temporaryAmount = amount;

        final String finalMaterial = lowercaseStringMaterial;
        final ItemHook pluginHook = plugin.getItemHooks().values()
            .stream()
            .filter(x -> finalMaterial.startsWith(x.getPrefix()))
            .findFirst()
            .orElse(null);

        if (pluginHook != null) {
            itemStack = pluginHook.getItem(
                    viewer,
                    holder.setPlaceholdersAndArguments(stringMaterial.substring(pluginHook.getPrefix().length()))
            );
        }

        if (ItemUtils.isWaterBottle(stringMaterial)) {
            itemStack = ItemUtils.createWaterBottles(amount);
        }

        // The item is neither a water bottle nor plugin hook item
        if (itemStack == null) {
            final Material material = Material.getMaterial(stringMaterial.toUpperCase(Locale.ROOT));
            if (material == null) {
                plugin.debug(
                        DebugLevel.HIGHEST,
                        Level.WARNING,
                        "Material: " + stringMaterial + " is not valid! Setting to Stone."
                );
                itemStack = new ItemStack(Material.STONE, temporaryAmount);
            } else {
                itemStack = new ItemStack(material, temporaryAmount);
            }
        }

        if (ItemUtils.isBanner(itemStack.getType())) {
            final BannerMeta meta = (BannerMeta) itemStack.getItemMeta();
            if (meta != null) {
                if (!this.options.bannerMeta().isEmpty()) {
                    meta.setPatterns(this.options.bannerMeta());
                }
                itemStack.setItemMeta(meta);
            }
        }

        if (ItemUtils.isShield(itemStack.getType())) {
            final BlockStateMeta blockStateMeta = (BlockStateMeta) itemStack.getItemMeta();

            if (blockStateMeta != null) {
                final Banner banner = (Banner) blockStateMeta.getBlockState();
                if (this.options.baseColor().isPresent()) {
                    banner.setBaseColor(this.options.baseColor().get());
                    banner.update();
                    blockStateMeta.setBlockState(banner);
                }
                if (!this.options.bannerMeta().isEmpty()) {
                    banner.setPatterns(this.options.bannerMeta());
                    banner.update();
                    blockStateMeta.setBlockState(banner);
                }

                itemStack.setItemMeta(blockStateMeta);
            }
        }

        if (ItemUtils.hasPotionMeta(itemStack)) {
            final PotionMeta meta = (PotionMeta) itemStack.getItemMeta();

            if (meta != null) {
                if (this.options.rgb().isPresent()) {
                    final Color color = parseRGBColor(holder.setPlaceholdersAndArguments(this.options.rgb().get()));
                    if (color != null) {
                        meta.setColor(color);
                    }
                }

                if (!this.options.potionEffects().isEmpty()) {
                    for (PotionEffect effect : this.options.potionEffects()) {
                        meta.addCustomEffect(effect, true);
                    }
                }

                itemStack.setItemMeta(meta);
            }
        }

        if (itemStack.getType() == Material.AIR) {
            return itemStack;
        }

        if (this.options.damage().isPresent()) {
            final String parsedDamage = holder.setPlaceholdersAndArguments(this.options.damage().get());
            try {
                int damage = Integer.parseInt(parsedDamage);
                if (damage >= 0) {
                    final ItemMeta meta = itemStack.getItemMeta();
                    if (VersionHelper.hasModernItemMetaInterfaces() && meta instanceof Damageable) {
                        ((Damageable) meta).setDamage(damage);
                        itemStack.setItemMeta(meta);
                    }
                }
            } catch (final NumberFormatException exception) {
                plugin.printStacktrace(
                        "Invalid damage found: " + parsedDamage + ".",
                        exception
                );
            }
        }

        if (this.options.amount() != -1) {
            amount = this.options.amount();
        }

        if (this.options.dynamicAmount().isPresent()) {
            try {
                final int dynamicAmount = (int) Double.parseDouble(holder.setPlaceholdersAndArguments(this.options.dynamicAmount().get()));
                amount = Math.max(dynamicAmount, 1);
            } catch (final NumberFormatException ignored) {
            }
        }

        int maxStackSize = itemStack.getMaxStackSize();
        if (amount > maxStackSize) {
            amount = maxStackSize;
        }

        itemStack.setAmount(amount);

        final ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return itemStack;
        }

        if (this.options.customModelData().isPresent()) {
            try {
                final int modelData = Integer.parseInt(holder.setPlaceholdersAndArguments(this.options.customModelData().get()));
                itemMeta.setCustomModelData(modelData);
            } catch (final Exception ignored) {
            }
        }

        if (VersionHelper.IS_CUSTOM_MODEL_DATA_COMPONENT && this.options.customModelDataComponent().isPresent()) {
            // getCustomModelDataComponent only exists on 1.21.4+; go through reflection so the
            // class still loads (and compiles) against the 1.20.4 API.
            final Object bukkitComponent = ModernItemMetaReflect.getCustomModelDataComponent(itemMeta);
            if (bukkitComponent != null) {
                final CustomModelDataComponent unparsed = this.options.customModelDataComponent().get();
                final List<Object> colors = unparsed.colors().isEmpty() ? null : new ArrayList<>();
                if (colors != null) {
                    for (final String unparsedColor : unparsed.colors()) {
                        final Color color = parseRGBColor(holder.setPlaceholdersAndArguments(unparsedColor));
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
        }

        if (this.options.displayName().isPresent()) {
            final String displayName = holder.setPlaceholdersAndArguments(this.options.displayName().get());
            itemMeta.setDisplayName(StringUtils.colorItemText(displayName, plugin.getGeneralConfig().suppressDefaultItalics()));
        }

        List<String> lore = new ArrayList<>();
        // This checks if a lore should be kept from the hooked item, and then if a lore exists on the item
        // ItemMeta.getLore is nullable. In that case, we just create a new ArrayList so we don't add stuff to a null list.
        List<String> itemLore = itemMeta.getLore() != null ? itemMeta.getLore() : new ArrayList<>();
        // Ensures backwards compatibility with how hooked items are currently handled
        LoreAppendMode mode = this.options.loreAppendMode().orElse(LoreAppendMode.OVERRIDE);
        if (!this.options.hasLore() && !this.options.loreAppendMode().isPresent()) mode = LoreAppendMode.IGNORE;
        switch (mode) {
            case IGNORE: // DM lore is not added at all
                lore.addAll(itemLore);
                break;
            case TOP: // DM lore is added at the top
                lore.addAll(getMenuItemLore(holder, this.options.lore()));
                lore.addAll(itemLore);
                break;
            case BOTTOM: // DM lore is bottom at the bottom
                lore.addAll(itemLore);
                lore.addAll(getMenuItemLore(holder, this.options.lore()));
                break;
            case OVERRIDE: // Lore from DM overrides the lore from the item
                lore.addAll(getMenuItemLore(holder, this.options.lore()));
                break;
        }

        itemMeta.setLore(lore);

        if (this.options.unbreakable() && VersionHelper.hasUnbreakableMeta()) {
            itemMeta.setUnbreakable(true);
        }

        if (this.options.hideTooltip().isPresent()) {
            String hideTooltip = holder.setPlaceholdersAndArguments(this.options.hideTooltip().get());
            ModernItemMetaReflect.setHideTooltip(itemMeta, Boolean.parseBoolean(hideTooltip));
        }
        if (this.options.enchantmentGlintOverride().isPresent()) {
            String enchantmentGlintOverride = holder.setPlaceholdersAndArguments(this.options.enchantmentGlintOverride().get());
            ModernItemMetaReflect.setEnchantmentGlintOverride(itemMeta, Boolean.parseBoolean(enchantmentGlintOverride));
        }
        if (this.options.rarity().isPresent()) {
            String rarity = holder.setPlaceholdersAndArguments(this.options.rarity().get());
            ModernItemMetaReflect.setRarity(itemMeta, rarity.toUpperCase());
        }

        if (VersionHelper.HAS_TOOLTIP_STYLE) {
            if (this.options.tooltipStyle().isPresent()) {
                NamespacedKey tooltipStyle = NamespacedKey.fromString(holder.setPlaceholdersAndArguments(this.options.tooltipStyle().get()));
                if (tooltipStyle != null) ModernItemMetaReflect.setTooltipStyle(itemMeta, tooltipStyle);
            }
            if (this.options.itemModel().isPresent()) {
                NamespacedKey itemModel = NamespacedKey.fromString(holder.setPlaceholdersAndArguments(this.options.itemModel().get()));
                if (itemModel != null) ModernItemMetaReflect.setItemModel(itemMeta, itemModel);
            }
        }

        if (ItemUtils.hasArmorMeta(itemStack) && VersionHelper.hasArmorTrim()) {
            final Optional<String> trimMaterialName = this.options.trimMaterial();
            final Optional<String> trimPatternName = this.options.trimPattern();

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

        if (itemMeta instanceof LeatherArmorMeta && this.options.rgb().isPresent()) {
            final LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta) itemMeta;

            final Color color = parseRGBColor(holder.setPlaceholdersAndArguments(this.options.rgb().get()));
            if (color != null) {
                leatherArmorMeta.setColor(color);
            } else {
                plugin.debug(
                        DebugLevel.HIGHEST,
                        Level.WARNING,
                        "Invalid rgb colors found for leather armor: " + this.options.rgb().get()
                );
            }

            itemStack.setItemMeta(leatherArmorMeta);
        } else if (itemMeta instanceof FireworkEffectMeta && this.options.rgb().isPresent()) {
            final FireworkEffectMeta fireworkEffectMeta = (FireworkEffectMeta) itemMeta;
            final Color color = parseRGBColor(holder.setPlaceholdersAndArguments(this.options.rgb().get()));
            if (color != null) {
                fireworkEffectMeta.setEffect(FireworkEffect.builder().withColor(color).build());
            } else {
                plugin.debug(
                        DebugLevel.HIGHEST,
                        Level.WARNING,
                        "Invalid RGB color found for firework or firework star: " + this.options.rgb().get()
                );
            }
            itemStack.setItemMeta(fireworkEffectMeta);
        } else if (itemMeta instanceof EnchantmentStorageMeta && !this.options.enchantments().isEmpty()) {
            final EnchantmentStorageMeta enchantmentStorageMeta = (EnchantmentStorageMeta) itemMeta;
            for (final Map.Entry<Enchantment, Integer> entry : this.options.enchantments().entrySet()) {
                final boolean result = enchantmentStorageMeta.addStoredEnchant(entry.getKey(), entry.getValue(), true);
                if (!result) {
                    plugin.debug(
                            DebugLevel.HIGHEST,
                            Level.INFO,
                            "Failed to add enchantment " + entry.getKey().getName() + " to item " + itemStack.getType()
                    );
                }
            }
            itemStack.setItemMeta(enchantmentStorageMeta);
        } else {
            itemStack.setItemMeta(itemMeta);
        }

        if (!(itemMeta instanceof EnchantmentStorageMeta) && !this.options.enchantments().isEmpty()) {
            this.options.enchantments().forEach((enchantment, level) -> itemMeta.addEnchant(enchantment, level, true));
        }

        if (this.options.lightLevel().isPresent()
                && VersionHelper.hasAttributeModifiers() /* 1.17+: BlockDataMeta + Light exist */
                && itemMeta instanceof BlockDataMeta) {
            final BlockDataMeta blockDataMeta = (BlockDataMeta) itemMeta;
            final BlockData blockData = blockDataMeta.getBlockData(itemStack.getType());
            if (blockData instanceof Light) {
                final Light light = (Light) blockData;
                final String parsedLightLevel = holder.setPlaceholdersAndArguments(this.options.lightLevel().get());
                try {
                    final int lightLevel = Math.min(Integer.parseInt(parsedLightLevel), light.getMaximumLevel());
                    light.setLevel(Math.max(lightLevel, 0));
                    if (lightLevel < 0) {
                        plugin.debug(
                                DebugLevel.MEDIUM,
                                Level.WARNING,
                                "Invalid light level found for light block: " + parsedLightLevel + ". Setting to 0."
                        );
                    }
                    if (lightLevel > light.getMaximumLevel()) {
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

        if (!this.options.itemFlags().isEmpty()) {
            for (final ItemFlag flag : this.options.itemFlags()) {
                itemMeta.addItemFlags(flag);

                // setAttributeModifiers is 1.17+; never dereference it on legacy servers.
                if (flag == ItemFlag.HIDE_ATTRIBUTES && VersionHelper.hasAttributeModifiers()) {
                    itemMeta.setAttributeModifiers(ImmutableMultimap.of());
                }
            }
        }

        itemStack.setItemMeta(itemMeta);

        return itemStack;
    }

    /**
     * Checks if the string is a head item. The check is case-insensitive.
     * Head items are:
     * <ul>
     * <li>"head-{player-name}" (a simple named player head, supports placeholders. eg. "head-%player_name% or head-extendedclip")</li>
     * <li>"texture-{texture-url}" (a head with a custom texture specified by a texture url. eg. "texture-93a728ad8d31486a7f9aad200edb373ea803d1fc5fd4321b2e2a971348234443")</li>
     * <li>"basehead-{base64-encoded-texture-url}" (a head with a custom texture specified by a base64 encoded texture url)</li>
     * <li>"hdb-{hdb-head-id}" (a head with a custom texture specified by a <a href="https://www.spigotmc.org/resources/14280/">HeadDatabase</a> id)</li>
     * </ul>
     *
     * @param material The string to check
     * @return true if the string is a head item, false otherwise
     */
    private boolean isHeadItem(@NotNull final String material) {
        final Optional<HeadType> headType = HeadType.parseHeadType(material);
        headType.ifPresent(this.options::headType);
        return headType.isPresent();
    }

    private @NotNull Optional<ItemStack> getItemFromHook(String hookName, String... args) {
        return plugin.getItemHook(hookName).map(itemHook -> itemHook.getItem(args));
    }

    protected List<String> getMenuItemLore(@NotNull final MenuHolder holder, @NotNull final List<String> lore) {
        final boolean suppressDefaultItalics = plugin.getGeneralConfig().suppressDefaultItalics();

        return lore.stream()
                .map(holder::setPlaceholdersAndArguments)
                .map(line -> line.split("\n"))
                .flatMap(Arrays::stream)
                .map(line -> line.split("\\\\n"))
                .flatMap(Arrays::stream)
                .map(line -> StringUtils.colorItemText(line, suppressDefaultItalics))
                .collect(Collectors.toList());
    }

    private @Nullable Color parseRGBColor(@NotNull final String input) {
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

    public @NotNull MenuItemOptions options() {
        return options;
    }
}
