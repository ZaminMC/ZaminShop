package com.zamin.zaminshop.platform.item;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import com.zamin.zaminshop.exception.item.InvalidMaterialException;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.apache.commons.lang.StringUtils;
import org.bukkit.Material;

public final class MaterialNameResolver {
   private static final Map<String, String> LEGACY_ALIASES = new HashMap<>();
   private static final Map<String, LegacyMaterialReference> MODERN_TO_LEGACY = new HashMap<>();
   private static final Map<String, LegacyColorFamily> LEGACY_COLOR_FAMILIES = new LinkedHashMap<>();
   private static final Map<String, Integer> LEGACY_DYE_DAMAGE = new LinkedHashMap<>();
   private static final Set<String> WARNED_NUMERIC_INPUTS = Collections.synchronizedSet(new HashSet<>());
   private static final String[] COLOR_ORDER = new String[]{"WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY", "SILVER", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"};
   private static final String[] DYE_COLOR_ORDER = new String[]{"BLACK", "RED", "GREEN", "BROWN", "BLUE", "PURPLE", "CYAN", "SILVER", "GRAY", "PINK", "LIME", "YELLOW", "LIGHT_BLUE", "MAGENTA", "ORANGE", "WHITE"};

   static {
      registerLegacyAlias("SNOWBALL", "SNOW_BALL");
      registerLegacyAlias("WHEAT_SEEDS", "SEEDS");
      registerLegacyAlias("MELON_SLICE", "MELON");
      registerLegacyAlias("NETHER_WART", "NETHER_STALK");
      registerLegacyAlias("FIREWORK_STAR", "FIREWORK_CHARGE");
      registerLegacyAlias("FIRE_CHARGE", "FIREBALL");
      registerLegacyAlias("OAK_SIGN", "SIGN");
      registerLegacyAlias("OAK_WALL_SIGN", "SIGN");
      registerLegacyAlias("OAK_BOAT", "BOAT");
      registerLegacyAlias("CLOCK", "WATCH");
      registerLegacyAlias("CARROT", "CARROT_ITEM");
      registerLegacyAlias("POTATO", "POTATO_ITEM");
      registerLegacyAlias("WRITABLE_BOOK", "BOOK_AND_QUILL");
      registerLegacyAlias("BREWING_STAND", "BREWING_STAND_ITEM");
      registerLegacyAlias("CAULDRON", "CAULDRON_ITEM");
      registerLegacyAlias("REDSTONE_TORCH", "REDSTONE_TORCH_ON");
      registerLegacyAlias("RED_BED", "BED");
      registerLegacyAlias("LEAD", "LEASH");
      registerLegacyAlias("STONEBRICKS", "SMOOTH_BRICK");
      registerLegacyAlias("STONE_BRICK", "SMOOTH_BRICK");
      registerLegacyAlias("STONE_BRICKS", "SMOOTH_BRICK");
      registerLegacyAlias("MOSSY_STONE_BRICKS", "SMOOTH_BRICK:1");
      registerLegacyAlias("CRACKED_STONE_BRICKS", "SMOOTH_BRICK:2");
      registerLegacyAlias("CHISELED_STONE_BRICKS", "SMOOTH_BRICK:3");
      registerLegacyAlias("GRASS_BLOCK", "GRASS");
      registerLegacyAlias("RED_SAND", "SAND:1");
      registerLegacyAlias("GRANITE", "STONE:1");
      registerLegacyAlias("POLISHED_GRANITE", "STONE:2");
      registerLegacyAlias("DIORITE", "STONE:3");
      registerLegacyAlias("POLISHED_DIORITE", "STONE:4");
      registerLegacyAlias("ANDESITE", "STONE:5");
      registerLegacyAlias("POLISHED_ANDESITE", "STONE:6");
      registerLegacyAlias("COARSE_DIRT", "DIRT:1");
      registerLegacyAlias("PODZOL", "DIRT:2");
      registerLegacyAlias("PRISMARINE_BRICKS", "PRISMARINE:1");
      registerLegacyAlias("DARK_PRISMARINE", "PRISMARINE:2");
      registerLegacyAlias("PLAYER_HEAD", "SKULL_ITEM:3");
      registerLegacyAlias("PLAYER_WALL_HEAD", "SKULL_ITEM:3");
      registerLegacyAlias("GOLDEN_HELMET", "GOLD_HELMET");
      registerLegacyAlias("GOLDEN_CHESTPLATE", "GOLD_CHESTPLATE");
      registerLegacyAlias("GOLDEN_LEGGINGS", "GOLD_LEGGINGS");
      registerLegacyAlias("GOLDEN_BOOTS", "GOLD_BOOTS");
      registerLegacyAlias("WOODEN_SWORD", "WOOD_SWORD");
      registerLegacyAlias("GOLDEN_SWORD", "GOLD_SWORD");
      registerLegacyAlias("WOODEN_PICKAXE", "WOOD_PICKAXE");
      registerLegacyAlias("GOLDEN_PICKAXE", "GOLD_PICKAXE");
      registerLegacyAlias("WOODEN_AXE", "WOOD_AXE");
      registerLegacyAlias("GOLDEN_AXE", "GOLD_AXE");
      registerLegacyAlias("WOODEN_SHOVEL", "WOOD_SPADE");
      registerLegacyAlias("STONE_SHOVEL", "STONE_SPADE");
      registerLegacyAlias("IRON_SHOVEL", "IRON_SPADE");
      registerLegacyAlias("DIAMOND_SHOVEL", "DIAMOND_SPADE");
      registerLegacyAlias("GOLDEN_SHOVEL", "GOLD_SPADE");
      registerLegacyAlias("WOODEN_HOE", "WOOD_HOE");
      registerLegacyAlias("GOLDEN_HOE", "GOLD_HOE");
      registerLegacyAlias("OAK_SAPLING", "SAPLING:0");
      registerLegacyAlias("SPRUCE_SAPLING", "SAPLING:1");
      registerLegacyAlias("BIRCH_SAPLING", "SAPLING:2");
      registerLegacyAlias("JUNGLE_SAPLING", "SAPLING:3");
      registerLegacyAlias("ACACIA_SAPLING", "SAPLING:4");
      registerLegacyAlias("DARK_OAK_SAPLING", "SAPLING:5");
      registerLegacyAlias("OAK_LOG", "LOG:0");
      registerLegacyAlias("SPRUCE_LOG", "LOG:1");
      registerLegacyAlias("BIRCH_LOG", "LOG:2");
      registerLegacyAlias("JUNGLE_LOG", "LOG:3");
      registerLegacyAlias("ACACIA_LOG", "LOG_2:0");
      registerLegacyAlias("DARK_OAK_LOG", "LOG_2:1");
      registerLegacyAlias("OAK_LEAVES", "LEAVES:0");
      registerLegacyAlias("SPRUCE_LEAVES", "LEAVES:1");
      registerLegacyAlias("BIRCH_LEAVES", "LEAVES:2");
      registerLegacyAlias("JUNGLE_LEAVES", "LEAVES:3");
      registerLegacyAlias("ACACIA_LEAVES", "LEAVES_2:0");
      registerLegacyAlias("DARK_OAK_LEAVES", "LEAVES_2:1");
      registerLegacyAlias("DANDELION", "YELLOW_FLOWER:0");
      registerLegacyAlias("POPPY", "RED_ROSE:0");
      registerLegacyAlias("BLUE_ORCHID", "RED_ROSE:1");
      registerLegacyAlias("ALLIUM", "RED_ROSE:2");
      registerLegacyAlias("AZURE_BLUET", "RED_ROSE:3");
      registerLegacyAlias("RED_TULIP", "RED_ROSE:4");
      registerLegacyAlias("ORANGE_TULIP", "RED_ROSE:5");
      registerLegacyAlias("WHITE_TULIP", "RED_ROSE:6");
      registerLegacyAlias("PINK_TULIP", "RED_ROSE:7");
      registerLegacyAlias("OXEYE_DAISY", "RED_ROSE:8");
      registerLegacyAlias("SUNFLOWER", "DOUBLE_PLANT:0");
      registerLegacyAlias("LILAC", "DOUBLE_PLANT:1");
      registerLegacyAlias("ROSE_BUSH", "DOUBLE_PLANT:4");
      registerLegacyAlias("PEONY", "DOUBLE_PLANT:5");
      registerLegacyAlias("BLACK_BANNER", "BANNER:0");
      registerLegacyAlias("RED_BANNER", "BANNER:1");
      registerLegacyAlias("GREEN_BANNER", "BANNER:2");
      registerLegacyAlias("BROWN_BANNER", "BANNER:3");
      registerLegacyAlias("BLUE_BANNER", "BANNER:4");
      registerLegacyAlias("PURPLE_BANNER", "BANNER:5");
      registerLegacyAlias("CYAN_BANNER", "BANNER:6");
      registerLegacyAlias("LIGHT_GRAY_BANNER", "BANNER:7");
      registerLegacyAlias("GRAY_BANNER", "BANNER:8");
      registerLegacyAlias("PINK_BANNER", "BANNER:9");
      registerLegacyAlias("LIME_BANNER", "BANNER:10");
      registerLegacyAlias("YELLOW_BANNER", "BANNER:11");
      registerLegacyAlias("LIGHT_BLUE_BANNER", "BANNER:12");
      registerLegacyAlias("MAGENTA_BANNER", "BANNER:13");
      registerLegacyAlias("ORANGE_BANNER", "BANNER:14");
      registerLegacyAlias("WHITE_BANNER", "BANNER:15");
      registerLegacyAlias("SPLASH_POTION", "POTION");
      registerLegacyAlias("TERRACOTTA", "HARD_CLAY");
      registerLegacyAlias("END_STONE", "ENDER_STONE");
      registerLegacyAlias("ENCHANTING_TABLE", "ENCHANTMENT_TABLE");
      registerLegacyAlias("GUNPOWDER", "SULPHUR");
      registerLegacyAlias("INK_SAC", "INK_SACK");
      registerLegacyAlias("ENCHANTED_GOLDEN_APPLE", "GOLDEN_APPLE:1");
      registerLegacyAlias("MUSHROOM_STEW", "MUSHROOM_SOUP");
      registerLegacyAlias("COOKED_COD", "COOKED_FISH:0");
      registerLegacyAlias("COOKED_SALMON", "COOKED_FISH:1");
      registerLegacyAlias("COOKED_PORKCHOP", "GRILLED_PORK");

      registerModernAlias("SMOOTH_BRICK", 0, "STONE_BRICKS");
      registerModernAlias("SMOOTH_BRICK", 1, "MOSSY_STONE_BRICKS");
      registerModernAlias("SMOOTH_BRICK", 2, "CRACKED_STONE_BRICKS");
      registerModernAlias("SMOOTH_BRICK", 3, "CHISELED_STONE_BRICKS");
      registerModernAlias("GRASS", 0, "GRASS_BLOCK");
      registerModernAlias("SAND", 1, "RED_SAND");
      registerModernAlias("STONE", 1, "GRANITE");
      registerModernAlias("STONE", 2, "POLISHED_GRANITE");
      registerModernAlias("STONE", 3, "DIORITE");
      registerModernAlias("STONE", 4, "POLISHED_DIORITE");
      registerModernAlias("STONE", 5, "ANDESITE");
      registerModernAlias("STONE", 6, "POLISHED_ANDESITE");
      registerModernAlias("DIRT", 1, "COARSE_DIRT");
      registerModernAlias("DIRT", 2, "PODZOL");
      registerModernAlias("PRISMARINE", 1, "PRISMARINE_BRICKS");
      registerModernAlias("PRISMARINE", 2, "DARK_PRISMARINE");
      registerModernAlias("SKULL_ITEM", 3, "PLAYER_HEAD");
      registerModernAlias("SAPLING", 0, "OAK_SAPLING");
      registerModernAlias("SAPLING", 1, "SPRUCE_SAPLING");
      registerModernAlias("SAPLING", 2, "BIRCH_SAPLING");
      registerModernAlias("SAPLING", 3, "JUNGLE_SAPLING");
      registerModernAlias("SAPLING", 4, "ACACIA_SAPLING");
      registerModernAlias("SAPLING", 5, "DARK_OAK_SAPLING");
      registerModernAlias("LOG", 0, "OAK_LOG");
      registerModernAlias("LOG", 1, "SPRUCE_LOG");
      registerModernAlias("LOG", 2, "BIRCH_LOG");
      registerModernAlias("LOG", 3, "JUNGLE_LOG");
      registerModernAlias("LOG_2", 0, "ACACIA_LOG");
      registerModernAlias("LOG_2", 1, "DARK_OAK_LOG");
      registerModernAlias("LEAVES", 0, "OAK_LEAVES");
      registerModernAlias("LEAVES", 1, "SPRUCE_LEAVES");
      registerModernAlias("LEAVES", 2, "BIRCH_LEAVES");
      registerModernAlias("LEAVES", 3, "JUNGLE_LEAVES");
      registerModernAlias("LEAVES_2", 0, "ACACIA_LEAVES");
      registerModernAlias("LEAVES_2", 1, "DARK_OAK_LEAVES");
      registerModernAlias("YELLOW_FLOWER", 0, "DANDELION");
      registerModernAlias("RED_ROSE", 0, "POPPY");
      registerModernAlias("RED_ROSE", 1, "BLUE_ORCHID");
      registerModernAlias("RED_ROSE", 2, "ALLIUM");
      registerModernAlias("RED_ROSE", 3, "AZURE_BLUET");
      registerModernAlias("RED_ROSE", 4, "RED_TULIP");
      registerModernAlias("RED_ROSE", 5, "ORANGE_TULIP");
      registerModernAlias("RED_ROSE", 6, "WHITE_TULIP");
      registerModernAlias("RED_ROSE", 7, "PINK_TULIP");
      registerModernAlias("RED_ROSE", 8, "OXEYE_DAISY");
      registerModernAlias("DOUBLE_PLANT", 0, "SUNFLOWER");
      registerModernAlias("DOUBLE_PLANT", 1, "LILAC");
      registerModernAlias("DOUBLE_PLANT", 4, "ROSE_BUSH");
      registerModernAlias("DOUBLE_PLANT", 5, "PEONY");
      registerModernAlias("BANNER", 0, "BLACK_BANNER");
      registerModernAlias("BANNER", 1, "RED_BANNER");
      registerModernAlias("BANNER", 2, "GREEN_BANNER");
      registerModernAlias("BANNER", 3, "BROWN_BANNER");
      registerModernAlias("BANNER", 4, "BLUE_BANNER");
      registerModernAlias("BANNER", 5, "PURPLE_BANNER");
      registerModernAlias("BANNER", 6, "CYAN_BANNER");
      registerModernAlias("BANNER", 7, "LIGHT_GRAY_BANNER");
      registerModernAlias("BANNER", 8, "GRAY_BANNER");
      registerModernAlias("BANNER", 9, "PINK_BANNER");
      registerModernAlias("BANNER", 10, "LIME_BANNER");
      registerModernAlias("BANNER", 11, "YELLOW_BANNER");
      registerModernAlias("BANNER", 12, "LIGHT_BLUE_BANNER");
      registerModernAlias("BANNER", 13, "MAGENTA_BANNER");
      registerModernAlias("BANNER", 14, "ORANGE_BANNER");
      registerModernAlias("BANNER", 15, "WHITE_BANNER");
      registerModernAlias("HARD_CLAY", 0, "TERRACOTTA");
      registerModernAlias("ENDER_STONE", 0, "END_STONE");
      registerModernAlias("ENCHANTMENT_TABLE", 0, "ENCHANTING_TABLE");
      registerModernAlias("SULPHUR", 0, "GUNPOWDER");
      registerModernAlias("GOLD_HELMET", 0, "GOLDEN_HELMET");
      registerModernAlias("GOLD_CHESTPLATE", 0, "GOLDEN_CHESTPLATE");
      registerModernAlias("GOLD_LEGGINGS", 0, "GOLDEN_LEGGINGS");
      registerModernAlias("GOLD_BOOTS", 0, "GOLDEN_BOOTS");
      registerModernAlias("WOOD_SWORD", 0, "WOODEN_SWORD");
      registerModernAlias("GOLD_SWORD", 0, "GOLDEN_SWORD");
      registerModernAlias("WOOD_PICKAXE", 0, "WOODEN_PICKAXE");
      registerModernAlias("GOLD_PICKAXE", 0, "GOLDEN_PICKAXE");
      registerModernAlias("WOOD_AXE", 0, "WOODEN_AXE");
      registerModernAlias("GOLD_AXE", 0, "GOLDEN_AXE");
      registerModernAlias("WOOD_SPADE", 0, "WOODEN_SHOVEL");
      registerModernAlias("STONE_SPADE", 0, "STONE_SHOVEL");
      registerModernAlias("IRON_SPADE", 0, "IRON_SHOVEL");
      registerModernAlias("DIAMOND_SPADE", 0, "DIAMOND_SHOVEL");
      registerModernAlias("GOLD_SPADE", 0, "GOLDEN_SHOVEL");
      registerModernAlias("WOOD_HOE", 0, "WOODEN_HOE");
      registerModernAlias("GOLD_HOE", 0, "GOLDEN_HOE");
      registerModernAlias("BED", 0, "RED_BED");
      registerModernAlias("WATCH", 0, "CLOCK");
      registerModernAlias("CARROT_ITEM", 0, "CARROT");
      registerModernAlias("POTATO_ITEM", 0, "POTATO");
      registerModernAlias("BOOK_AND_QUILL", 0, "WRITABLE_BOOK");
      registerModernAlias("BREWING_STAND_ITEM", 0, "BREWING_STAND");
      registerModernAlias("CAULDRON_ITEM", 0, "CAULDRON");
      registerModernAlias("REDSTONE_TORCH_ON", 0, "REDSTONE_TORCH");
      registerModernAlias("LEASH", 0, "LEAD");
      registerModernAlias("FIREBALL", 0, "FIRE_CHARGE");
      registerModernAlias("GOLDEN_APPLE", 1, "ENCHANTED_GOLDEN_APPLE");
      registerModernAlias("MUSHROOM_SOUP", 0, "MUSHROOM_STEW");
      registerModernAlias("COOKED_FISH", 0, "COOKED_COD");
      registerModernAlias("COOKED_FISH", 1, "COOKED_SALMON");
      registerModernAlias("GRILLED_PORK", 0, "COOKED_PORKCHOP");

      registerColorFamily("WOOL", "WOOL");
      registerColorFamily("STAINED_GLASS", "STAINED_GLASS");
      registerColorFamily("STAINED_GLASS_PANE", "STAINED_GLASS_PANE");
      registerColorFamily("STAINED_CLAY", "TERRACOTTA");
      registerColorFamily("CARPET", "CARPET");

      registerDyeAliases();
   }

   private MaterialNameResolver() {
   }

   public static ResolvedMaterial resolve(String materialName, String damageValue) {
      short damage = parseDamage(damageValue);
      return resolve(materialName, damage);
   }

   public static ResolvedMaterial resolve(String materialName, short damage) {
      if (StringUtils.isBlank(materialName)) {
         throw new InvalidMaterialException("Missing material name.");
      } else {
         ParsedMaterialInput parsedInput = parseMaterialInput(materialName, damage);
         String token = parsedInput.token;
         damage = parsedInput.damage;

         ResolvedMaterial numericResolved = tryResolveNumericId(token, damage, materialName);
         if (numericResolved != null) {
            return numericResolved;
         }

         if (isLegacyRuntime()) {
            ResolvedMaterial aliasResolved = tryResolveAlias(token, damage);
            if (aliasResolved != null) {
               return aliasResolved;
            }
         }

         ResolvedMaterial resolved = tryResolveDirect(token, damage);
         if (resolved != null) {
            return resolved;
         }

         resolved = tryResolveAlias(token, damage);
         if (resolved != null) {
            return resolved;
         }

         String suggestion = suggestMaterial(token);
         String message = "Unknown material '" + materialName + "'";
         if (suggestion != null) {
            message = message + ". Did you mean '" + suggestion + "'?";
         }

         throw new InvalidMaterialException(message + ".");
      }
   }

   private static boolean isLegacyRuntime() {
      try {
         return NmsUtils.isNmsVersionLowerThan(NmsVersion.v1_13);
      } catch (RuntimeException exception) {
         return false;
      }
   }

   public static String describeLegacyAlias(String materialName) {
      ParsedMaterialInput parsedInput = parseMaterialInput(materialName, (short)0);
      LegacyMaterialReference reference = parseLegacyAlias(parsedInput.token);
      if (reference != null) {
         return reference.hasOwnDamage() ? reference.getMaterialName() + ":" + reference.getDamage() : reference.getMaterialName();
      }

      reference = tryTranslateModernColoredMaterial(parsedInput.token);
      if (reference != null) {
         return reference.getMaterialName() + ":" + reference.getDamage();
      }

      reference = tryTranslateModernDye(parsedInput.token);
      return reference == null ? null : reference.getMaterialName() + ":" + reference.getDamage();
   }

   private static ParsedMaterialInput parseMaterialInput(String materialName, short damage) {
      String normalizedName = normalizeMaterialName(materialName);
      String[] split = normalizedName.split(":");
      if (split.length == 1) {
         return new ParsedMaterialInput(split[0], damage);
      } else if (split.length == 2 && isNumeric(split[1])) {
         return new ParsedMaterialInput(split[0], parseDamage(split[1]));
      } else if (split.length >= 2 && isNumeric(split[split.length - 1])) {
         return new ParsedMaterialInput(split[split.length - 2], parseDamage(split[split.length - 1]));
      } else {
         return new ParsedMaterialInput(split[split.length - 1], damage);
      }
   }

   private static ResolvedMaterial tryResolveDirect(String token, short damage) {
      Material directMaterial = Material.getMaterial(token);
      if (directMaterial == null) {
         return null;
      } else {
         String canonicalName = toCanonicalModernName(directMaterial, damage);
         if (NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13)) {
            ResolvedMaterial translatedMaterial = tryTranslateLegacyDataToModern(directMaterial, damage);
            if (translatedMaterial != null) {
               return translatedMaterial;
            }
         }

         return new ResolvedMaterial(directMaterial, damage, canonicalName, false);
      }
   }

   private static ResolvedMaterial tryResolveNumericId(String token, short damage, String originalInput) {
      if (!isNumeric(token)) {
         return null;
      } else {
         Material material = resolveMaterialByNumericId(Integer.parseInt(token));
         if (material == null) {
            return null;
         } else {
            ResolvedMaterial resolved = tryResolveDirect(material.name(), damage);
            if (resolved != null) {
               warnNumericMaterialUse(originalInput, resolved);
            }

            return resolved;
         }
      }
   }

   private static ResolvedMaterial tryResolveAlias(String token, short damage) {
      if (NmsUtils.isNmsVersionLowerThan(NmsVersion.v1_13)) {
         LegacyMaterialReference legacyReference = parseLegacyAlias(token);
         if (legacyReference != null) {
            Material material = Material.getMaterial(legacyReference.getMaterialName());
            if (material != null) {
               short resolvedDamage = legacyReference.hasOwnDamage() ? legacyReference.getDamage() : damage;
               return new ResolvedMaterial(material, resolvedDamage, token, true);
            }
         }

         LegacyMaterialReference colorReference = tryTranslateModernColoredMaterial(token);
         if (colorReference != null) {
            Material material = Material.getMaterial(colorReference.getMaterialName());
            if (material != null) {
               return new ResolvedMaterial(material, colorReference.getDamage(), colorReference.getMaterialName(), true);
            }
         }

         LegacyMaterialReference dyeReference = tryTranslateModernDye(token);
         if (dyeReference != null) {
            Material material = Material.getMaterial(dyeReference.getMaterialName());
            if (material != null) {
               return new ResolvedMaterial(material, dyeReference.getDamage(), token, true);
            }
         }
      } else {
         ResolvedMaterial modernMaterial = tryTranslateLegacyAliasToModern(token, damage);
         if (modernMaterial != null) {
            return modernMaterial;
         }
      }

      return null;
   }

   private static ResolvedMaterial tryTranslateLegacyAliasToModern(String token, short damage) {
      LegacyMaterialReference reference = new LegacyMaterialReference(token, damage, false);
      String lookupKey = buildLegacyLookupKey(reference.getMaterialName(), reference.getDamage());
      if (MODERN_TO_LEGACY.containsKey(lookupKey)) {
         Material material = Material.getMaterial(MODERN_TO_LEGACY.get(lookupKey).getMaterialName());
         if (material != null) {
            return new ResolvedMaterial(material, (short)0, material.name(), true);
         }
      }

      if (LEGACY_COLOR_FAMILIES.containsKey(token)) {
         LegacyColorFamily family = LEGACY_COLOR_FAMILIES.get(token);
         Material material = family.toModernMaterial(damage);
         if (material != null) {
            return new ResolvedMaterial(material, (short)0, material.name(), true);
         }
      }

      if (token.equals("INK_SACK")) {
         String modernDyeName = toModernDyeName(damage);
         if (modernDyeName != null) {
            Material material = Material.getMaterial(modernDyeName);
            if (material != null) {
               return new ResolvedMaterial(material, (short)0, material.name(), true);
            }

            Material legacyInkSack = Material.getMaterial("INK_SACK");
            if (legacyInkSack != null) {
               return new ResolvedMaterial(legacyInkSack, damage, modernDyeName, true);
            }
         }
      }

      return null;
   }

   private static ResolvedMaterial tryTranslateLegacyDataToModern(Material material, short damage) {
      String lookupKey = buildLegacyLookupKey(material.name(), damage);
      LegacyMaterialReference remappedReference = MODERN_TO_LEGACY.get(lookupKey);
      if (remappedReference != null) {
         Material remappedMaterial = Material.getMaterial(remappedReference.getMaterialName());
         if (remappedMaterial != null) {
            return new ResolvedMaterial(remappedMaterial, (short)0, remappedMaterial.name(), true);
         }
      }

      LegacyColorFamily family = LEGACY_COLOR_FAMILIES.get(material.name());
      if (family != null) {
         Material remappedMaterial = family.toModernMaterial(damage);
         if (remappedMaterial != null) {
            return new ResolvedMaterial(remappedMaterial, (short)0, remappedMaterial.name(), true);
         }
      }

      if (material.name().equals("INK_SACK")) {
         String modernDyeName = toModernDyeName(damage);
         if (modernDyeName != null) {
            Material remappedMaterial = Material.getMaterial(modernDyeName);
            if (remappedMaterial != null) {
               return new ResolvedMaterial(remappedMaterial, (short)0, remappedMaterial.name(), true);
            }

            return new ResolvedMaterial(material, damage, modernDyeName, true);
         }
      }

      return null;
   }

   private static LegacyMaterialReference tryTranslateModernColoredMaterial(String token) {
      for(LegacyColorFamily family : LEGACY_COLOR_FAMILIES.values()) {
         LegacyMaterialReference reference = family.toLegacyMaterial(token);
         if (reference != null) {
            return reference;
         }
      }

      return null;
   }

   private static LegacyMaterialReference parseLegacyAlias(String token) {
      String alias = LEGACY_ALIASES.get(token);
      if (alias == null) {
         return null;
      } else {
         String[] aliasParts = alias.split(":");
         short aliasDamage = aliasParts.length >= 2 ? parseDamage(aliasParts[1]) : 0;
         return new LegacyMaterialReference(aliasParts[0], aliasDamage, aliasParts.length >= 2);
      }
   }

   private static String toCanonicalModernName(Material material, short damage) {
      String lookupKey = buildLegacyLookupKey(material.name(), damage);
      LegacyMaterialReference remappedReference = MODERN_TO_LEGACY.get(lookupKey);
      if (remappedReference != null) {
         return remappedReference.getMaterialName();
      } else {
      LegacyColorFamily family = LEGACY_COLOR_FAMILIES.get(material.name());
      if (family == null) {
         if (material.name().equals("INK_SACK")) {
            String modernDyeName = toModernDyeName(damage);
            if (modernDyeName != null) {
               return modernDyeName;
            }
         }

         return material.name();
      } else {
         Material remappedMaterial = family.toModernMaterial(damage);
         return remappedMaterial == null ? material.name() : remappedMaterial.name();
      }
      }
   }

   private static short parseDamage(String value) {
      if (StringUtils.isBlank(value)) {
         return 0;
      } else {
         try {
            return Short.parseShort(value.trim());
         } catch (NumberFormatException exception) {
            return 0;
         }
      }
   }

   private static boolean isNumeric(String value) {
      if (StringUtils.isBlank(value)) {
         return false;
      } else {
         for(int index = 0; index < value.length(); ++index) {
            if (!Character.isDigit(value.charAt(index))) {
               return false;
            }
         }

         return true;
      }
   }

   private static Material resolveMaterialByNumericId(int materialId) {
      try {
         java.lang.reflect.Method getMaterialMethod = Material.class.getMethod("getMaterial", Integer.TYPE);
         Object resolvedMaterial = getMaterialMethod.invoke((Object)null, materialId);
         return resolvedMaterial instanceof Material ? (Material)resolvedMaterial : null;
      } catch (Exception exception) {
         return null;
      }
   }

   private static void warnNumericMaterialUse(String originalInput, ResolvedMaterial resolvedMaterial) {
      if (WARNED_NUMERIC_INPUTS.add(originalInput)) {
         ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
         if (plugin != null) {
            plugin.warning("Config warning: numeric material id '" + originalInput + "' is deprecated. Use 'minecraft:" + resolvedMaterial.getNormalizedName().toLowerCase(Locale.ROOT) + "' instead.");
         }
      }
   }

   private static String normalizeMaterialName(String materialName) {
      return materialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
   }

   private static String suggestMaterial(String token) {
      String bestMatch = null;
      int bestDistance = Integer.MAX_VALUE;

      for(Material material : Material.values()) {
         String candidate = material.name();
         int distance = StringUtils.getLevenshteinDistance(token, candidate);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestMatch = candidate;
         }
      }

      for(String alias : LEGACY_ALIASES.keySet()) {
         int distance = StringUtils.getLevenshteinDistance(token, alias);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestMatch = alias;
         }
      }

      return bestDistance <= 5 ? bestMatch : null;
   }

   private static String buildLegacyLookupKey(String materialName, short damage) {
      return normalizeMaterialName(materialName) + ":" + damage;
   }

   private static void registerLegacyAlias(String modernName, String legacyAlias) {
      LEGACY_ALIASES.put(modernName, legacyAlias);
   }

   private static void registerModernAlias(String legacyMaterial, int damage, String modernMaterial) {
      MODERN_TO_LEGACY.put(buildLegacyLookupKey(legacyMaterial, (short)damage), new LegacyMaterialReference(modernMaterial, (short)0, true));
   }

   private static void registerColorFamily(String legacyMaterial, String modernSuffix) {
      LEGACY_COLOR_FAMILIES.put(legacyMaterial, new LegacyColorFamily(legacyMaterial, modernSuffix));
   }

   private static void registerDyeAliases() {
      for(int index = 0; index < DYE_COLOR_ORDER.length; ++index) {
         String color = DYE_COLOR_ORDER[index];
         LEGACY_DYE_DAMAGE.put(color + "_DYE", index);
      }

      LEGACY_DYE_DAMAGE.put("BONE_MEAL", 15);
      LEGACY_DYE_DAMAGE.put("ROSE_RED", 1);
      LEGACY_DYE_DAMAGE.put("CACTUS_GREEN", 2);
      LEGACY_DYE_DAMAGE.put("COCOA_BEANS", 3);
      LEGACY_DYE_DAMAGE.put("LAPIS_LAZULI", 4);
      LEGACY_DYE_DAMAGE.put("DANDELION_YELLOW", 11);
      LEGACY_DYE_DAMAGE.put("LIGHT_GRAY_DYE", 7);
   }

   private static LegacyMaterialReference tryTranslateModernDye(String token) {
      Integer damage = LEGACY_DYE_DAMAGE.get(token);
      return damage == null ? null : new LegacyMaterialReference("INK_SACK", damage.shortValue(), true);
   }

   private static String toModernDyeName(short damage) {
      if (damage < 0 || damage >= DYE_COLOR_ORDER.length) {
         return null;
      } else {
         return DYE_COLOR_ORDER[damage] + "_DYE";
      }
   }

   private static final class LegacyMaterialReference {
      private final String materialName;
      private final short damage;
      private final boolean ownDamage;

      private LegacyMaterialReference(String materialName, short damage, boolean ownDamage) {
         this.materialName = materialName;
         this.damage = damage;
         this.ownDamage = ownDamage;
      }

      public String getMaterialName() {
         return this.materialName;
      }

      public short getDamage() {
         return this.damage;
      }

      public boolean hasOwnDamage() {
         return this.ownDamage;
      }
   }

   private static final class ParsedMaterialInput {
      private final String token;
      private final short damage;

      private ParsedMaterialInput(String token, short damage) {
         this.token = token;
         this.damage = damage;
      }
   }

   private static final class LegacyColorFamily {
      private final String legacyMaterial;
      private final String modernSuffix;

      private LegacyColorFamily(String legacyMaterial, String modernSuffix) {
         this.legacyMaterial = legacyMaterial;
         this.modernSuffix = modernSuffix;
      }

      public Material toModernMaterial(short damage) {
         if (damage < 0 || damage >= COLOR_ORDER.length) {
            return null;
         } else {
            return Material.getMaterial(COLOR_ORDER[damage] + "_" + this.modernSuffix);
         }
      }

      public LegacyMaterialReference toLegacyMaterial(String token) {
         String suffix = "_" + this.modernSuffix;
         if (!token.endsWith(suffix)) {
            return null;
         } else {
            String colorName = token.substring(0, token.length() - suffix.length());
            int colorIndex = Arrays.asList(COLOR_ORDER).indexOf(colorName);
            return colorIndex < 0 ? null : new LegacyMaterialReference(this.legacyMaterial, (short)colorIndex, true);
         }
      }
   }
}
