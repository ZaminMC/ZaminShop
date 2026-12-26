package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Pins the hand-curated modern-to-legacy material table used by the engine
 * menus on pre-1.13 servers. The seven names in
 * {@link #mapsExactlyTheBundledMenuMaterialsThatFailedOnLegacyServers} are
 * the materials the bundled engine menus actually use and that the 1.8.8
 * material registry rejected before the fallback existed.
 */
class LegacyMaterialFallbackTest {
   @Test
   void mapsExactlyTheBundledMenuMaterialsThatFailedOnLegacyServers() {
      assertLegacy("GRAY_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", (short) 7);
      assertLegacy("RED_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", (short) 14);
      assertLegacy("LIME_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", (short) 5);
      assertLegacy("GREEN_STAINED_GLASS", "STAINED_GLASS", (short) 13);
      assertLegacy("RED_STAINED_GLASS", "STAINED_GLASS", (short) 14);
      assertLegacy("OAK_SIGN", "SIGN", (short) 0);
      assertLegacy("WRITABLE_BOOK", "BOOK_AND_QUILL", (short) 0);
   }

   @Test
   void mapsTheObviousSiblingsOfTheFailingFamilies() {
      assertLegacy("WHITE_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", (short) 0);
      assertLegacy("BLACK_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", (short) 15);
      assertLegacy("LIGHT_BLUE_STAINED_GLASS_PANE", "STAINED_GLASS_PANE", (short) 3);
      assertLegacy("LIGHT_GRAY_STAINED_GLASS", "STAINED_GLASS", (short) 8);
      assertLegacy("MAGENTA_STAINED_GLASS", "STAINED_GLASS", (short) 2);
      assertLegacy("OAK_PLANKS", "WOOD", (short) 0);
      assertLegacy("SPRUCE_PLANKS", "WOOD", (short) 1);
      assertLegacy("BIRCH_PLANKS", "WOOD", (short) 2);
      assertLegacy("JUNGLE_PLANKS", "WOOD", (short) 3);
      assertLegacy("ACACIA_PLANKS", "WOOD", (short) 4);
      assertLegacy("DARK_OAK_PLANKS", "WOOD", (short) 5);
      assertLegacy("SPRUCE_SIGN", "SIGN", (short) 0);
      assertLegacy("DARK_OAK_WALL_SIGN", "SIGN", (short) 0);
      assertLegacy("CRIMSON_SIGN", "SIGN", (short) 0);
   }

   @Test
   void normalizesCaseAndWhitespace() {
      assertLegacy("  gray_stained_glass_pane ", "STAINED_GLASS_PANE", (short) 7);
      assertLegacy("writable book", "BOOK_AND_QUILL", (short) 0);
   }

   @Test
   void leavesNamesWithoutLegacyEquivalentUnmapped() {
      // 1.13+ materials with no pre-1.13 counterpart must stay unmapped so the
      // fail-loud validation keeps rejecting them.
      assertNull(LegacyMaterialFallback.legacyFallbackFor("NAUTILUS_SHELL"));
      assertNull(LegacyMaterialFallback.legacyFallbackFor("CRIMSON_PLANKS"));
      assertNull(LegacyMaterialFallback.legacyFallbackFor("MANGROVE_PLANKS"));
      assertNull(LegacyMaterialFallback.legacyFallbackFor("DEFINITELY_NOT_A_MATERIAL"));
      // Identity mappings need no entry: the name exists in both registries.
      assertNull(LegacyMaterialFallback.legacyFallbackFor("PAPER"));
      assertNull(LegacyMaterialFallback.legacyFallbackFor("ARROW"));
      assertNull(LegacyMaterialFallback.legacyFallbackFor(null));
      assertNull(LegacyMaterialFallback.legacyFallbackFor("   "));
   }

   @Test
   void tryResolveIsNoopWhenTheNameResolvesNatively() {
      // The test runtime is a modern (1.13+) registry: every modern name in the
      // table resolves natively, so the runtime-aware resolution must opt out.
      assertNull(LegacyMaterialFallback.tryResolve("GRAY_STAINED_GLASS_PANE"));
      assertNull(LegacyMaterialFallback.tryResolve("OAK_SIGN"));
      assertNull(LegacyMaterialFallback.tryResolve("PAPER"));
      // Unknown names stay unresolved (fail-loud preserved).
      assertNull(LegacyMaterialFallback.tryResolve("DEFINITELY_NOT_A_MATERIAL"));
      assertNull(LegacyMaterialFallback.tryResolve(null));
      assertNull(LegacyMaterialFallback.tryResolve("   "));
   }

   private static void assertLegacy(String modernName, String legacyName, short dataValue) {
      LegacyMaterialFallback.LegacyMaterial reference = LegacyMaterialFallback.legacyFallbackFor(modernName);
      assertNotNull(reference, "no legacy fallback for " + modernName);
      assertEquals(legacyName, reference.getMaterialName(), modernName);
      assertEquals(dataValue, reference.getDataValue(), modernName);
      assertNotNull(reference.toString());
   }
}
