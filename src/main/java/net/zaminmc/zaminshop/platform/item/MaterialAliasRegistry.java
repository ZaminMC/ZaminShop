package net.zaminmc.zaminshop.platform.item;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;

final class MaterialAliasRegistry {
   private static final String[] COLOR_ORDER = new String[]{"WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY", "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"};
   private static final String[] DYE_COLOR_ORDER = new String[]{"BLACK", "RED", "GREEN", "BROWN", "BLUE", "PURPLE", "CYAN", "LIGHT_GRAY", "GRAY", "PINK", "LIME", "YELLOW", "LIGHT_BLUE", "MAGENTA", "ORANGE", "WHITE"};
   private final Map<String, String> modernToLegacyAliases = new LinkedHashMap<>();
   private final Map<String, LegacyMaterialReference> legacyToModernAliases = new LinkedHashMap<>();
   private final Map<String, LegacyColorFamily> legacyColorFamilies = new LinkedHashMap<>();
   private final Map<String, Integer> legacyDyeDamage = new LinkedHashMap<>();
   private final Map<String, String> legacyDisplayNameOverrides = new LinkedHashMap<>();
   private final Map<String, String> legacyDirectModernAliases = new LinkedHashMap<>();
   private final Map<String, String> minimumVersionHints = new LinkedHashMap<>();

   private MaterialAliasRegistry() {
   }

   static MaterialAliasRegistry createDefault() {
      MaterialAliasRegistry registry = new MaterialAliasRegistry();
      registry.registerDefaults();
      return registry;
   }

   Map<String, String> getModernToLegacyAliases() {
      return Collections.unmodifiableMap(this.modernToLegacyAliases);
   }

   Map<String, LegacyMaterialReference> getLegacyToModernAliases() {
      return Collections.unmodifiableMap(this.legacyToModernAliases);
   }

   Map<String, LegacyColorFamily> getLegacyColorFamilies() {
      return Collections.unmodifiableMap(this.legacyColorFamilies);
   }

   Map<String, Integer> getLegacyDyeDamage() {
      return Collections.unmodifiableMap(this.legacyDyeDamage);
   }

   String getMinimumVersionHint(String materialName) {
      return this.minimumVersionHints.get(materialName);
   }

   String getLegacyDirectModernAlias(String legacyMaterialName, short damage) {
      return this.legacyDirectModernAliases.get(buildLegacyLookupKey(legacyMaterialName, damage));
   }

   String describeLegacyAlias(String materialName) {
      LegacyMaterialReference alias = this.parseLegacyAlias(materialName);
      if (alias != null) {
         return alias.hasOwnDamage() ? alias.getMaterialName() + ":" + alias.getDamage() : alias.getMaterialName();
      }

      String modernAlias = this.findLegacyAliasFromModernName(materialName);
      if (modernAlias != null) {
         return modernAlias;
      }

      alias = this.findColoredFamilyAlias(materialName);
      if (alias != null) {
         return alias.getMaterialName() + ":" + alias.getDamage();
      }

      alias = this.findModernDyeAlias(materialName);
      return alias == null ? null : alias.getMaterialName() + ":" + alias.getDamage();
   }

   LegacyMaterialReference parseLegacyAlias(String token) {
      String alias = this.modernToLegacyAliases.get(token);
      if (alias == null) {
         return null;
      }

      String[] aliasParts = alias.split(":");
      short aliasDamage = aliasParts.length >= 2 ? MaterialNameResolver.parseDamageValue(aliasParts[1]) : 0;
      return new LegacyMaterialReference(aliasParts[0], aliasDamage, aliasParts.length >= 2);
   }

   LegacyMaterialReference findColoredFamilyAlias(String token) {
      for(LegacyColorFamily family : this.legacyColorFamilies.values()) {
         LegacyMaterialReference reference = family.toLegacyMaterial(token);
         if (reference != null) {
            return reference;
         }
      }

      return null;
   }

   LegacyMaterialReference findModernDyeAlias(String token) {
      Integer damage = this.legacyDyeDamage.get(token);
      return damage == null ? null : new LegacyMaterialReference("INK_SACK", damage.shortValue(), true);
   }

   private String findLegacyAliasFromModernName(String token) {
      String normalizedToken = token.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');

      for(Map.Entry<String, LegacyMaterialReference> entry : this.legacyToModernAliases.entrySet()) {
         if (normalizedToken.equals(entry.getValue().getMaterialName())) {
            return entry.getKey();
         }
      }

      return null;
   }

   String toModernDyeName(short damage) {
      if (damage < 0 || damage >= DYE_COLOR_ORDER.length) {
         return null;
      }

      return DYE_COLOR_ORDER[damage] + "_DYE";
   }

   String toModernMaterialName(String legacyMaterialName, short damage) {
      if (legacyMaterialName == null || legacyMaterialName.trim().isEmpty()) {
         return null;
      }

      String normalizedName = legacyMaterialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
      String directModernAlias = this.legacyDirectModernAliases.get(buildLegacyLookupKey(normalizedName, damage));
      if (directModernAlias != null) {
         return directModernAlias;
      }

      LegacyMaterialReference mappedAlias = this.legacyToModernAliases.get(buildLegacyLookupKey(normalizedName, damage));
      if (mappedAlias != null) {
         return mappedAlias.getMaterialName();
      }

      LegacyColorFamily colorFamily = this.legacyColorFamilies.get(normalizedName);
      if (colorFamily != null) {
         return colorFamily.toModernMaterialName(damage);
      }

      if ("INK_SACK".equals(normalizedName)) {
         return this.toModernDyeName(damage);
      }

      return null;
   }

   String toModernDisplayName(String legacyMaterialName, short damage) {
      String displayOverride = this.legacyDisplayNameOverrides.get(buildLegacyLookupKey(legacyMaterialName, damage));
      return displayOverride != null ? displayOverride : this.toModernMaterialName(legacyMaterialName, damage);
   }

   private void registerDefaults() {
      this.registerLegacyAlias("SNOWBALL", "SNOW_BALL");
      this.registerLegacyAlias("WHEAT_SEEDS", "SEEDS");
      this.registerLegacyAlias("MELON_SLICE", "MELON");
      this.registerLegacyAlias("NETHER_WART", "NETHER_STALK");
      this.registerLegacyAlias("FIREWORK_STAR", "FIREWORK_CHARGE");
      this.registerLegacyAlias("FIRE_CHARGE", "FIREBALL");
      this.registerLegacyAlias("OAK_SIGN", "SIGN");
      this.registerLegacyAlias("OAK_WALL_SIGN", "SIGN");
      this.registerLegacyAlias("OAK_BOAT", "BOAT");
      this.registerLegacyAlias("CLOCK", "WATCH");
      this.registerLegacyAlias("CARROT", "CARROT_ITEM");
      this.registerLegacyAlias("POTATO", "POTATO_ITEM");
      this.registerLegacyAlias("WRITABLE_BOOK", "BOOK_AND_QUILL");
      this.registerLegacyAlias("BREWING_STAND", "BREWING_STAND_ITEM");
      this.registerLegacyAlias("CAULDRON", "CAULDRON_ITEM");
      this.registerLegacyAlias("FLOWER_POT", "FLOWER_POT_ITEM");
      this.registerLegacyAlias("SPAWNER", "MOB_SPAWNER");
      this.registerLegacyAlias("REDSTONE_TORCH", "REDSTONE_TORCH_ON");
      this.registerLegacyAlias("STICKY_PISTON", "PISTON_STICKY_BASE");
      this.registerLegacyAlias("PISTON", "PISTON_BASE");
      this.registerLegacyAlias("STONE_PRESSURE_PLATE", "STONE_PLATE");
      this.registerLegacyAlias("REDSTONE_LAMP", "REDSTONE_LAMP_OFF");
      this.registerLegacyAlias("REPEATER", "DIODE");
      this.registerLegacyAlias("COMPARATOR", "REDSTONE_COMPARATOR");
      this.registerLegacyAlias("IRON_HORSE_ARMOR", "IRON_BARDING");
      this.registerLegacyAlias("GOLDEN_HORSE_ARMOR", "GOLD_BARDING");
      this.registerLegacyAlias("DIAMOND_HORSE_ARMOR", "DIAMOND_BARDING");
      this.registerLegacyAlias("IRON_BARS", "IRON_FENCE");
      this.registerLegacyAlias("GLASS_PANE", "THIN_GLASS");
      this.registerLegacyAlias("NETHER_BRICK_FENCE", "NETHER_FENCE");
      this.registerLegacyAlias("BRICKS", "BRICK");
      this.registerLegacyAlias("BRICK", "CLAY_BRICK");
      this.registerLegacyAlias("TALL_GRASS", "LONG_GRASS:1");
      this.registerLegacyAlias("SHORT_GRASS", "LONG_GRASS:1");
      this.registerLegacyAlias("MUSIC_DISC_13", "GOLD_RECORD");
      this.registerLegacyAlias("MUSIC_DISC_CAT", "GREEN_RECORD");
      this.registerLegacyAlias("MUSIC_DISC_BLOCKS", "RECORD_3");
      this.registerLegacyAlias("MUSIC_DISC_CHIRP", "RECORD_4");
      this.registerLegacyAlias("MUSIC_DISC_FAR", "RECORD_5");
      this.registerLegacyAlias("MUSIC_DISC_MALL", "RECORD_6");
      this.registerLegacyAlias("MUSIC_DISC_MELLOHI", "RECORD_7");
      this.registerLegacyAlias("MUSIC_DISC_STAL", "RECORD_8");
      this.registerLegacyAlias("MUSIC_DISC_STRAD", "RECORD_9");
      this.registerLegacyAlias("MUSIC_DISC_WARD", "RECORD_10");
      this.registerLegacyAlias("MUSIC_DISC_11", "RECORD_11");
      this.registerLegacyAlias("MUSIC_DISC_WAIT", "RECORD_12");
      this.registerLegacyAlias("RED_BED", "BED");
      this.registerBedAliases();
      this.registerLegacyAlias("LEAD", "LEASH");
      this.registerLegacyAlias("STONEBRICKS", "SMOOTH_BRICK");
      this.registerLegacyAlias("STONE_BRICK", "SMOOTH_BRICK");
      this.registerLegacyAlias("STONE_BRICKS", "SMOOTH_BRICK");
      this.registerLegacyAlias("MOSSY_STONE_BRICKS", "SMOOTH_BRICK:1");
      this.registerLegacyAlias("CRACKED_STONE_BRICKS", "SMOOTH_BRICK:2");
      this.registerLegacyAlias("CHISELED_STONE_BRICKS", "SMOOTH_BRICK:3");
      this.registerLegacyAlias("GRASS_BLOCK", "GRASS");
      this.registerLegacyAlias("MYCELIUM", "MYCEL");
      this.registerLegacyAlias("COBWEB", "WEB");
      this.registerLegacyAlias("LILY_PAD", "WATER_LILY");
      this.registerLegacyAlias("FERN", "LONG_GRASS:2");
      this.registerLegacyAlias("RED_SAND", "SAND:1");
      this.registerLegacyAlias("WET_SPONGE", "SPONGE:1");
      this.registerLegacyAlias("GRANITE", "STONE:1");
      this.registerLegacyAlias("POLISHED_GRANITE", "STONE:2");
      this.registerLegacyAlias("DIORITE", "STONE:3");
      this.registerLegacyAlias("POLISHED_DIORITE", "STONE:4");
      this.registerLegacyAlias("ANDESITE", "STONE:5");
      this.registerLegacyAlias("POLISHED_ANDESITE", "STONE:6");
      this.registerLegacyAlias("COARSE_DIRT", "DIRT:1");
      this.registerLegacyAlias("PODZOL", "DIRT:2");
      this.registerLegacyAlias("PRISMARINE_BRICKS", "PRISMARINE:1");
      this.registerLegacyAlias("DARK_PRISMARINE", "PRISMARINE:2");
      this.registerLegacyAlias("CHISELED_SANDSTONE", "SANDSTONE:1");
      this.registerLegacyAlias("CUT_SANDSTONE", "SANDSTONE:2");
      this.registerLegacyAlias("CHISELED_RED_SANDSTONE", "RED_SANDSTONE:1");
      this.registerLegacyAlias("CUT_RED_SANDSTONE", "RED_SANDSTONE:2");
      this.registerLegacyAlias("CHISELED_QUARTZ_BLOCK", "QUARTZ_BLOCK:1");
      this.registerLegacyAlias("QUARTZ_PILLAR", "QUARTZ_BLOCK:2");
      this.registerLegacyAlias("COBBLESTONE_WALL", "COBBLE_WALL:0");
      this.registerLegacyAlias("MOSSY_COBBLESTONE_WALL", "COBBLE_WALL:1");
      this.registerLegacyAlias("END_PORTAL_FRAME", "ENDER_PORTAL_FRAME");
      this.registerLegacyAlias("END_PORTAL", "ENDER_PORTAL");
      this.registerLegacyAlias("NETHER_PORTAL", "PORTAL");
      this.registerLegacyAlias("SKELETON_SKULL", "SKULL_ITEM:0");
      this.registerLegacyAlias("WITHER_SKELETON_SKULL", "SKULL_ITEM:1");
      this.registerLegacyAlias("ZOMBIE_HEAD", "SKULL_ITEM:2");
      this.registerLegacyAlias("PLAYER_HEAD", "SKULL_ITEM:3");
      this.registerLegacyAlias("PLAYER_WALL_HEAD", "SKULL_ITEM:3");
      this.registerLegacyAlias("CREEPER_HEAD", "SKULL_ITEM:4");
      this.registerLegacyAlias("GOLDEN_HELMET", "GOLD_HELMET");
      this.registerLegacyAlias("GOLDEN_CHESTPLATE", "GOLD_CHESTPLATE");
      this.registerLegacyAlias("GOLDEN_LEGGINGS", "GOLD_LEGGINGS");
      this.registerLegacyAlias("GOLDEN_BOOTS", "GOLD_BOOTS");
      this.registerLegacyAlias("WOODEN_SWORD", "WOOD_SWORD");
      this.registerLegacyAlias("GOLDEN_SWORD", "GOLD_SWORD");
      this.registerLegacyAlias("WOODEN_PICKAXE", "WOOD_PICKAXE");
      this.registerLegacyAlias("GOLDEN_PICKAXE", "GOLD_PICKAXE");
      this.registerLegacyAlias("WOODEN_AXE", "WOOD_AXE");
      this.registerLegacyAlias("GOLDEN_AXE", "GOLD_AXE");
      this.registerLegacyAlias("WOODEN_SHOVEL", "WOOD_SPADE");
      this.registerLegacyAlias("STONE_SHOVEL", "STONE_SPADE");
      this.registerLegacyAlias("IRON_SHOVEL", "IRON_SPADE");
      this.registerLegacyAlias("DIAMOND_SHOVEL", "DIAMOND_SPADE");
      this.registerLegacyAlias("GOLDEN_SHOVEL", "GOLD_SPADE");
      this.registerLegacyAlias("WOODEN_HOE", "WOOD_HOE");
      this.registerLegacyAlias("GOLDEN_HOE", "GOLD_HOE");
      this.registerLegacyAlias("OAK_SAPLING", "SAPLING:0");
      this.registerLegacyAlias("OAK_PLANKS", "WOOD:0");
      this.registerLegacyAlias("SPRUCE_PLANKS", "WOOD:1");
      this.registerLegacyAlias("BIRCH_PLANKS", "WOOD:2");
      this.registerLegacyAlias("JUNGLE_PLANKS", "WOOD:3");
      this.registerLegacyAlias("ACACIA_PLANKS", "WOOD:4");
      this.registerLegacyAlias("DARK_OAK_PLANKS", "WOOD:5");
      this.registerLegacyAlias("SPRUCE_SAPLING", "SAPLING:1");
      this.registerLegacyAlias("BIRCH_SAPLING", "SAPLING:2");
      this.registerLegacyAlias("JUNGLE_SAPLING", "SAPLING:3");
      this.registerLegacyAlias("ACACIA_SAPLING", "SAPLING:4");
      this.registerLegacyAlias("DARK_OAK_SAPLING", "SAPLING:5");
      this.registerLegacyAlias("OAK_LOG", "LOG:0");
      this.registerLegacyAlias("SPRUCE_LOG", "LOG:1");
      this.registerLegacyAlias("BIRCH_LOG", "LOG:2");
      this.registerLegacyAlias("JUNGLE_LOG", "LOG:3");
      this.registerLegacyAlias("ACACIA_LOG", "LOG_2:0");
      this.registerLegacyAlias("DARK_OAK_LOG", "LOG_2:1");
      this.registerLegacyAlias("OAK_LEAVES", "LEAVES:0");
      this.registerLegacyAlias("SPRUCE_LEAVES", "LEAVES:1");
      this.registerLegacyAlias("BIRCH_LEAVES", "LEAVES:2");
      this.registerLegacyAlias("JUNGLE_LEAVES", "LEAVES:3");
      this.registerLegacyAlias("ACACIA_LEAVES", "LEAVES_2:0");
      this.registerLegacyAlias("DARK_OAK_LEAVES", "LEAVES_2:1");
      this.registerLegacyAlias("OAK_STAIRS", "WOOD_STAIRS");
      this.registerLegacyAlias("OAK_FENCE", "FENCE");
      this.registerLegacyAlias("OAK_FENCE_GATE", "FENCE_GATE");
      this.registerLegacyAlias("OAK_DOOR", "WOOD_DOOR");
      this.registerLegacyAlias("OAK_TRAPDOOR", "TRAP_DOOR");
      this.registerLegacyAlias("OAK_PRESSURE_PLATE", "WOOD_PLATE");
      this.registerLegacyAlias("OAK_BUTTON", "WOOD_BUTTON");
      this.registerLegacyAlias("DANDELION", "YELLOW_FLOWER:0");
      this.registerLegacyAlias("POPPY", "RED_ROSE:0");
      this.registerLegacyAlias("BLUE_ORCHID", "RED_ROSE:1");
      this.registerLegacyAlias("ALLIUM", "RED_ROSE:2");
      this.registerLegacyAlias("AZURE_BLUET", "RED_ROSE:3");
      this.registerLegacyAlias("RED_TULIP", "RED_ROSE:4");
      this.registerLegacyAlias("ORANGE_TULIP", "RED_ROSE:5");
      this.registerLegacyAlias("WHITE_TULIP", "RED_ROSE:6");
      this.registerLegacyAlias("PINK_TULIP", "RED_ROSE:7");
      this.registerLegacyAlias("OXEYE_DAISY", "RED_ROSE:8");
      this.registerLegacyAlias("SUNFLOWER", "DOUBLE_PLANT:0");
      this.registerLegacyAlias("LILAC", "DOUBLE_PLANT:1");
      this.registerLegacyAlias("LARGE_FERN", "DOUBLE_PLANT:3");
      this.registerLegacyAlias("ROSE_BUSH", "DOUBLE_PLANT:4");
      this.registerLegacyAlias("PEONY", "DOUBLE_PLANT:5");
      this.registerLegacyAlias("BLACK_BANNER", "BANNER:0");
      this.registerLegacyAlias("RED_BANNER", "BANNER:1");
      this.registerLegacyAlias("GREEN_BANNER", "BANNER:2");
      this.registerLegacyAlias("BROWN_BANNER", "BANNER:3");
      this.registerLegacyAlias("BLUE_BANNER", "BANNER:4");
      this.registerLegacyAlias("PURPLE_BANNER", "BANNER:5");
      this.registerLegacyAlias("CYAN_BANNER", "BANNER:6");
      this.registerLegacyAlias("LIGHT_GRAY_BANNER", "BANNER:7");
      this.registerLegacyAlias("GRAY_BANNER", "BANNER:8");
      this.registerLegacyAlias("PINK_BANNER", "BANNER:9");
      this.registerLegacyAlias("LIME_BANNER", "BANNER:10");
      this.registerLegacyAlias("YELLOW_BANNER", "BANNER:11");
      this.registerLegacyAlias("LIGHT_BLUE_BANNER", "BANNER:12");
      this.registerLegacyAlias("MAGENTA_BANNER", "BANNER:13");
      this.registerLegacyAlias("ORANGE_BANNER", "BANNER:14");
      this.registerLegacyAlias("WHITE_BANNER", "BANNER:15");
      this.registerLegacyAlias("SPLASH_POTION", "POTION");
      this.registerLegacyAlias("LINGERING_POTION", "SPLASH_POTION");
      this.registerLegacyAlias("TERRACOTTA", "HARD_CLAY");
      this.registerLegacyAlias("HARDENED_CLAY", "HARD_CLAY");
      this.registerLegacyAlias("END_STONE", "ENDER_STONE");
      this.registerLegacyAlias("ENCHANTING_TABLE", "ENCHANTMENT_TABLE");
      this.registerLegacyAlias("GUNPOWDER", "SULPHUR");
      this.registerLegacyAlias("INK_SAC", "INK_SACK");
      this.registerLegacyAlias("GLISTERING_MELON_SLICE", "SPECKLED_MELON");
      this.registerLegacyAlias("EXPERIENCE_BOTTLE", "EXP_BOTTLE");
      this.registerLegacyAlias("FIREWORK_ROCKET", "FIREWORK");
      this.registerLegacyAlias("NETHER_BRICK", "NETHER_BRICK_ITEM");
      this.registerLegacyAlias("CHEST_MINECART", "STORAGE_MINECART");
      this.registerLegacyAlias("FURNACE_MINECART", "POWERED_MINECART");
      this.registerLegacyAlias("TNT_MINECART", "EXPLOSIVE_MINECART");
      this.registerLegacyAlias("COMMAND_BLOCK_MINECART", "COMMAND_MINECART");
      this.registerLegacyAlias("ENCHANTED_GOLDEN_APPLE", "GOLDEN_APPLE:1");
      this.registerLegacyAlias("MUSHROOM_STEW", "MUSHROOM_SOUP");
      this.registerLegacyAlias("COOKED_COD", "COOKED_FISH:0");
      this.registerLegacyAlias("COOKED_SALMON", "COOKED_FISH:1");
      this.registerLegacyAlias("COOKED_PORKCHOP", "GRILLED_PORK");
      this.registerLegacyAlias("PORKCHOP", "PORK");
      this.registerLegacyAlias("BEEF", "RAW_BEEF");
      this.registerLegacyAlias("CHICKEN", "RAW_CHICKEN");
      this.registerLegacyAlias("COD", "RAW_FISH:0");
      this.registerLegacyAlias("SALMON", "RAW_FISH:1");
      this.registerLegacyAlias("CLOWNFISH", "RAW_FISH:2");
      this.registerLegacyAlias("PUFFERFISH", "RAW_FISH:3");
      this.registerDoorItemAliases();
      this.registerSlabAliases();
      this.registerModernAlias("MOB_SPAWNER", 0, "SPAWNER");
      this.registerModernAlias("SIGN", 0, "OAK_SIGN");
      this.registerModernAlias("MONSTER_EGGS", 0, "INFESTED_STONE");
      this.registerModernAlias("MONSTER_EGGS", 1, "INFESTED_COBBLESTONE");
      this.registerModernAlias("MONSTER_EGGS", 2, "INFESTED_STONE_BRICKS");
      this.registerModernAlias("MONSTER_EGGS", 3, "INFESTED_MOSSY_STONE_BRICKS");
      this.registerModernAlias("MONSTER_EGGS", 4, "INFESTED_CRACKED_STONE_BRICKS");
      this.registerModernAlias("MONSTER_EGGS", 5, "INFESTED_CHISELED_STONE_BRICKS");
      this.registerSpawnEggAlias("BAT_SPAWN_EGG", 65);
      this.registerSpawnEggAlias("BLAZE_SPAWN_EGG", 61);
      this.registerSpawnEggAlias("CAVE_SPIDER_SPAWN_EGG", 59);
      this.registerSpawnEggAlias("CHICKEN_SPAWN_EGG", 93);
      this.registerSpawnEggAlias("COW_SPAWN_EGG", 92);
      this.registerSpawnEggAlias("CREEPER_SPAWN_EGG", 50);
      this.registerSpawnEggAlias("ENDERMAN_SPAWN_EGG", 58);
      this.registerSpawnEggAlias("ENDERMITE_SPAWN_EGG", 67);
      this.registerSpawnEggAlias("GHAST_SPAWN_EGG", 56);
      this.registerSpawnEggAlias("GUARDIAN_SPAWN_EGG", 68);
      this.registerSpawnEggAlias("GIANT_SPAWN_EGG", 53);
      this.registerSpawnEggAlias("HORSE_SPAWN_EGG", 100);
      this.registerSpawnEggAlias("MAGMA_CUBE_SPAWN_EGG", 62);
      this.registerSpawnEggAlias("ENDER_DRAGON_SPAWN_EGG", 63);
      this.registerSpawnEggAlias("WITHER_SPAWN_EGG", 64);
      this.registerSpawnEggAlias("MUSHROOM_COW_SPAWN_EGG", 96);
      this.registerSpawnEggAlias("MOOSHROOM_SPAWN_EGG", 96);
      this.registerSpawnEggAlias("OCELOT_SPAWN_EGG", 98);
      this.registerSpawnEggAlias("PIG_SPAWN_EGG", 90);
      this.registerSpawnEggAlias("PIG_ZOMBIE_SPAWN_EGG", 57);
      this.registerSpawnEggAlias("ZOMBIFIED_PIGLIN_SPAWN_EGG", 57);
      this.registerSpawnEggAlias("RABBIT_SPAWN_EGG", 101);
      this.registerSpawnEggAlias("SHEEP_SPAWN_EGG", 91);
      this.registerSpawnEggAlias("SILVERFISH_SPAWN_EGG", 60);
      this.registerSpawnEggAlias("SKELETON_SPAWN_EGG", 51);
      this.registerSpawnEggAlias("SLIME_SPAWN_EGG", 55);
      this.registerSpawnEggAlias("SNOW_GOLEM_SPAWN_EGG", 97);
      this.registerSpawnEggAlias("IRON_GOLEM_SPAWN_EGG", 99);
      this.registerSpawnEggAlias("SPIDER_SPAWN_EGG", 52);
      this.registerSpawnEggAlias("SQUID_SPAWN_EGG", 94);
      this.registerSpawnEggAlias("VILLAGER_SPAWN_EGG", 120);
      this.registerSpawnEggAlias("WITCH_SPAWN_EGG", 66);
      this.registerSpawnEggAlias("WOLF_SPAWN_EGG", 95);
      this.registerSpawnEggAlias("ZOMBIE_SPAWN_EGG", 54);

      this.registerModernAlias("SMOOTH_BRICK", 0, "STONE_BRICKS");
      this.registerModernAlias("SMOOTH_BRICK", 1, "MOSSY_STONE_BRICKS");
      this.registerModernAlias("SMOOTH_BRICK", 2, "CRACKED_STONE_BRICKS");
      this.registerModernAlias("SMOOTH_BRICK", 3, "CHISELED_STONE_BRICKS");
      this.registerModernAlias("GRASS", 0, "GRASS_BLOCK");
      this.registerModernAlias("MYCEL", 0, "MYCELIUM");
      this.registerModernAlias("WEB", 0, "COBWEB");
      this.registerModernAlias("WATER_LILY", 0, "LILY_PAD");
      this.registerModernAlias("LONG_GRASS", 2, "FERN");
      this.registerModernAlias("LONG_GRASS", 1, "TALL_GRASS");
      this.registerModernAlias("DOUBLE_PLANT", 3, "LARGE_FERN");
      this.registerModernAlias("SAND", 1, "RED_SAND");
      this.registerModernAlias("SPONGE", 1, "WET_SPONGE");
      this.registerModernAlias("WOOD", 0, "OAK_PLANKS");
      this.registerModernAlias("WOOD", 1, "SPRUCE_PLANKS");
      this.registerModernAlias("WOOD", 2, "BIRCH_PLANKS");
      this.registerModernAlias("WOOD", 3, "JUNGLE_PLANKS");
      this.registerModernAlias("WOOD", 4, "ACACIA_PLANKS");
      this.registerModernAlias("WOOD", 5, "DARK_OAK_PLANKS");
      this.registerModernAlias("STONE", 1, "GRANITE");
      this.registerModernAlias("STONE", 2, "POLISHED_GRANITE");
      this.registerModernAlias("STONE", 3, "DIORITE");
      this.registerModernAlias("STONE", 4, "POLISHED_DIORITE");
      this.registerModernAlias("STONE", 5, "ANDESITE");
      this.registerModernAlias("STONE", 6, "POLISHED_ANDESITE");
      this.registerModernAlias("DIRT", 1, "COARSE_DIRT");
      this.registerModernAlias("DIRT", 2, "PODZOL");
      this.registerModernAlias("PRISMARINE", 1, "PRISMARINE_BRICKS");
      this.registerModernAlias("PRISMARINE", 2, "DARK_PRISMARINE");
      this.registerModernAlias("SANDSTONE", 1, "CHISELED_SANDSTONE");
      this.registerModernAlias("SANDSTONE", 2, "CUT_SANDSTONE");
      this.registerModernAlias("RED_SANDSTONE", 1, "CHISELED_RED_SANDSTONE");
      this.registerModernAlias("RED_SANDSTONE", 2, "CUT_RED_SANDSTONE");
      this.registerModernAlias("QUARTZ_BLOCK", 1, "CHISELED_QUARTZ_BLOCK");
      this.registerModernAlias("QUARTZ_BLOCK", 2, "QUARTZ_PILLAR");
      this.registerModernAlias("COBBLE_WALL", 0, "COBBLESTONE_WALL");
      this.registerModernAlias("COBBLE_WALL", 1, "MOSSY_COBBLESTONE_WALL");
      this.registerModernAlias("SKULL_ITEM", 0, "SKELETON_SKULL");
      this.registerModernAlias("SKULL_ITEM", 1, "WITHER_SKELETON_SKULL");
      this.registerModernAlias("SKULL_ITEM", 2, "ZOMBIE_HEAD");
      this.registerModernAlias("SKULL_ITEM", 3, "PLAYER_HEAD");
      this.registerModernAlias("SKULL_ITEM", 4, "CREEPER_HEAD");
      this.registerModernAlias("SAPLING", 0, "OAK_SAPLING");
      this.registerModernAlias("SAPLING", 1, "SPRUCE_SAPLING");
      this.registerModernAlias("SAPLING", 2, "BIRCH_SAPLING");
      this.registerModernAlias("SAPLING", 3, "JUNGLE_SAPLING");
      this.registerModernAlias("SAPLING", 4, "ACACIA_SAPLING");
      this.registerModernAlias("SAPLING", 5, "DARK_OAK_SAPLING");
      this.registerModernAlias("LOG", 0, "OAK_LOG");
      this.registerModernAlias("LOG", 1, "SPRUCE_LOG");
      this.registerModernAlias("LOG", 2, "BIRCH_LOG");
      this.registerModernAlias("LOG", 3, "JUNGLE_LOG");
      this.registerModernAlias("LOG_2", 0, "ACACIA_LOG");
      this.registerModernAlias("LOG_2", 1, "DARK_OAK_LOG");
      this.registerModernAlias("LEAVES", 0, "OAK_LEAVES");
      this.registerModernAlias("LEAVES", 1, "SPRUCE_LEAVES");
      this.registerModernAlias("LEAVES", 2, "BIRCH_LEAVES");
      this.registerModernAlias("LEAVES", 3, "JUNGLE_LEAVES");
      this.registerModernAlias("LEAVES_2", 0, "ACACIA_LEAVES");
      this.registerModernAlias("LEAVES_2", 1, "DARK_OAK_LEAVES");
      this.registerModernAlias("WOOD_STAIRS", 0, "OAK_STAIRS");
      this.registerModernAlias("FENCE", 0, "OAK_FENCE");
      this.registerModernAlias("FENCE_GATE", 0, "OAK_FENCE_GATE");
      this.registerModernAlias("WOOD_DOOR", 0, "OAK_DOOR");
      this.registerModernAlias("TRAP_DOOR", 0, "OAK_TRAPDOOR");
      this.registerModernAlias("WOOD_PLATE", 0, "OAK_PRESSURE_PLATE");
      this.registerModernAlias("WOOD_BUTTON", 0, "OAK_BUTTON");
      this.registerModernAlias("YELLOW_FLOWER", 0, "DANDELION");
      this.registerModernAlias("RED_ROSE", 0, "POPPY");
      this.registerModernAlias("RED_ROSE", 1, "BLUE_ORCHID");
      this.registerModernAlias("RED_ROSE", 2, "ALLIUM");
      this.registerModernAlias("RED_ROSE", 3, "AZURE_BLUET");
      this.registerModernAlias("RED_ROSE", 4, "RED_TULIP");
      this.registerModernAlias("RED_ROSE", 5, "ORANGE_TULIP");
      this.registerModernAlias("RED_ROSE", 6, "WHITE_TULIP");
      this.registerModernAlias("RED_ROSE", 7, "PINK_TULIP");
      this.registerModernAlias("RED_ROSE", 8, "OXEYE_DAISY");
      this.registerModernAlias("DOUBLE_PLANT", 0, "SUNFLOWER");
      this.registerModernAlias("DOUBLE_PLANT", 1, "LILAC");
      this.registerModernAlias("DOUBLE_PLANT", 4, "ROSE_BUSH");
      this.registerModernAlias("DOUBLE_PLANT", 5, "PEONY");
      this.registerModernAlias("BANNER", 0, "BLACK_BANNER");
      this.registerModernAlias("BANNER", 1, "RED_BANNER");
      this.registerModernAlias("BANNER", 2, "GREEN_BANNER");
      this.registerModernAlias("BANNER", 3, "BROWN_BANNER");
      this.registerModernAlias("BANNER", 4, "BLUE_BANNER");
      this.registerModernAlias("BANNER", 5, "PURPLE_BANNER");
      this.registerModernAlias("BANNER", 6, "CYAN_BANNER");
      this.registerModernAlias("BANNER", 7, "LIGHT_GRAY_BANNER");
      this.registerModernAlias("BANNER", 8, "GRAY_BANNER");
      this.registerModernAlias("BANNER", 9, "PINK_BANNER");
      this.registerModernAlias("BANNER", 10, "LIME_BANNER");
      this.registerModernAlias("BANNER", 11, "YELLOW_BANNER");
      this.registerModernAlias("BANNER", 12, "LIGHT_BLUE_BANNER");
      this.registerModernAlias("BANNER", 13, "MAGENTA_BANNER");
      this.registerModernAlias("BANNER", 14, "ORANGE_BANNER");
      this.registerModernAlias("BANNER", 15, "WHITE_BANNER");
      this.registerModernAlias("HARD_CLAY", 0, "TERRACOTTA");
      this.registerModernAlias("ENDER_STONE", 0, "END_STONE");
      this.registerModernAlias("ENCHANTMENT_TABLE", 0, "ENCHANTING_TABLE");
      this.registerModernAlias("SULPHUR", 0, "GUNPOWDER");
      this.registerModernAlias("CLAY_BRICK", 0, "BRICK");
      this.registerModernAlias("SPECKLED_MELON", 0, "GLISTERING_MELON_SLICE");
      this.registerModernAlias("EXP_BOTTLE", 0, "EXPERIENCE_BOTTLE");
      this.registerModernAlias("FIREWORK", 0, "FIREWORK_ROCKET");
      this.registerModernAlias("NETHER_BRICK_ITEM", 0, "NETHER_BRICK");
      this.registerModernAlias("STORAGE_MINECART", 0, "CHEST_MINECART");
      this.registerModernAlias("POWERED_MINECART", 0, "FURNACE_MINECART");
      this.registerModernAlias("EXPLOSIVE_MINECART", 0, "TNT_MINECART");
      this.registerModernAlias("COMMAND_MINECART", 0, "COMMAND_BLOCK_MINECART");
      this.registerModernAlias("ENDER_PORTAL_FRAME", 0, "END_PORTAL_FRAME");
      this.registerModernAlias("ENDER_PORTAL", 0, "END_PORTAL");
      this.registerModernAlias("PORTAL", 0, "NETHER_PORTAL");
      this.registerModernAlias("GOLD_HELMET", 0, "GOLDEN_HELMET");
      this.registerModernAlias("GOLD_CHESTPLATE", 0, "GOLDEN_CHESTPLATE");
      this.registerModernAlias("GOLD_LEGGINGS", 0, "GOLDEN_LEGGINGS");
      this.registerModernAlias("GOLD_BOOTS", 0, "GOLDEN_BOOTS");
      this.registerModernAlias("WOOD_SWORD", 0, "WOODEN_SWORD");
      this.registerModernAlias("GOLD_SWORD", 0, "GOLDEN_SWORD");
      this.registerModernAlias("WOOD_PICKAXE", 0, "WOODEN_PICKAXE");
      this.registerModernAlias("GOLD_PICKAXE", 0, "GOLDEN_PICKAXE");
      this.registerModernAlias("WOOD_AXE", 0, "WOODEN_AXE");
      this.registerModernAlias("GOLD_AXE", 0, "GOLDEN_AXE");
      this.registerModernAlias("WOOD_SPADE", 0, "WOODEN_SHOVEL");
      this.registerModernAlias("STONE_SPADE", 0, "STONE_SHOVEL");
      this.registerModernAlias("IRON_SPADE", 0, "IRON_SHOVEL");
      this.registerModernAlias("DIAMOND_SPADE", 0, "DIAMOND_SHOVEL");
      this.registerModernAlias("GOLD_SPADE", 0, "GOLDEN_SHOVEL");
      this.registerModernAlias("WOOD_HOE", 0, "WOODEN_HOE");
      this.registerModernAlias("GOLD_HOE", 0, "GOLDEN_HOE");
      this.registerModernAlias("BED", 0, "RED_BED");
      this.registerModernAlias("WATCH", 0, "CLOCK");
      this.registerModernAlias("CARROT_ITEM", 0, "CARROT");
      this.registerModernAlias("POTATO_ITEM", 0, "POTATO");
      this.registerModernAlias("BOOK_AND_QUILL", 0, "WRITABLE_BOOK");
      this.registerModernAlias("BREWING_STAND_ITEM", 0, "BREWING_STAND");
      this.registerModernAlias("CAULDRON_ITEM", 0, "CAULDRON");
      this.registerModernAlias("FLOWER_POT_ITEM", 0, "FLOWER_POT");
      this.registerModernAlias("REDSTONE_TORCH_ON", 0, "REDSTONE_TORCH");
      this.registerModernAlias("LEASH", 0, "LEAD");
      this.registerModernAlias("FIREBALL", 0, "FIRE_CHARGE");
      this.registerModernAlias("GOLDEN_APPLE", 1, "ENCHANTED_GOLDEN_APPLE");
      this.registerModernAlias("MUSHROOM_SOUP", 0, "MUSHROOM_STEW");
      this.registerModernAlias("PORK", 0, "PORKCHOP");
      this.registerModernAlias("RAW_BEEF", 0, "BEEF");
      this.registerModernAlias("RAW_CHICKEN", 0, "CHICKEN");
      this.registerModernAlias("RAW_FISH", 0, "COD");
      this.registerModernAlias("RAW_FISH", 1, "SALMON");
      this.registerModernAlias("RAW_FISH", 2, "CLOWNFISH");
      this.registerModernAlias("RAW_FISH", 3, "PUFFERFISH");
      this.registerModernAlias("COOKED_FISH", 0, "COOKED_COD");
      this.registerModernAlias("COOKED_FISH", 1, "COOKED_SALMON");
      this.registerModernAlias("GRILLED_PORK", 0, "COOKED_PORKCHOP");

      this.registerColorFamily("WOOL", "WOOL");
      this.registerColorFamily("STAINED_GLASS", "STAINED_GLASS");
      this.registerColorFamily("STAINED_GLASS_PANE", "STAINED_GLASS_PANE");
      this.registerColorFamily("STAINED_CLAY", "TERRACOTTA");
      this.registerColorFamily("CARPET", "CARPET");
      this.registerStainedClayAliases();
      this.registerColoredTerracottaAliases();
      this.registerDyeAliases();
      this.registerMinimumVersionHint("NAUTILUS_SHELL", "1.13+");
      this.registerLegacyDirectModernAlias("INK_SACK", 0, "INK_SAC");
      this.registerLegacyDirectModernAlias("INK_SACK", 1, "RED_DYE");
      this.registerLegacyDirectModernAlias("INK_SACK", 2, "GREEN_DYE");
      this.registerLegacyDirectModernAlias("INK_SACK", 3, "COCOA_BEANS");
      this.registerLegacyDirectModernAlias("INK_SACK", 4, "LAPIS_LAZULI");
      this.registerLegacyDirectModernAlias("INK_SACK", 15, "BONE_MEAL");
      this.registerLegacyDisplayOverride("INK_SACK", 0, "INK_SAC");
      this.registerLegacyDisplayOverride("INK_SACK", 4, "LAPIS_LAZULI");
      this.registerLegacyDisplayOverride("INK_SACK", 15, "BONE_MEAL");
      this.registerLegacyDisplayOverride("INK_SACK", 1, "ROSE_RED");
      this.registerLegacyDisplayOverride("INK_SACK", 2, "CACTUS_GREEN");
      this.registerLegacyDisplayOverride("INK_SACK", 3, "COCOA_BEANS");
      this.registerLegacyDisplayOverride("INK_SACK", 11, "DANDELION_YELLOW");
   }

   private void registerLegacyAlias(String modernName, String legacyAlias) {
      this.modernToLegacyAliases.put(modernName, legacyAlias);
   }

   private void registerModernAlias(String legacyMaterial, int damage, String modernMaterial) {
      this.legacyToModernAliases.put(buildLegacyLookupKey(legacyMaterial, (short)damage), new LegacyMaterialReference(modernMaterial, (short)0, true));
   }

   private void registerSpawnEggAlias(String modernMaterial, int entityId) {
      // Spawn eggs are one of the most error-prone legacy families because modern
      // material names collapsed what used to be data values on MONSTER_EGG.
      this.registerLegacyAlias(modernMaterial, "MONSTER_EGG:" + entityId);
      this.registerModernAlias("MONSTER_EGG", entityId, modernMaterial);
   }

   private void registerColorFamily(String legacyMaterial, String modernSuffix) {
      this.legacyColorFamilies.put(legacyMaterial, new LegacyColorFamily(legacyMaterial, modernSuffix));
   }

   private void registerDyeAliases() {
      for(int index = 0; index < DYE_COLOR_ORDER.length; ++index) {
         String color = DYE_COLOR_ORDER[index];
         this.legacyDyeDamage.put(color + "_DYE", index);
      }

      this.legacyDyeDamage.put("BONE_MEAL", 15);
      this.legacyDyeDamage.put("ROSE_RED", 1);
      this.legacyDyeDamage.put("CACTUS_GREEN", 2);
      this.legacyDyeDamage.put("COCOA_BEANS", 3);
      this.legacyDyeDamage.put("LAPIS_LAZULI", 4);
      this.legacyDyeDamage.put("DANDELION_YELLOW", 11);
      this.legacyDyeDamage.put("LIGHT_GRAY_DYE", 7);
   }

   private void registerLegacyDisplayOverride(String legacyMaterial, int damage, String modernName) {
      this.legacyDisplayNameOverrides.put(buildLegacyLookupKey(legacyMaterial, (short)damage), modernName);
   }

   private void registerLegacyDirectModernAlias(String legacyMaterial, int damage, String modernName) {
      this.legacyDirectModernAliases.put(buildLegacyLookupKey(legacyMaterial, (short)damage), modernName);
   }

   private void registerMinimumVersionHint(String modernMaterial, String versionHint) {
      this.minimumVersionHints.put(modernMaterial, versionHint);
   }

   private void registerStainedClayAliases() {
      for(int index = 0; index < COLOR_ORDER.length; ++index) {
         this.registerLegacyAlias(COLOR_ORDER[index] + "_STAINED_CLAY", "STAINED_CLAY:" + index);
      }
   }

   private void registerBedAliases() {
      for(String color : COLOR_ORDER) {
         if (!"RED".equals(color)) {
            this.registerLegacyAlias(color + "_BED", "BED");
         }
      }
   }

   private void registerDoorItemAliases() {
      // Pre-1.13 exposes wood doors as *_DOOR_ITEM inventory materials while
      // modern configs naturally use the block-style names.
      this.registerLegacyAlias("SPRUCE_DOOR", "SPRUCE_DOOR_ITEM");
      this.registerLegacyAlias("BIRCH_DOOR", "BIRCH_DOOR_ITEM");
      this.registerLegacyAlias("JUNGLE_DOOR", "JUNGLE_DOOR_ITEM");
      this.registerLegacyAlias("ACACIA_DOOR", "ACACIA_DOOR_ITEM");
      this.registerLegacyAlias("DARK_OAK_DOOR", "DARK_OAK_DOOR_ITEM");

      this.registerModernAlias("SPRUCE_DOOR_ITEM", 0, "SPRUCE_DOOR");
      this.registerModernAlias("BIRCH_DOOR_ITEM", 0, "BIRCH_DOOR");
      this.registerModernAlias("JUNGLE_DOOR_ITEM", 0, "JUNGLE_DOOR");
      this.registerModernAlias("ACACIA_DOOR_ITEM", 0, "ACACIA_DOOR");
      this.registerModernAlias("DARK_OAK_DOOR_ITEM", 0, "DARK_OAK_DOOR");
   }

   private void registerSlabAliases() {
      // Slabs are a common migration pain point because 1.8 stores most of them
      // as shared data-value families instead of individual material enums.
      this.registerLegacyAlias("STONE_SLAB", "STEP:0");
      this.registerLegacyAlias("SANDSTONE_SLAB", "STEP:1");
      this.registerLegacyAlias("COBBLESTONE_SLAB", "STEP:3");
      this.registerLegacyAlias("BRICK_SLAB", "STEP:4");
      this.registerLegacyAlias("STONE_BRICK_SLAB", "STEP:5");
      this.registerLegacyAlias("NETHER_BRICK_SLAB", "STEP:6");
      this.registerLegacyAlias("QUARTZ_SLAB", "STEP:7");
      this.registerLegacyAlias("RED_SANDSTONE_SLAB", "STONE_SLAB2:0");
      this.registerLegacyAlias("OAK_SLAB", "WOOD_STEP:0");
      this.registerLegacyAlias("SPRUCE_SLAB", "WOOD_STEP:1");
      this.registerLegacyAlias("BIRCH_SLAB", "WOOD_STEP:2");
      this.registerLegacyAlias("JUNGLE_SLAB", "WOOD_STEP:3");
      this.registerLegacyAlias("ACACIA_SLAB", "WOOD_STEP:4");
      this.registerLegacyAlias("DARK_OAK_SLAB", "WOOD_STEP:5");

      this.registerModernAlias("STEP", 0, "STONE_SLAB");
      this.registerModernAlias("STEP", 1, "SANDSTONE_SLAB");
      this.registerModernAlias("STEP", 3, "COBBLESTONE_SLAB");
      this.registerModernAlias("STEP", 4, "BRICK_SLAB");
      this.registerModernAlias("STEP", 5, "STONE_BRICK_SLAB");
      this.registerModernAlias("STEP", 6, "NETHER_BRICK_SLAB");
      this.registerModernAlias("STEP", 7, "QUARTZ_SLAB");
      this.registerModernAlias("STONE_SLAB2", 0, "RED_SANDSTONE_SLAB");
      this.registerModernAlias("WOOD_STEP", 0, "OAK_SLAB");
      this.registerModernAlias("WOOD_STEP", 1, "SPRUCE_SLAB");
      this.registerModernAlias("WOOD_STEP", 2, "BIRCH_SLAB");
      this.registerModernAlias("WOOD_STEP", 3, "JUNGLE_SLAB");
      this.registerModernAlias("WOOD_STEP", 4, "ACACIA_SLAB");
      this.registerModernAlias("WOOD_STEP", 5, "DARK_OAK_SLAB");
   }

   private void registerColoredTerracottaAliases() {
      for(int index = 0; index < COLOR_ORDER.length; ++index) {
         this.registerLegacyAlias(COLOR_ORDER[index] + "_TERRACOTTA", "STAINED_CLAY:" + index);
      }
   }

   private static String buildLegacyLookupKey(String materialName, short damage) {
      return materialName.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_') + ":" + damage;
   }

   static final class LegacyMaterialReference {
      private final String materialName;
      private final short damage;
      private final boolean ownDamage;

      LegacyMaterialReference(String materialName, short damage, boolean ownDamage) {
         this.materialName = materialName;
         this.damage = damage;
         this.ownDamage = ownDamage;
      }

      String getMaterialName() {
         return this.materialName;
      }

      short getDamage() {
         return this.damage;
      }

      boolean hasOwnDamage() {
         return this.ownDamage;
      }
   }

   static final class LegacyColorFamily {
      private final String legacyMaterial;
      private final String modernSuffix;

      LegacyColorFamily(String legacyMaterial, String modernSuffix) {
         this.legacyMaterial = legacyMaterial;
         this.modernSuffix = modernSuffix;
      }

      Material toModernMaterial(short damage) {
         if (damage < 0 || damage >= COLOR_ORDER.length) {
            return null;
         }

         return Material.getMaterial(COLOR_ORDER[damage] + "_" + this.modernSuffix);
      }

      String toModernMaterialName(short damage) {
         if (damage < 0 || damage >= COLOR_ORDER.length) {
            return null;
         }

         return COLOR_ORDER[damage] + "_" + this.modernSuffix;
      }

      LegacyMaterialReference toLegacyMaterial(String token) {
         String suffix = "_" + this.modernSuffix;
         if (!token.endsWith(suffix)) {
            return null;
         }

         int colorIndex = Arrays.asList(COLOR_ORDER).indexOf(token.substring(0, token.length() - suffix.length()));
         return colorIndex < 0 ? null : new LegacyMaterialReference(this.legacyMaterial, (short)colorIndex, true);
      }
   }
}
