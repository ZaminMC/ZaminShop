package com.zamin.zaminshop.service.sound;

import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import com.zamin.zaminshop.platform.sound.ResolvedSound;
import com.zamin.zaminshop.platform.sound.SoundResolver;
import org.bukkit.entity.Player;

public class ConfiguredSoundSupport {
   private final SoundResolver soundResolver;

   public ConfiguredSoundSupport(ServerCapabilities capabilities) {
      this.soundResolver = new SoundResolver(capabilities);
   }

   public ParsedConfiguredSound parse(String raw, float defaultVolume, float defaultPitch) {
      if (raw == null || raw.trim().isEmpty()) {
         return null;
      }

      String[] parts = raw.trim().split("\\s+");
      if (parts.length == 0 || parts[0].trim().isEmpty()) {
         return null;
      }

      return new ParsedConfiguredSound(parts[0].trim(), this.parseFloat(parts, 1, defaultVolume), this.parseFloat(parts, 2, defaultPitch));
   }

   public ResolvedSound resolve(String raw) {
      ParsedConfiguredSound parsed = this.parse(raw, 1.0F, 1.0F);
      return parsed == null ? null : this.resolveToken(parsed.getToken());
   }

   public ResolvedSound resolveToken(String token) {
      return token != null && !token.trim().isEmpty() ? this.soundResolver.resolve(new CanonicalSoundSpec(token.trim())) : null;
   }

   public boolean canResolve(String raw) {
      return this.resolve(raw) != null;
   }

   public boolean play(Player player, String raw, float defaultVolume, float defaultPitch) {
      if (player == null) {
         return false;
      }

      ParsedConfiguredSound parsed = this.parse(raw, defaultVolume, defaultPitch);
      if (parsed == null) {
         return false;
      }

      ResolvedSound resolvedSound = this.resolveToken(parsed.getToken());
      if (resolvedSound == null) {
         return false;
      }

      if (resolvedSound.isModern()) {
         player.playSound(player.getLocation(), resolvedSound.getModernSoundKey(), parsed.getVolume(), parsed.getPitch());
      } else {
         player.playSound(player.getLocation(), resolvedSound.getLegacySound(), parsed.getVolume(), parsed.getPitch());
      }

      return true;
   }

   private float parseFloat(String[] parts, int index, float fallback) {
      if (parts.length <= index) {
         return fallback;
      }

      try {
         return Float.parseFloat(parts[index]);
      } catch (NumberFormatException ignored) {
         return fallback;
      }
   }

   public static final class ParsedConfiguredSound {
      private final String token;
      private final float volume;
      private final float pitch;

      private ParsedConfiguredSound(String token, float volume, float pitch) {
         this.token = token;
         this.volume = volume;
         this.pitch = pitch;
      }

      public String getToken() {
         return this.token;
      }

      public float getVolume() {
         return this.volume;
      }

      public float getPitch() {
         return this.pitch;
      }
   }
}
