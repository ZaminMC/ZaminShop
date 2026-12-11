package net.zaminmc.zaminshop.platform.sound;

import org.bukkit.Sound;

public class ResolvedSound {
   private final Sound legacySound;
   private final String modernSoundKey;

   private ResolvedSound(Sound legacySound, String modernSoundKey) {
      this.legacySound = legacySound;
      this.modernSoundKey = modernSoundKey;
   }

   public static ResolvedSound legacy(Sound sound) {
      return new ResolvedSound(sound, null);
   }

   public static ResolvedSound modern(String soundKey) {
      return new ResolvedSound(null, soundKey);
   }

   public Sound getLegacySound() {
      return this.legacySound;
   }

   public String getModernSoundKey() {
      return this.modernSoundKey;
   }

   public boolean isModern() {
      return this.modernSoundKey != null;
   }
}
