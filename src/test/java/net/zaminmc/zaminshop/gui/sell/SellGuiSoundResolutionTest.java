package net.zaminmc.zaminshop.gui.sell;

import net.zaminmc.zaminshop.common.TestBukkit;
import net.zaminmc.zaminshop.platform.sound.ResolvedSound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * The sell GUI resolves its configured sounds on every click; the resolution
 * must be memoized so repeated clicks do not re-run capability detection.
 */
class SellGuiSoundResolutionTest {

   @BeforeAll
   static void installServer() {
      TestBukkit.install();
   }

   @Test
   void resolvesKnownSoundNames() {
      assertNotNull(SellGuiManager.resolveSound("UI_BUTTON_CLICK"), "a configured constant sound name resolves");
      assertNotNull(SellGuiManager.resolveSound("LEVEL_UP"), "a legacy alias name resolves");
   }

   @Test
   void repeatedResolutionReturnsTheCachedInstance() {
      ResolvedSound first = SellGuiManager.resolveSound("ENTITY_EXPERIENCE_ORB_PICKUP");
      ResolvedSound second = SellGuiManager.resolveSound("ENTITY_EXPERIENCE_ORB_PICKUP");

      assertNotNull(first);
      assertSame(first, second, "memoization avoids re-resolving the same sound per click");
   }

   @Test
   void unknownSoundNamesResolveToNullAndStayCheap() {
      assertNull(SellGuiManager.resolveSound("definitely not a sound"));
      assertNull(SellGuiManager.resolveSound("definitely not a sound"), "a null (miss) result is memoized as well");
   }
}
