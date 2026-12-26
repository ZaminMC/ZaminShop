package net.zaminmc.zaminshop.libs.deluxemenus.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression for the Paper 1.8.8 engine crashes: the old version encoding mapped
 * "1.8.8" to 188 and compared it against constants like {@code 1_16} (116), so as
 * integers 1.8.8 looked newer than 1.16. Every gate up to 1.19 was therefore true
 * on legacy servers and the engine classloaded modern Bukkit classes that do not
 * exist there (PDCMenuItemMarker → {@code NoSuchFieldError}/{@code NoClassDefFoundError}).
 *
 * <p>The new encoding {@code major * 10000 + minor * 100 + patch} must be monotonic
 * over the whole supported range so every {@code VersionHelper} gate evaluates
 * correctly on legacy servers. Pure string parsing — no Bukkit classes involved.</p>
 */
class ServerVersionNumberTest {

   @Test
   void parsesBukkitVersionStrings() {
      assertEquals(10808, ServerVersionNumber.parse("1.8.8-R0.1-SNAPSHOT"));
      assertEquals(10900, ServerVersionNumber.parse("1.9-R0.1-SNAPSHOT"));
      assertEquals(10904, ServerVersionNumber.parse("1.9.4-R0.1-SNAPSHOT"));
      assertEquals(11002, ServerVersionNumber.parse("1.10.2-R0.1-SNAPSHOT"));
      assertEquals(11102, ServerVersionNumber.parse("1.11.2-R0.1-SNAPSHOT"));
      assertEquals(11600, ServerVersionNumber.parse("1.16-R0.1-SNAPSHOT"));
      assertEquals(11605, ServerVersionNumber.parse("1.16.5-R0.1-SNAPSHOT"));
      assertEquals(11904, ServerVersionNumber.parse("1.19.4-R0.1-SNAPSHOT"));
      assertEquals(12005, ServerVersionNumber.parse("1.20.5-R0.1-SNAPSHOT"));
      assertEquals(12102, ServerVersionNumber.parse("1.21.2-R0.1-SNAPSHOT"));
      assertEquals(12110, ServerVersionNumber.parse("1.21.10-R0.1-SNAPSHOT"));
      assertEquals(260100, ServerVersionNumber.parse("26.1-R0.1-SNAPSHOT"));
      assertEquals(260400, ServerVersionNumber.parse("26.4-R0.1-SNAPSHOT"));
   }

   @Test
   void versionOrderIsMonotonicAcrossTheFullRange() {
      String[] ascending = {
         "1.8", "1.8.8", "1.9", "1.9.4", "1.10.2", "1.11.2", "1.12.2", "1.13.2",
         "1.14.4", "1.16.1", "1.16.5", "1.17.1", "1.19.4", "1.20.4", "1.20.6",
         "1.21.2", "1.21.3", "1.21.4", "1.21.10", "1.21.11", "26.1", "26.4"
      };

      for (int index = 1; index < ascending.length; index++) {
         int previous = ServerVersionNumber.parse(ascending[index - 1]);
         int current = ServerVersionNumber.parse(ascending[index]);
         assertTrue(previous < current,
            ascending[index - 1] + " (" + previous + ") must sort below "
               + ascending[index] + " (" + current + ")");
      }
   }

   /**
    * The historical bug, pinned: 1.8.8 must evaluate OLDER than 1.16 (the old
    * encoding produced 188 vs 116, wrongly claiming the opposite), older than
    * 1.9's gate value, and older than every 1.9+ feature gate.
    */
   @Test
   void legacy188VersionsSortBelowEveryModernGate() {
      int legacy188 = ServerVersionNumber.parse("1.8.8-R0.1-SNAPSHOT");

      assertTrue(legacy188 < ServerVersionNumber.parse("1.9-R0.1-SNAPSHOT"), "1.8.8 < 1.9");
      assertTrue(legacy188 < ServerVersionNumber.parse("1.16-R0.1-SNAPSHOT"), "1.8.8 < 1.16");
      assertTrue(legacy188 < ServerVersionNumber.parse("1.9.4-R0.1-SNAPSHOT"), "1.8.8 < 1.9.4");
   }

   @Test
   void unparseableVersionStringsMapToNegativeOne() {
      assertEquals(-1, ServerVersionNumber.parse(null));
      assertEquals(-1, ServerVersionNumber.parse("not-a-version"));
      assertEquals(-1, ServerVersionNumber.parse(""));
   }
}
