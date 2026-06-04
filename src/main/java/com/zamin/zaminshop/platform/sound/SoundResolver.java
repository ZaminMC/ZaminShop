package com.zamin.zaminshop.platform.sound;

import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Sound;

public class SoundResolver {
   private static final Map<String, String> LEGACY_ALIASES = new HashMap<>();
   private static final Map<String, List<String>> LEGACY_FALLBACK_CANDIDATES = new HashMap<>();

   static {
      LEGACY_ALIASES.put("UI_BUTTON_CLICK", "CLICK");
      LEGACY_ALIASES.put("BLOCK_NOTE_BLOCK_PLING", "NOTE_PLING");
      LEGACY_ALIASES.put("ENTITY_EXPERIENCE_ORB_PICKUP", "ORB_PICKUP");
      LEGACY_ALIASES.put("ENTITY_VILLAGER_NO", "VILLAGER_NO");
      LEGACY_ALIASES.put("ENTITY_PLAYER_LEVELUP", "LEVEL_UP");

      registerLegacyFallback("UI_BUTTON_CLICK", "CLICK", "UI_BUTTON_CLICK");
      registerLegacyFallback("BLOCK_NOTE_BLOCK_PLING", "NOTE_PLING", "BLOCK_NOTE_BLOCK_PLING");
      registerLegacyFallback("ENTITY_EXPERIENCE_ORB_PICKUP", "ORB_PICKUP", "ENTITY_EXPERIENCE_ORB_PICKUP");
      registerLegacyFallback("ENTITY_VILLAGER_NO", "VILLAGER_NO", "ENTITY_VILLAGER_NO");
      registerLegacyFallback("ENTITY_PLAYER_LEVELUP", "LEVEL_UP", "ENTITY_PLAYER_LEVELUP");
   }

   private final ServerCapabilities capabilities;

   public SoundResolver(ServerCapabilities capabilities) {
      this.capabilities = capabilities;
   }

   public ResolvedSound resolve(CanonicalSoundSpec spec) {
      if (spec == null || spec.getToken() == null || spec.getToken().trim().isEmpty()) {
         return null;
      }

      String token = normalize(spec.getToken());
      if (this.capabilities.supportsModernSounds()) {
         if (token.contains(":")) {
            return ResolvedSound.modern(token.toLowerCase(Locale.ROOT));
         }

         try {
            Sound sound = Sound.valueOf(token);
            return ResolvedSound.modern(sound.getKey().getKey());
         } catch (IllegalArgumentException ignored) {
            return ResolvedSound.modern(token.toLowerCase(Locale.ROOT));
         }
      }

      String legacyToken = LEGACY_ALIASES.getOrDefault(token, token);
      for(String candidate : LEGACY_FALLBACK_CANDIDATES.getOrDefault(token, Arrays.asList(legacyToken, token))) {
         try {
            return ResolvedSound.legacy(Sound.valueOf(candidate));
         } catch (IllegalArgumentException ignored) {
         }
      }

      return null;
   }

   private static String normalize(String token) {
      String normalized = token.trim();
      if (normalized.startsWith("minecraft:")) {
         normalized = normalized.substring("minecraft:".length());
      } else if (normalized.startsWith("zamin:")) {
         normalized = normalized.substring("zamin:".length());
      }

      return normalized.toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
   }

   private static void registerLegacyFallback(String token, String... candidates) {
      LEGACY_FALLBACK_CANDIDATES.put(token, Arrays.asList(candidates));
   }
}
