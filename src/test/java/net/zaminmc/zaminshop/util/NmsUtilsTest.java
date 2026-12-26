package net.zaminmc.zaminshop.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NmsUtilsTest {
   @Test
   void mapsModernMinecraftVersionToLatestSupportedMinor() {
      assertEquals(NmsVersion.v1_21, NmsUtils.mapMinecraftVersionForTest("1.21.6"));
   }

   @Test
   void mapsUnknownPaperStyleVersionToLatestSupportedMinor() {
      assertEquals(NmsVersion.v1_21, NmsUtils.mapMinecraftVersionForTest("26.1.2"));
   }

   @Test
   void mapsUnknownPaperStyleVersionToSafeRelease() {
      assertEquals(Integer.valueOf(4), NmsUtils.mapMinecraftReleaseForTest("26.1.2"));
   }
}
