package net.zaminmc.zaminshop.platform.text;

import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompatibilityTextResolverTest {
   @Test
   void stripsHexWhenUnsupported() {
      ServerCapabilities capabilities = new ServerCapabilities("test", false, true, false, false, false, true, false, false);

      assertEquals("&aText", new ColorResolver(capabilities).resolve("#ff0000&aText"));
   }

   @Test
   void truncatesLegacyInventoryTitle() {
      ServerCapabilities capabilities = new ServerCapabilities("test", false, true, false, false, false, true, false, false);

      assertEquals(32, new InventoryTitleResolver(capabilities).resolve("123456789012345678901234567890123").length());
   }
}
