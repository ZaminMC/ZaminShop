package com.zamin.zaminshop.platform.sound;

import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundResolverTest {
   @Test
   void resolvesModernSoundNameToKey() {
      ServerCapabilities capabilities = new ServerCapabilities("test", true, false, true, true, true, true, true, true);

      ResolvedSound resolved = new SoundResolver(capabilities).resolve(new CanonicalSoundSpec("UI_BUTTON_CLICK"));

      assertNotNull(resolved);
      assertTrue(resolved.isModern());
      assertEquals("ui.button.click", resolved.getModernSoundKey());
   }

   @Test
   void resolvesLegacyFallbackSoundForPreFlatteningServers() {
      ServerCapabilities capabilities = new ServerCapabilities("test", true, false, true, false, false, false, false, false);

      ResolvedSound resolved = new SoundResolver(capabilities).resolve(new CanonicalSoundSpec("ENTITY_EXPERIENCE_ORB_PICKUP"));

      assertNotNull(resolved);
      assertFalse(resolved.isModern());
      assertEquals("ENTITY_EXPERIENCE_ORB_PICKUP", resolved.getLegacySound().name());
   }
}
