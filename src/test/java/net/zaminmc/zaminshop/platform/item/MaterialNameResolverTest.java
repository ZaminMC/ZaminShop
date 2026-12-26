package net.zaminmc.zaminshop.platform.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaterialNameResolverTest {
   @Test
   void describesCommonModernNamesForLegacyRuntime() {
      assertEquals("GOLD_HELMET", MaterialNameResolver.describeLegacyAlias("GOLDEN_HELMET"));
      assertEquals("WOOD_SWORD", MaterialNameResolver.describeLegacyAlias("WOODEN_SWORD"));
      assertEquals("SAPLING:0", MaterialNameResolver.describeLegacyAlias("OAK_SAPLING"));
      assertEquals("SAPLING:5", MaterialNameResolver.describeLegacyAlias("DARK_OAK_SAPLING"));
      assertEquals("LOG:1", MaterialNameResolver.describeLegacyAlias("SPRUCE_LOG"));
      assertEquals("LOG_2:1", MaterialNameResolver.describeLegacyAlias("DARK_OAK_LOG"));
      assertEquals("LEAVES:0", MaterialNameResolver.describeLegacyAlias("OAK_LEAVES"));
      assertEquals("LEAVES:1", MaterialNameResolver.describeLegacyAlias("SPRUCE_LEAVES"));
      assertEquals("LEAVES:2", MaterialNameResolver.describeLegacyAlias("BIRCH_LEAVES"));
      assertEquals("LEAVES_2:0", MaterialNameResolver.describeLegacyAlias("ACACIA_LEAVES"));
      assertEquals("LEAVES_2:1", MaterialNameResolver.describeLegacyAlias("DARK_OAK_LEAVES"));
      assertEquals("DOUBLE_PLANT:3", MaterialNameResolver.describeLegacyAlias("LARGE_FERN"));
      assertEquals("WOOD:0", MaterialNameResolver.describeLegacyAlias("OAK_PLANKS"));
      assertEquals("WOOD:5", MaterialNameResolver.describeLegacyAlias("DARK_OAK_PLANKS"));
      assertEquals("WOOD_STAIRS", MaterialNameResolver.describeLegacyAlias("OAK_STAIRS"));
      assertEquals("FENCE", MaterialNameResolver.describeLegacyAlias("OAK_FENCE"));
      assertEquals("FENCE_GATE", MaterialNameResolver.describeLegacyAlias("OAK_FENCE_GATE"));
      assertEquals("WOOD_DOOR", MaterialNameResolver.describeLegacyAlias("OAK_DOOR"));
      assertEquals("TRAP_DOOR", MaterialNameResolver.describeLegacyAlias("OAK_TRAPDOOR"));
      assertEquals("WOOD_PLATE", MaterialNameResolver.describeLegacyAlias("OAK_PRESSURE_PLATE"));
      assertEquals("WOOD_BUTTON", MaterialNameResolver.describeLegacyAlias("OAK_BUTTON"));
      assertEquals("LEASH", MaterialNameResolver.describeLegacyAlias("LEAD"));
      assertEquals("INK_SACK:7", MaterialNameResolver.describeLegacyAlias("LIGHT_GRAY_DYE"));
      assertEquals("WOOL:8", MaterialNameResolver.describeLegacyAlias("LIGHT_GRAY_WOOL"));
      assertEquals("RED_ROSE:8", MaterialNameResolver.describeLegacyAlias("OXEYE_DAISY"));
      assertEquals("DOUBLE_PLANT:0", MaterialNameResolver.describeLegacyAlias("SUNFLOWER"));
      assertEquals("BANNER:15", MaterialNameResolver.describeLegacyAlias("WHITE_BANNER"));
      assertEquals("BANNER:0", MaterialNameResolver.describeLegacyAlias("BLACK_BANNER"));
      assertEquals("MONSTER_EGGS:0", MaterialNameResolver.describeLegacyAlias("INFESTED_STONE"));
      assertEquals("MONSTER_EGGS:5", MaterialNameResolver.describeLegacyAlias("INFESTED_CHISELED_STONE_BRICKS"));
      assertEquals("STAINED_GLASS:8", MaterialNameResolver.describeLegacyAlias("LIGHT_GRAY_STAINED_GLASS"));
      assertEquals("STAINED_GLASS_PANE:8", MaterialNameResolver.describeLegacyAlias("LIGHT_GRAY_STAINED_GLASS_PANE"));
      assertEquals("STAINED_GLASS_PANE:7", MaterialNameResolver.describeLegacyAlias("GRAY_STAINED_GLASS_PANE"));
      assertEquals("STAINED_CLAY:0", MaterialNameResolver.describeLegacyAlias("WHITE_STAINED_CLAY"));
      assertEquals("STAINED_CLAY:15", MaterialNameResolver.describeLegacyAlias("BLACK_STAINED_CLAY"));
      assertEquals("STAINED_CLAY:8", MaterialNameResolver.describeLegacyAlias("LIGHT_GRAY_TERRACOTTA"));
   }

   @Test
   void describesModernFoodAndUtilityNamesForLegacyRuntime() {
      assertEquals("SEEDS", MaterialNameResolver.describeLegacyAlias("WHEAT_SEEDS"));
      assertEquals("NETHER_STALK", MaterialNameResolver.describeLegacyAlias("NETHER_WART"));
      assertEquals("WATCH", MaterialNameResolver.describeLegacyAlias("CLOCK"));
      assertEquals("CARROT_ITEM", MaterialNameResolver.describeLegacyAlias("CARROT"));
      assertEquals("POTATO_ITEM", MaterialNameResolver.describeLegacyAlias("POTATO"));
      assertEquals("BOOK_AND_QUILL", MaterialNameResolver.describeLegacyAlias("WRITABLE_BOOK"));
      assertEquals("BREWING_STAND_ITEM", MaterialNameResolver.describeLegacyAlias("BREWING_STAND"));
      assertEquals("CAULDRON_ITEM", MaterialNameResolver.describeLegacyAlias("CAULDRON"));
      assertEquals("FLOWER_POT_ITEM", MaterialNameResolver.describeLegacyAlias("FLOWER_POT"));
      assertEquals("MOB_SPAWNER", MaterialNameResolver.describeLegacyAlias("SPAWNER"));
      assertEquals("PISTON_STICKY_BASE", MaterialNameResolver.describeLegacyAlias("STICKY_PISTON"));
      assertEquals("PISTON_BASE", MaterialNameResolver.describeLegacyAlias("PISTON"));
      assertEquals("DIODE", MaterialNameResolver.describeLegacyAlias("REPEATER"));
      assertEquals("REDSTONE_COMPARATOR", MaterialNameResolver.describeLegacyAlias("COMPARATOR"));
      assertEquals("IRON_BARDING", MaterialNameResolver.describeLegacyAlias("IRON_HORSE_ARMOR"));
      assertEquals("THIN_GLASS", MaterialNameResolver.describeLegacyAlias("GLASS_PANE"));
      assertEquals("NETHER_FENCE", MaterialNameResolver.describeLegacyAlias("NETHER_BRICK_FENCE"));
      assertEquals("BRICK", MaterialNameResolver.describeLegacyAlias("BRICKS"));
      assertEquals("LONG_GRASS:1", MaterialNameResolver.describeLegacyAlias("TALL_GRASS"));
      assertEquals("GOLD_RECORD", MaterialNameResolver.describeLegacyAlias("MUSIC_DISC_13"));
      assertEquals("RECORD_12", MaterialNameResolver.describeLegacyAlias("MUSIC_DISC_WAIT"));
      assertEquals("REDSTONE_TORCH_ON", MaterialNameResolver.describeLegacyAlias("REDSTONE_TORCH"));
      assertEquals("HARD_CLAY", MaterialNameResolver.describeLegacyAlias("HARDENED_CLAY"));
      assertEquals("WEB", MaterialNameResolver.describeLegacyAlias("COBWEB"));
      assertEquals("WATER_LILY", MaterialNameResolver.describeLegacyAlias("LILY_PAD"));
      assertEquals("LONG_GRASS:2", MaterialNameResolver.describeLegacyAlias("FERN"));
      assertEquals("GOLDEN_APPLE:1", MaterialNameResolver.describeLegacyAlias("ENCHANTED_GOLDEN_APPLE"));
      assertEquals("MUSHROOM_SOUP", MaterialNameResolver.describeLegacyAlias("MUSHROOM_STEW"));
      assertEquals("PORK", MaterialNameResolver.describeLegacyAlias("PORKCHOP"));
      assertEquals("RAW_BEEF", MaterialNameResolver.describeLegacyAlias("BEEF"));
      assertEquals("RAW_CHICKEN", MaterialNameResolver.describeLegacyAlias("CHICKEN"));
      assertEquals("COOKED_FISH:0", MaterialNameResolver.describeLegacyAlias("COOKED_COD"));
      assertEquals("COOKED_FISH:1", MaterialNameResolver.describeLegacyAlias("COOKED_SALMON"));
      assertEquals("GRILLED_PORK", MaterialNameResolver.describeLegacyAlias("COOKED_PORKCHOP"));
      assertEquals("RAW_FISH:1", MaterialNameResolver.describeLegacyAlias("SALMON"));
      assertEquals("RAW_FISH:3", MaterialNameResolver.describeLegacyAlias("PUFFERFISH"));
      assertEquals("MONSTER_EGG:53", MaterialNameResolver.describeLegacyAlias("GIANT_SPAWN_EGG"));
      assertEquals("MONSTER_EGG:63", MaterialNameResolver.describeLegacyAlias("ENDER_DRAGON_SPAWN_EGG"));
      assertEquals("MONSTER_EGG:64", MaterialNameResolver.describeLegacyAlias("WITHER_SPAWN_EGG"));
      assertEquals("MONSTER_EGG:99", MaterialNameResolver.describeLegacyAlias("IRON_GOLEM_SPAWN_EGG"));
      assertEquals("BED", MaterialNameResolver.describeLegacyAlias("BLUE_BED"));
      assertEquals("SPRUCE_DOOR_ITEM", MaterialNameResolver.describeLegacyAlias("SPRUCE_DOOR"));
      assertEquals("WOOD_STEP:5", MaterialNameResolver.describeLegacyAlias("DARK_OAK_SLAB"));
      assertEquals("STONE_SLAB2:0", MaterialNameResolver.describeLegacyAlias("RED_SANDSTONE_SLAB"));
      assertEquals("CLAY_BRICK", MaterialNameResolver.describeLegacyAlias("BRICK"));
      assertEquals("NETHER_BRICK_ITEM", MaterialNameResolver.describeLegacyAlias("NETHER_BRICK"));
      assertEquals("SPECKLED_MELON", MaterialNameResolver.describeLegacyAlias("GLISTERING_MELON_SLICE"));
      assertEquals("EXP_BOTTLE", MaterialNameResolver.describeLegacyAlias("EXPERIENCE_BOTTLE"));
      assertEquals("FIREWORK", MaterialNameResolver.describeLegacyAlias("FIREWORK_ROCKET"));
      assertEquals("COBBLE_WALL:1", MaterialNameResolver.describeLegacyAlias("MOSSY_COBBLESTONE_WALL"));
      assertEquals("QUARTZ_BLOCK:2", MaterialNameResolver.describeLegacyAlias("QUARTZ_PILLAR"));
      assertEquals("RED_SANDSTONE:1", MaterialNameResolver.describeLegacyAlias("CHISELED_RED_SANDSTONE"));
      assertEquals("LONG_GRASS:1", MaterialNameResolver.describeLegacyAlias("SHORT_GRASS"));
   }

   @Test
   void describesModernNamesFromLegacyRuntimeStacks() {
      assertEquals("INK_SAC", MaterialNameResolver.describeModernMaterial("INK_SACK", (short)0));
      assertEquals("LAPIS_LAZULI", MaterialNameResolver.describeModernMaterial("INK_SACK", (short)4));
      assertEquals("BONE_MEAL", MaterialNameResolver.describeModernMaterial("INK_SACK", (short)15));
      assertEquals("LIGHT_GRAY_DYE", MaterialNameResolver.describeModernMaterial("INK_SACK", (short)7));
      assertEquals("DANDELION_YELLOW", MaterialNameResolver.describeModernMaterial("INK_SACK", (short)11));
      assertEquals("WHITE_TERRACOTTA", MaterialNameResolver.describeModernMaterial("STAINED_CLAY", (short)0));
      assertEquals("CAULDRON", MaterialNameResolver.describeModernMaterial("CAULDRON_ITEM", (short)0));
      assertEquals("SKELETON_SKULL", MaterialNameResolver.describeModernMaterial("SKULL_ITEM", (short)0));
      assertEquals("CREEPER_HEAD", MaterialNameResolver.describeModernMaterial("SKULL_ITEM", (short)4));
      assertEquals("BLAZE_SPAWN_EGG", MaterialNameResolver.describeModernMaterial("MONSTER_EGG", (short)61));
      assertEquals("VILLAGER_SPAWN_EGG", MaterialNameResolver.describeModernMaterial("MONSTER_EGG", (short)120));
   }

   @Test
   void resolvesLegacyBlockItemSplitsToItemForms() {
      ResolvedMaterial brewingStand = MaterialNameResolver.resolveLegacyRuntime("BREWING_STAND", (short)0);
      ResolvedMaterial cauldron = MaterialNameResolver.resolveLegacyRuntime("CAULDRON", (short)0);
      ResolvedMaterial flowerPot = MaterialNameResolver.resolveLegacyRuntime("FLOWER_POT", (short)0);

      assertTrue(brewingStand.getMaterial().name().endsWith("BREWING_STAND_ITEM"));
      assertTrue(cauldron.getMaterial().name().endsWith("CAULDRON_ITEM"));
      assertTrue(flowerPot.getMaterial().name().endsWith("FLOWER_POT_ITEM"));
      assertTrue(brewingStand.isAliasApplied());
      assertTrue(cauldron.isAliasApplied());
      assertTrue(flowerPot.isAliasApplied());
   }

   @Test
   void describesLegacyAliasesForSpawnEggsAndHeads() {
      assertEquals("MONSTER_EGG:61", MaterialNameResolver.describeLegacyAlias("BLAZE_SPAWN_EGG"));
      assertEquals("MONSTER_EGG:120", MaterialNameResolver.describeLegacyAlias("VILLAGER_SPAWN_EGG"));
      assertEquals("MONSTER_EGG:57", MaterialNameResolver.describeLegacyAlias("ZOMBIFIED_PIGLIN_SPAWN_EGG"));
      assertEquals("MONSTER_EGG:96", MaterialNameResolver.describeLegacyAlias("MOOSHROOM_SPAWN_EGG"));
      assertEquals("SKULL_ITEM:0", MaterialNameResolver.describeLegacyAlias("SKELETON_SKULL"));
      assertEquals("SKULL_ITEM:4", MaterialNameResolver.describeLegacyAlias("CREEPER_HEAD"));
   }

   @Test
   void resolvesSplitLegacyInkSackVariantsToTheirModernItems() {
      assertEquals("INK_SAC", MaterialNameResolver.resolve("INK_SACK", (short)0).getNormalizedName());
      assertEquals("LAPIS_LAZULI", MaterialNameResolver.resolve("INK_SACK", (short)4).getNormalizedName());
      assertEquals("BONE_MEAL", MaterialNameResolver.resolve("INK_SACK", (short)15).getNormalizedName());
   }

   @Test
   void resolvesLegacySemanticAliasesOnModernRuntime() {
      assertEquals("OAK_SIGN", MaterialNameResolver.resolve("SIGN", (short)0).getNormalizedName());
      assertEquals("SPAWNER", MaterialNameResolver.resolve("MOB_SPAWNER", (short)0).getNormalizedName());
      assertEquals("GRASS_BLOCK", MaterialNameResolver.resolve("GRASS", (short)0).getNormalizedName());
      assertEquals("MYCELIUM", MaterialNameResolver.resolve("MYCEL", (short)0).getNormalizedName());
      assertEquals("STONE_BRICKS", MaterialNameResolver.resolve("STONEBRICKS", (short)0).getNormalizedName());
      assertEquals("WHITE_TERRACOTTA", MaterialNameResolver.resolve("WHITE_STAINED_CLAY", (short)0).getNormalizedName());
      assertEquals("LIGHT_GRAY_DYE", MaterialNameResolver.resolve("LIGHT_GRAY_DYE", (short)0).getNormalizedName());
      assertEquals("YELLOW_DYE", MaterialNameResolver.resolve("DANDELION_YELLOW", (short)0).getNormalizedName());
      assertEquals("GREEN_DYE", MaterialNameResolver.resolve("CACTUS_GREEN", (short)0).getNormalizedName());
      assertEquals("RED_DYE", MaterialNameResolver.resolve("ROSE_RED", (short)0).getNormalizedName());
      assertEquals("COD", MaterialNameResolver.resolve("RAW_FISH", (short)0).getNormalizedName());
      assertEquals("SALMON", MaterialNameResolver.resolve("RAW_FISH", (short)1).getNormalizedName());
      assertEquals("SPRUCE_DOOR", MaterialNameResolver.resolve("SPRUCE_DOOR_ITEM", (short)0).getNormalizedName());
      assertEquals("RED_SANDSTONE_SLAB", MaterialNameResolver.resolve("STONE_SLAB2", (short)0).getNormalizedName());
      assertEquals("BRICK", MaterialNameResolver.resolve("CLAY_BRICK", (short)0).getNormalizedName());
      assertEquals("NETHER_BRICK", MaterialNameResolver.resolve("NETHER_BRICK_ITEM", (short)0).getNormalizedName());
      assertEquals("MOSSY_COBBLESTONE_WALL", MaterialNameResolver.resolve("COBBLE_WALL", (short)1).getNormalizedName());
      assertEquals("QUARTZ_PILLAR", MaterialNameResolver.resolve("QUARTZ_BLOCK", (short)2).getNormalizedName());
      assertEquals("LARGE_FERN", MaterialNameResolver.describeModernMaterial("DOUBLE_PLANT", (short)3));
   }
}
