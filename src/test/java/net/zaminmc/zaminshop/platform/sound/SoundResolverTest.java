package net.zaminmc.zaminshop.platform.sound;

import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Sound;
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

   @Test
   void triesLegacyAliasBeforeModernNameOnPreFlatteningServers() {
      ServerCapabilities capabilities = new ServerCapabilities("test", true, false, true, false, false, false, false, false);
      List<String> candidates = new ArrayList<>();
      Sound expected = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
      SoundResolver resolver = new SoundResolver(capabilities, candidate -> {
         candidates.add(candidate);
         return "ORB_PICKUP".equals(candidate) ? expected : null;
      });

      ResolvedSound resolved = resolver.resolve(new CanonicalSoundSpec("ENTITY_EXPERIENCE_ORB_PICKUP"));

      assertNotNull(resolved);
      assertFalse(resolved.isModern());
      assertEquals(expected, resolved.getLegacySound());
      assertEquals(1, candidates.size());
      assertEquals("ORB_PICKUP", candidates.get(0));
   }

   @Test
   void upgradesLegacySoundNamesOnModernServers() {
      ServerCapabilities capabilities = new ServerCapabilities("test", true, false, true, true, true, true, true, true);

      assertEquals(
         "entity.player.levelup",
         new SoundResolver(capabilities).resolve(new CanonicalSoundSpec("LEVEL_UP")).getModernSoundKey()
      );
      assertEquals(
         "block.chest.open",
         new SoundResolver(capabilities).resolve(new CanonicalSoundSpec("CHEST_OPEN")).getModernSoundKey()
      );
      assertEquals(
         "entity.enderman.teleport",
         new SoundResolver(capabilities).resolve(new CanonicalSoundSpec("ENDERMAN_TELEPORT")).getModernSoundKey()
      );
   }
}
