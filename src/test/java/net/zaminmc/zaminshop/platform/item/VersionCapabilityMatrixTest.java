package net.zaminmc.zaminshop.platform.item;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionCapabilityMatrixTest {
   @Test
   void legacyServersDoNotAssumeModernUnbreakableOrShieldSupport() {
      VersionCapabilityMatrix matrix = new VersionCapabilityMatrix(new ServerCapabilities("1.8.8-R0.1-SNAPSHOT", true, false, false, false, false, false, false, false));

      assertFalse(matrix.supportsShieldMeta());
      assertFalse(matrix.supportsUnbreakableApi());
      assertFalse(matrix.supportsGoatHorns());
      assertFalse(matrix.supportsPotionMeta());
   }

   @Test
   void modernServersExposeFeaturesThroughReflectiveCapabilityChecks() {
      VersionCapabilityMatrix matrix = new VersionCapabilityMatrix(new ServerCapabilities("1.20.6-R0.1-SNAPSHOT", true, true, true, true, true, true, true, true));

      assertTrue(matrix.supportsPotionMeta());
      assertTrue(matrix.supportsShieldMeta());
      assertTrue(matrix.supportsUnbreakableApi());
      assertTrue(matrix.supportsPlayerProfileHeads());
      assertTrue(matrix.supportsArmorTrim());
   }
}
