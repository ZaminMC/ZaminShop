package net.zaminmc.zaminshop.util;

import com.google.common.collect.ImmutableMultimap;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import net.zaminmc.zaminshop.exception.item.InvalidArmorTrimException;
import net.zaminmc.zaminshop.exception.item.InvalidBase64SkinException;
import net.zaminmc.zaminshop.exception.item.InvalidDyeColorException;
import net.zaminmc.zaminshop.exception.item.InvalidEnchantmentException;
import net.zaminmc.zaminshop.exception.item.InvalidItemFlagException;
import net.zaminmc.zaminshop.exception.item.InvalidModelException;
import net.zaminmc.zaminshop.exception.item.InvalidMusicInstrumentException;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.exception.item.MissingItemDefinitionException;
import net.zaminmc.zaminshop.exception.item.MissingSpawnEggTypeException;
import net.zaminmc.zaminshop.exception.item.PotionLoadException;
import net.zaminmc.zaminshop.exception.item.spawner.InvalidSpawnerEntityTypeException;
import net.zaminmc.zaminshop.model.enchantment.EnchantmentNames;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.item.CompiledItemStack;
import net.zaminmc.zaminshop.platform.item.ItemRuntimeSupport;
import net.zaminmc.zaminshop.platform.item.ItemStackCompiler;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.platform.item.VersionedItemFeatureSupport;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.platform.item.ResolvedMaterial;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.commons.lang3.ArrayUtils;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.FireworkEffect.Type;
import org.bukkit.block.Banner;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkEffectMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionType;
import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NBTItem;

public final class ItemStackFactory {
   private static final String[] MATERIALS_WITH_POTION_META = {
         "POTION", "LINGERING_POTION", "SPLASH_POTION", "TIPPED_ARROW", "OMINOUS_BOTTLE"
   };
   private static final String[] LEATHER_ARMOR_MATERIALS = {
         "LEATHER_HELMET", "LEATHER_CHESTPLATE", "LEATHER_LEGGINGS", "LEATHER_BOOTS", "LEATHER_HORSE_ARMOR"
   };
   private ItemStackFactory() {
   }

   public static ItemStack loadSimpleItemStack(String materialName) {
      ResolvedMaterial resolvedMaterial = MaterialNameResolver.resolve(materialName, (short) 0);
      return new ItemStack(resolvedMaterial.getMaterial(), 1, resolvedMaterial.getDurability());
   }

   public static ItemStack loadItemStackFromConfig(ConfigurationSection rootConfig, String path) {
      ConfigurationSection itemConfig = path.isEmpty() ? rootConfig : rootConfig.getConfigurationSection(path);
      return loadItemStackFromSection(itemConfig, path);
   }

   public static ItemStack loadItemStackFromSection(ConfigurationSection itemConfig, String path) {
      if (itemConfig == null) {
         throw new MissingItemDefinitionException();
      }

      ConfigurationSection normalizedItemConfig = normalizeMaterialSection(itemConfig);
      ServerCapabilities capabilities = new ServerCapabilityDetector().detect();
      new VersionedItemFeatureSupport(capabilities).warnRuntimeUnsupportedFeatures(ZaminShopPlugin.getInstance(), normalizedItemConfig, path);
      int quantity = Math.max(1, normalizedItemConfig.getInt("quantity", 1));
      ItemStack itemStack = ZaminShopPlugin.getInstance().getItemManager().loadItem(normalizedItemConfig);
      if (itemStack == null) {
         String requiredProvider = MaterialDirectiveParser.requiredProvider(normalizedItemConfig.getString("material"));
         if (requiredProvider != null && !ZaminShopPlugin.getInstance().getItemManager().hasProvider(requiredProvider)) {
            throw new ItemLoadException(requiredProvider + " is required by this material directive but is not available.");
         }
         itemStack = compileCanonicalItem(normalizedItemConfig, quantity, capabilities);
      } else {
         itemStack.setAmount(quantity);
      }

      if (itemStack == null || itemStack.getType() == Material.AIR) {
         return itemStack;
      }

      itemStack = applySpawnerMeta(normalizedItemConfig, itemStack);
      itemStack = applySpawnEggMeta(normalizedItemConfig, itemStack);
      itemStack = applyEnchantments(normalizedItemConfig, itemStack);
      itemStack = applyPlayerHeadMeta(normalizedItemConfig, itemStack);
      itemStack = applyLeatherColor(normalizedItemConfig, itemStack);
      itemStack = applyFireworkMeta(normalizedItemConfig, itemStack);
      itemStack = applyFireworkStarMeta(normalizedItemConfig, itemStack);
      itemStack = applyBannerMeta(normalizedItemConfig, itemStack);
      itemStack = applyShieldMeta(normalizedItemConfig, itemStack);
      itemStack = applyPotionMeta(normalizedItemConfig, itemStack);
      itemStack = applyDisplayMeta(normalizedItemConfig, itemStack);
      itemStack = ItemNbtService.applyConfiguredNbt(normalizedItemConfig, itemStack);
      itemStack = applyGlow(normalizedItemConfig, itemStack);
      itemStack = applyGoatHornMeta(normalizedItemConfig, itemStack);
      return applyArmorTrim(normalizedItemConfig, itemStack);
   }

   private static ItemStack compileCanonicalItem(ConfigurationSection itemConfig, int quantity, ServerCapabilities capabilities) {
      CanonicalItemSpec spec = CanonicalItemSpec.fromConfig(itemConfig);
      if (quantity != spec.getQuantity()) {
         spec = new CanonicalItemSpec(
               spec.getMaterial(),
               spec.getDamage(),
               quantity,
               spec.getName(),
               spec.getLore(),
               spec.isGlow(),
               spec.getFlags(),
               spec.getCustomModelData());
      }

      CompiledItemStack compiledItem = new ItemStackCompiler(capabilities).compile(spec, itemConfig.getCurrentPath());
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null) {
         for (CompatibilityWarning warning : compiledItem.getWarnings()) {
            plugin.warning("Config compatibility warning: " + warning.format());
         }
      }
      return compiledItem.getItemStack();
   }

   private static ItemStack applySpawnEggMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemMetadataService.isSpawnEgg(itemStack)) {
         return itemStack;
      }
      if (!ItemRuntimeSupport.current().supportsLegacySpawnEggEntityTag()) {
         return itemStack;
      }

      String mobId = itemConfig.getString("mob");
      if (org.apache.commons.lang3.StringUtils.isEmpty(mobId)) {
         throw new MissingSpawnEggTypeException();
      }
      if (NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_11)) {
         mobId = "minecraft:" + mobId;
      }

      NBTItem nbtItem = new NBTItem(itemStack);
      nbtItem.addCompound("EntityTag");
      NBTCompound entityTag = nbtItem.getCompound("EntityTag");
      entityTag.setString("id", mobId);
      if (itemConfig.getInt("mobType") != 0) {
         entityTag.setInteger("Type", itemConfig.getInt("mobType"));
      }
      return nbtItem.getItem();
   }

   private static ItemStack applyPotionMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemRuntimeSupport.current().supportsPotionMeta()
            || !ArrayUtils.contains(MATERIALS_WITH_POTION_META, itemStack.getType().name())
            || !itemConfig.contains("potion") && !itemConfig.isList("potion_effects")) {
         return itemStack;
      }

      if (itemConfig.contains("potion") && ItemRuntimeSupport.current().supportsOminousBottleMeta() && itemStack.getType().name().equalsIgnoreCase("OMINOUS_BOTTLE")) {
         return applyOminousBottleMeta(itemConfig, itemStack);
      }

      PotionMeta potionMeta = (PotionMeta) itemStack.getItemMeta();
      if (itemConfig.contains("potion")) {
         PotionType potionType = parsePotionType(itemConfig.getString("potion.type", "INSTANT_HEAL"));
         if (ItemRuntimeSupport.current().supportsModernPotionBaseType()) {
            potionMeta.setBasePotionType(potionType);
         } else {
            boolean extended = itemConfig.getBoolean("potion.extended", false);
            boolean upgraded = itemConfig.getInt("potion.level", 0) > 1;
            potionMeta.setBasePotionData(new PotionData(potionType, extended, upgraded));
         }
      }

      Color potionColor = ColorUtils.getColor(firstNonBlank(itemConfig.getString("potion.color"), itemConfig.getString("rgb")));
      if (potionColor != null) {
         potionMeta.setColor(potionColor);
      }

      for (String effectLine : itemConfig.getStringList("potion_effects")) {
         PotionEffect effect = parsePotionEffect(effectLine);
         if (effect != null) {
            potionMeta.addCustomEffect(effect, true);
         }
      }

      itemStack.setItemMeta(potionMeta);
      return itemStack;
   }

   private static ItemStack applyOminousBottleMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!itemConfig.contains("potion.level")) {
         return itemStack;
      }

      int amplifier = Math.max(0, Math.min(itemConfig.getInt("potion.level", 1) - 1, 4));
      try {
         Class<?> metaClass = Class.forName("org.bukkit.inventory.meta.OminousBottleMeta");
         ItemMeta itemMeta = itemStack.getItemMeta();
         Method setAmplifier = metaClass.getMethod("setAmplifier", Integer.TYPE);
         setAmplifier.invoke(itemMeta, amplifier);
         itemStack.setItemMeta(itemMeta);
         return itemStack;
      } catch (Exception exception) {
         throw new RuntimeException(exception);
      }
   }

   private static PotionType parsePotionType(String potionTypeName) {
      try {
         return PotionType.valueOf(potionTypeName.toUpperCase());
      } catch (IllegalArgumentException exception) {
         throw new PotionLoadException(exception.getMessage());
      }
   }

   private static ItemStack applyPlayerHeadMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemMetadataService.isPlayerHead(itemStack)) {
         return itemStack;
      }

      String skin = itemConfig.getString("skin");
      if (org.apache.commons.lang3.StringUtils.isNotEmpty(skin)) {
         itemStack = applyHeadSkin(itemStack, skin);
      }

      String skullOwner = getStringAlias(itemConfig, "skullOwner", "skullowner", "owner", "headOwner");
      if (org.apache.commons.lang3.StringUtils.isNotEmpty(skullOwner)) {
         if (containsPlaceholders(skullOwner)) {
            itemStack = ItemNbtService.storeDynamicSkullOwner(itemStack, skullOwner);
         } else {
            SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
            skullMeta.setOwner(skullOwner);
            itemStack.setItemMeta(skullMeta);
         }
      }
      return itemStack;
   }

   private static ItemStack applyHeadSkin(ItemStack itemStack, String skin) {
      if (ItemRuntimeSupport.current().supportsPlayerProfileHeads()) {
         try {
            Class<?> playerProfileClass = Class.forName("org.bukkit.profile.PlayerProfile");
            Class<?> playerTexturesClass = Class.forName("org.bukkit.profile.PlayerTextures");
            Object profile = createPlayerProfile();
            Object textures = profile.getClass().getMethod("getTextures").invoke(profile);
            textures.getClass().getMethod("setSkin", URL.class).invoke(textures, new URL(StringUtils.extractPlayerSkinUrl(skin)));
            profile.getClass().getMethod("setTextures", playerTexturesClass).invoke(profile, textures);
            SkullMeta skullMeta = (SkullMeta) itemStack.getItemMeta();
            Method setOwnerProfile = SkullMeta.class.getMethod("setOwnerProfile", playerProfileClass);
            setOwnerProfile.invoke(skullMeta, profile);
            itemStack.setItemMeta(skullMeta);
            return itemStack;
         } catch (ReflectiveOperationException | IllegalArgumentException | NullPointerException | MalformedURLException exception) {
            throw new InvalidBase64SkinException();
         }
      }

      return ItemRuntimeSupport.current().supportsLegacyHeadProfile() ? NmsUtils.setHeadSkin(itemStack, StringUtils.toLegacyHeadTextureValue(skin)) : itemStack;
   }

   private static ConfigurationSection normalizeMaterialSection(ConfigurationSection itemConfig) {
      org.bukkit.configuration.file.YamlConfiguration yaml = new org.bukkit.configuration.file.YamlConfiguration();
      ConfigurationSection normalized = yaml.createSection("item");
      copySection(itemConfig, normalized);
      MaterialDirectiveParser.apply(normalized, normalized.getString("material"));
      return normalized;
   }

   private static void copySection(ConfigurationSection source, ConfigurationSection target) {
      for(String key : source.getKeys(false)) {
         Object value = source.get(key);
         if (value instanceof ConfigurationSection) {
            ConfigurationSection child = target.createSection(key);
            copySection((ConfigurationSection)value, child);
         } else {
            target.set(key, value);
         }
      }
   }

   private static ItemStack applyBannerMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemRuntimeSupport.current().supportsBannerMeta() || !ItemMetadataService.isBanner(itemStack)) {
         return itemStack;
      }

      BannerMeta bannerMeta = (BannerMeta) itemStack.getItemMeta();
      if (ItemRuntimeSupport.current().requiresLegacyBannerBaseColor()) {
         bannerMeta.setBaseColor(getDyeColor(firstNonBlank(itemConfig.getString("base_color"), itemConfig.getString("color"), "BLACK")));
      }

      ConfigurationSection patternsConfig = itemConfig.getConfigurationSection("patterns");
      applyBannerPatterns(bannerMeta::addPattern, patternsConfig, itemConfig.getStringList("banner_meta"));

      itemStack.setItemMeta(bannerMeta);
      return itemStack;
   }

   private static ItemStack applyShieldMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemRuntimeSupport.current().supportsShieldMeta() || !ItemMetadataService.isShield(itemStack)) {
         return itemStack;
      }

      BlockStateMeta blockStateMeta = (BlockStateMeta) itemStack.getItemMeta();
      if (!(blockStateMeta.getBlockState() instanceof Banner)) {
         return itemStack;
      }

      Banner banner = (Banner) blockStateMeta.getBlockState();
      banner.setBaseColor(getDyeColor(firstNonBlank(itemConfig.getString("base_color"), itemConfig.getString("color"), "BLACK")));
      ConfigurationSection patternsConfig = itemConfig.getConfigurationSection("patterns");
      applyBannerPatterns(banner::addPattern, patternsConfig, itemConfig.getStringList("banner_meta"));
      banner.update();

      blockStateMeta.setBlockState(banner);
      itemStack.setItemMeta(blockStateMeta);
      return itemStack;
   }

   private static ItemStack applyFireworkMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemMetadataService.isFirework(itemStack)) {
         return itemStack;
      }

      FireworkMeta fireworkMeta = (FireworkMeta) itemStack.getItemMeta();
      ConfigurationSection effectsConfig = itemConfig.getConfigurationSection("fireworkEffects");
      if (effectsConfig != null) {
         for (String effectKey : effectsConfig.getKeys(false)) {
            fireworkMeta.addEffect(buildFireworkEffect(effectsConfig, effectKey));
         }
      }

      int fireworkPower = itemConfig.getInt("fireworkPower");
      if (fireworkPower >= 1 && fireworkPower <= 4) {
         fireworkMeta.setPower(fireworkPower);
      }

      itemStack.setItemMeta(fireworkMeta);
      return itemStack;
   }

   private static FireworkEffect buildFireworkEffect(ConfigurationSection effectsConfig, String effectKey) {
      FireworkEffect.Builder builder = FireworkEffect.builder();
      builder.with(Type.valueOf(effectsConfig.getString(effectKey + ".type").toUpperCase()));
      for (String color : effectsConfig.getStringList(effectKey + ".colors")) {
         builder.withColor(getFireworkColor(color));
      }
      for (String fadeColor : effectsConfig.getStringList(effectKey + ".fadeColors")) {
         builder.withFade(getFireworkColor(fadeColor));
      }
      if (effectsConfig.getBoolean(effectKey + ".flicker")) {
         builder.withFlicker();
      }
      if (effectsConfig.getBoolean(effectKey + ".trail")) {
         builder.withTrail();
      }
      return builder.build();
   }

   private static ItemStack applyFireworkStarMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemMetadataService.isFireworkStar(itemStack)) {
         return itemStack;
      }

      FireworkEffect.Builder builder = FireworkEffect.builder();
      String color = itemConfig.getString("fireworkColor");
      if (org.apache.commons.lang3.StringUtils.isNotEmpty(color)) {
         builder.withColor(getFireworkColor(color));
      }
      String fadeColor = itemConfig.getString("fireworkFadeColor");
      if (org.apache.commons.lang3.StringUtils.isNotEmpty(fadeColor)) {
         builder.withFade(getFireworkColor(fadeColor));
      }

      try {
         FireworkEffectMeta fireworkEffectMeta = (FireworkEffectMeta) itemStack.getItemMeta();
         fireworkEffectMeta.setEffect(builder.build());
         itemStack.setItemMeta(fireworkEffectMeta);
      } catch (IllegalStateException ignored) {
         // Preserve previous behavior: invalid/incomplete firework star effects are ignored.
      }
      return itemStack;
   }

   private static ItemStack applyLeatherColor(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ArrayUtils.contains(LEATHER_ARMOR_MATERIALS, itemStack.getType().name())) {
         return itemStack;
      }

      Color color = ColorUtils.getColor(firstNonBlank(itemConfig.getString("color"), itemConfig.getString("rgb")));
      if (color != null) {
         LeatherArmorMeta armorMeta = (LeatherArmorMeta) itemStack.getItemMeta();
         armorMeta.setColor(color);
         itemStack.setItemMeta(armorMeta);
      }
      return itemStack;
   }

   private static ItemStack applyGoatHornMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemRuntimeSupport.current().supportsGoatHorns() || !ItemMetadataService.isGoatHorn(itemStack)) {
         return itemStack;
      }

      String instrumentKey = itemConfig.getString("musicInstrument");
      if (org.apache.commons.lang3.StringUtils.isEmpty(instrumentKey)) {
         return itemStack;
      }

      Object instrument = findMusicInstrument(instrumentKey);
      if (instrument == null) {
         throw new InvalidMusicInstrumentException();
      }

      try {
         ItemMeta instrumentMeta = itemStack.getItemMeta();
         Method setInstrument = instrumentMeta.getClass().getMethod("setInstrument", instrument.getClass());
         setInstrument.invoke(instrumentMeta, instrument);
         itemStack.setItemMeta(instrumentMeta);
         return itemStack;
      } catch (ReflectiveOperationException exception) {
         throw new InvalidMusicInstrumentException();
      }
   }

   private static Object findMusicInstrument(String instrumentKey) {
      try {
         Class<?> instrumentClass = Class.forName("org.bukkit.MusicInstrument");
         Object[] instruments = (Object[])instrumentClass.getMethod("values").invoke(null);
         for (Object instrument : instruments) {
            Object key = instrumentClass.getMethod("getKey").invoke(instrument);
            String namespaced = String.valueOf(key.getClass().getMethod("getKey").invoke(key));
            if (namespaced.equalsIgnoreCase(instrumentKey) || instrument.toString().equalsIgnoreCase(instrumentKey)) {
               return instrument;
            }
         }
      } catch (ReflectiveOperationException ignored) {
      }
      return null;
   }

   private static ItemStack applyArmorTrim(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!itemConfig.isConfigurationSection("armorTrim") && !itemConfig.isSet("trim_material") && !itemConfig.isSet("trim_pattern")
            || !ItemRuntimeSupport.current().supportsArmorTrim()
            || !ItemMetadataService.isArmorPiece(itemStack)) {
         return itemStack;
      }

      try {
         String trimMaterialName = firstNonBlank(itemConfig.getString("armorTrim.material"), itemConfig.getString("trim_material"), "");
         String trimPatternName = firstNonBlank(itemConfig.getString("armorTrim.pattern"), itemConfig.getString("trim_pattern"), "");
         Object trimMaterial = resolveTrimLookup("TRIM_MATERIAL", trimMaterialName);
         Object trimPattern = resolveTrimLookup("TRIM_PATTERN", trimPatternName);
         if (trimMaterial == null || trimPattern == null) {
            throw new InvalidArmorTrimException();
         }

         ItemMeta armorMeta = itemStack.getItemMeta();
         Class<?> trimMaterialClass = Class.forName("org.bukkit.inventory.meta.trim.TrimMaterial");
         Class<?> trimPatternClass = Class.forName("org.bukkit.inventory.meta.trim.TrimPattern");
         Class<?> armorTrimClass = Class.forName("org.bukkit.inventory.meta.trim.ArmorTrim");
         Object armorTrim = armorTrimClass.getConstructor(trimMaterialClass, trimPatternClass).newInstance(trimMaterial, trimPattern);
         armorMeta.getClass().getMethod("setTrim", armorTrimClass).invoke(armorMeta, armorTrim);
         itemStack.setItemMeta(armorMeta);
         return itemStack;
      } catch (ReflectiveOperationException | IllegalArgumentException exception) {
         throw new InvalidArmorTrimException();
      }
   }

   private static Object createPlayerProfile() throws ReflectiveOperationException {
      Class<?> playerProfileClass = Class.forName("org.bukkit.profile.PlayerProfile");
      return Bukkit.class.getMethod("createPlayerProfile", java.util.UUID.class, String.class).invoke(null, Constants.BASE64_HEADS_PROFILE_UUID, Constants.BASE64_HEADS_PROFILE_NAME);
   }

   private static Object resolveTrimLookup(String registryFieldName, String keyName) throws ReflectiveOperationException {
      Class<?> namespacedKeyClass = Class.forName("org.bukkit.NamespacedKey");
      Object namespacedKey = namespacedKeyClass.getMethod("minecraft", String.class).invoke(null, keyName.toLowerCase(Locale.ROOT));
      Class<?> registryClass = Class.forName("org.bukkit.Registry");
      Object registry = registryClass.getField(registryFieldName).get(null);
      return registry.getClass().getMethod("get", namespacedKeyClass).invoke(registry, namespacedKey);
   }

   private static ItemStack applyEnchantments(ConfigurationSection itemConfig, ItemStack itemStack) {
      List<String> enchantments = itemConfig.getStringList("enchantments");
      if (CollectionUtils.isEmpty(enchantments)) {
         return itemStack;
      }

      for (String enchantmentConfig : enchantments) {
         applyEnchantment(itemStack, enchantmentConfig);
      }
      return itemStack;
   }

   private static void applyEnchantment(ItemStack itemStack, String enchantmentConfig) {
      String[] parts = enchantmentConfig.split(":");
      if (parts.length < 2) {
         return;
      }

      Enchantment enchantment;
      try {
         enchantment = EnchantmentNames.getEnchantment(parts[0]);
      } catch (IllegalArgumentException exception) {
         throw new InvalidEnchantmentException();
      }

      int level;
      try {
         level = Integer.parseInt(parts[1]);
      } catch (NumberFormatException exception) {
         throw new InvalidEnchantmentException();
      }

      if (itemStack.getType() == Material.ENCHANTED_BOOK) {
         EnchantmentStorageMeta storageMeta = (EnchantmentStorageMeta) itemStack.getItemMeta();
         storageMeta.addStoredEnchant(enchantment, level, true);
         itemStack.setItemMeta(storageMeta);
      } else {
         itemStack.addUnsafeEnchantment(enchantment, level);
      }
   }

   private static ItemStack applySpawnerMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!ItemMetadataService.isSpawner(itemStack)) {
         return itemStack;
      }

      String mob = itemConfig.getString("mob");
      if (mob == null) {
         return itemStack;
      }

      try {
         EntityType entityType = EntityTypeNameResolver.resolve(mob);
         if (entityType == null) {
            throw new InvalidSpawnerEntityTypeException();
         }
         return ZaminShopPlugin.getInstance().getSpawnerManager().getSpawnerItem(entityType);
      } catch (IllegalArgumentException exception) {
         throw new InvalidSpawnerEntityTypeException();
      }
   }

   private static ItemStack applyDisplayMeta(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (itemStack == null || itemStack.getType() == Material.AIR) {
         return itemStack;
      }

      ItemMeta itemMeta = itemStack.getItemMeta();
      if (itemMeta == null) {
         return itemStack;
      }

      List<String> lore = itemConfig.getStringList("lore");
      if (CollectionUtils.isNotEmpty(lore)) {
         itemMeta.setLore(ChatUtils.fixColors(lore));
      }

      String displayName = itemConfig.getString("name");
      if (org.apache.commons.lang3.StringUtils.isNotEmpty(displayName)) {
         String resolvedDisplayName = ChatUtils.fixColors(displayName);
         String plainDisplayName = resolvedDisplayName == null ? null : org.bukkit.ChatColor.stripColor(resolvedDisplayName);
         itemMeta.setDisplayName(
            resolvedDisplayName == null || resolvedDisplayName.isEmpty() || plainDisplayName == null || plainDisplayName.trim().isEmpty()
               ? " "
               : resolvedDisplayName
         );
      }

      applyItemFlags(itemConfig, itemMeta);
      if (itemConfig.getBoolean("unbreakable")) {
         setUnbreakable(itemMeta);
      }
      String modelValue = firstNonBlank(itemConfig.getString("model"), ConfigurationKeys.getString(itemConfig, "custom-model-data"));
      if (ItemRuntimeSupport.current().supportsCustomModelData() && org.apache.commons.lang3.StringUtils.isNotEmpty(modelValue)) {
         itemMeta.setCustomModelData(parseModel(modelValue));
      }

      itemStack.setItemMeta(itemMeta);
      return itemStack;
   }

   private static void applyItemFlags(ConfigurationSection itemConfig, ItemMeta itemMeta) {
      List<String> flagNames = itemConfig.getStringList("flags");
      if (CollectionUtils.isEmpty(flagNames)) {
         return;
      }

      List<ItemFlag> flags = new ArrayList<>();
      for (String flagName : flagNames) {
         try {
            flags.add(ItemFlag.valueOf(flagName.toUpperCase()));
         } catch (IllegalArgumentException exception) {
            throw new InvalidItemFlagException();
         }
      }

      itemMeta.addItemFlags(flags.toArray(new ItemFlag[0]));
      if (ItemRuntimeSupport.current().supportsAttributeModifierReset() && flags.contains(ItemFlag.HIDE_ATTRIBUTES)) {
         itemMeta.setAttributeModifiers(ImmutableMultimap.of());
      }
   }

   private static int parseModel(String model) {
      try {
         return Integer.parseInt(model);
      } catch (NumberFormatException exception) {
         throw new InvalidModelException();
      }
   }

   private static ItemStack applyGlow(ConfigurationSection itemConfig, ItemStack itemStack) {
      if (!itemConfig.getBoolean("glow", false) || !itemStack.getEnchantments().isEmpty()) {
         return itemStack;
      }

      Enchantment glowEnchantment = itemStack.getType().name().contains("ROD") ? Enchantment.SILK_TOUCH : Enchantment.LURE;
      itemStack.addUnsafeEnchantment(glowEnchantment, 1);
      ItemMeta itemMeta = itemStack.getItemMeta();
      itemMeta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
      itemStack.setItemMeta(itemMeta);
      return itemStack;
   }

   private static void setUnbreakable(ItemMeta itemMeta) {
      if (ItemRuntimeSupport.current().supportsUnbreakableApi()) {
         itemMeta.setUnbreakable(true);
         return;
      }

      try {
         Method spigotMethod = ItemMeta.class.getDeclaredMethod("spigot");
         spigotMethod.setAccessible(true);
         Object spigotMeta = spigotMethod.invoke(itemMeta);
         Method setUnbreakableMethod = spigotMeta.getClass().getDeclaredMethod("setUnbreakable", Boolean.TYPE);
         setUnbreakableMethod.setAccessible(true);
         setUnbreakableMethod.invoke(spigotMeta, true);
      } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException exception) {
         throw new ItemLoadException("Failed to set unbreakable tag on an item");
      }
   }

   private static String getStringAlias(ConfigurationSection section, String... keys) {
      for (String key : keys) {
         String value = section.getString(key);
         if (org.apache.commons.lang3.StringUtils.isNotEmpty(value)) {
            return value;
         }
      }
      return null;
   }

   private static boolean containsPlaceholders(String value) {
      return value != null && value.contains("%");
   }

   private static DyeColor getDyeColor(String colorName) {
      try {
         return DyeColor.valueOf(colorName.toUpperCase());
      } catch (IllegalArgumentException exception) {
         throw new InvalidDyeColorException();
      }
   }

   private static Color getFireworkColor(String colorName) {
      return getDyeColor(colorName).getFireworkColor();
   }

   private static void applyBannerPatterns(java.util.function.Consumer<Pattern> consumer, ConfigurationSection patternsConfig, List<String> bannerMetaLines) {
      if (patternsConfig != null) {
         for (String patternKey : patternsConfig.getKeys(false)) {
            addBannerPattern(consumer, patternsConfig.getString(patternKey + ".color", "BLACK"), patternsConfig.getString(patternKey + ".type", "BASE"));
         }
      }

      for (String bannerMetaLine : bannerMetaLines) {
         String[] parts = bannerMetaLine.split(";");
         if (parts.length >= 2) {
            addBannerPattern(consumer, parts[0].trim(), parts[1].trim());
         }
      }
   }

   private static void addBannerPattern(java.util.function.Consumer<Pattern> consumer, String colorName, String patternName) {
      try {
         consumer.accept(new Pattern(getDyeColor(colorName), PatternType.valueOf(patternName)));
      } catch (IllegalArgumentException ignored) {
      }
   }

   private static PotionEffect parsePotionEffect(String effectLine) {
      String[] parts = effectLine.split(";");
      if (parts.length < 3) {
         return null;
      }

      PotionEffectType effectType = PotionEffectType.getByName(parts[0].trim().toUpperCase());
      Integer duration = parseInteger(parts[1].trim());
      Integer amplifier = parseInteger(parts[2].trim());
      return effectType == null || duration == null || amplifier == null ? null : new PotionEffect(effectType, duration, amplifier);
   }

   private static Integer parseInteger(String value) {
      try {
         return Integer.parseInt(value);
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static String firstNonBlank(String... values) {
      for (String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }
}
