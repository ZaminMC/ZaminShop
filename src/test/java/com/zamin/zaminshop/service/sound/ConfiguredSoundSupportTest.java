package com.zamin.zaminshop.service.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import org.junit.jupiter.api.Test;

class ConfiguredSoundSupportTest {

   @Test
   void parseUsesProvidedDefaultsForMissingVolumeAndPitch() {
      ConfiguredSoundSupport soundSupport = new ConfiguredSoundSupport(modernCapabilities());

      ConfiguredSoundSupport.ParsedConfiguredSound parsed = soundSupport.parse("ENTITY_EXPERIENCE_ORB_PICKUP", 0.2F, 1.0F);

      assertNotNull(parsed);
      assertEquals("ENTITY_EXPERIENCE_ORB_PICKUP", parsed.getToken());
      assertEquals(0.2F, parsed.getVolume());
      assertEquals(1.0F, parsed.getPitch());
   }

   @Test
   void parseFallsBackWhenVolumeAndPitchAreInvalid() {
      ConfiguredSoundSupport soundSupport = new ConfiguredSoundSupport(modernCapabilities());

      ConfiguredSoundSupport.ParsedConfiguredSound parsed = soundSupport.parse("ENTITY_EXPERIENCE_ORB_PICKUP nope bad", 0.2F, 1.0F);

      assertNotNull(parsed);
      assertEquals(0.2F, parsed.getVolume());
      assertEquals(1.0F, parsed.getPitch());
   }

   @Test
   void canResolveUnderstandsConfiguredArgumentsWithExtraNumbers() {
      ConfiguredSoundSupport soundSupport = new ConfiguredSoundSupport(modernCapabilities());

      assertTrue(soundSupport.canResolve("ENTITY_EXPERIENCE_ORB_PICKUP 0.4 1.2"));
      assertFalse(soundSupport.canResolve(""));
   }

   private static ServerCapabilities modernCapabilities() {
      return new ServerCapabilities("1.20.4", false, true, true, true, true, true, true, true);
   }
}
