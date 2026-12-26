package net.zaminmc.zaminshop.platform.sound;

import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Sound;

public class SoundResolver {
   private static final Map<String, String> MODERN_ALIASES = new HashMap<>();
   private static final Map<String, String> LEGACY_ALIASES = new HashMap<>();
   private static final Map<String, List<String>> LEGACY_FALLBACK_CANDIDATES = new HashMap<>();

   static {
      registerAliasGroup("UI_BUTTON_CLICK", "CLICK");
      registerAliasGroup("BLOCK_NOTE_BLOCK_PLING", "NOTE_PLING");
      registerAliasGroup("ENTITY_EXPERIENCE_ORB_PICKUP", "ORB_PICKUP");
      registerAliasGroup("ENTITY_VILLAGER_NO", "VILLAGER_NO");
      registerAliasGroup("ENTITY_PLAYER_LEVELUP", "LEVEL_UP");
      registerAliasGroup("BLOCK_CHEST_OPEN", "CHEST_OPEN");
      registerAliasGroup("BLOCK_CHEST_CLOSE", "CHEST_CLOSE");
      registerAliasGroup("ENTITY_ENDERMAN_TELEPORT", "ENDERMAN_TELEPORT");
      registerAliasGroup("ENTITY_ITEM_PICKUP", "ITEM_PICKUP");
      registerAliasGroup("ENTITY_PLAYER_BURP", "BURP");
      registerAliasGroup("ENTITY_ARROW_HIT_PLAYER", "SUCCESSFUL_HIT");
   }

   private final ServerCapabilities capabilities;
   private final LegacySoundLookup legacySoundLookup;

   public SoundResolver(ServerCapabilities capabilities) {
      this(capabilities, SoundResolver::resolveLegacySound);
   }

   SoundResolver(ServerCapabilities capabilities, LegacySoundLookup legacySoundLookup) {
      this.capabilities = capabilities;
      this.legacySoundLookup = legacySoundLookup;
   }

   public ResolvedSound resolve(CanonicalSoundSpec spec) {
      if (spec == null || spec.getToken() == null || spec.getToken().trim().isEmpty()) {
         return null;
      }

      String token = normalize(spec.getToken());
      if (this.capabilities.supportsModernSounds()) {
         String modernToken = MODERN_ALIASES.getOrDefault(token, token);
         if (!isKnownModernSound(modernToken)) {
            return null;
         }

         // Modern Paper no longer guarantees that org.bukkit.Sound behaves like
         // an enum at runtime, so the modern branch stays key-based after
         // validation succeeds.
         return ResolvedSound.modern(toModernSoundKey(modernToken));
      }

      String legacyToken = LEGACY_ALIASES.getOrDefault(token, token);
      for(String candidate : LEGACY_FALLBACK_CANDIDATES.getOrDefault(token, Arrays.asList(legacyToken, token))) {
         Sound legacySound = this.legacySoundLookup.resolve(candidate);
         if (legacySound != null) {
            return ResolvedSound.legacy(legacySound);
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

   private static void registerAliasGroup(String modernToken, String... legacyTokens) {
      MODERN_ALIASES.put(modernToken, modernToken);
      LEGACY_ALIASES.put(modernToken, legacyTokens[0]);
      List<String> candidates = new java.util.ArrayList<String>();
      candidates.addAll(Arrays.asList(legacyTokens));
      candidates.add(modernToken);
      LEGACY_FALLBACK_CANDIDATES.put(modernToken, candidates);

      for(String legacyToken : legacyTokens) {
         MODERN_ALIASES.put(legacyToken, modernToken);
         LEGACY_ALIASES.put(legacyToken, legacyToken);
         LEGACY_FALLBACK_CANDIDATES.put(legacyToken, candidates);
      }
   }

   private static String toModernSoundKey(String token) {
      return token.toLowerCase(Locale.ROOT).replace('_', '.');
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private static boolean isKnownModernSound(String token) {
      if (token == null || token.trim().isEmpty()) {
         return false;
      }
      if (MODERN_ALIASES.containsKey(token) || LEGACY_ALIASES.containsKey(token)) {
         return true;
      }
      if (!Sound.class.isEnum()) {
         return token.contains(".") || token.contains(":");
      }

      try {
         Enum.valueOf((Class<? extends Enum>)Sound.class, token);
         return true;
      } catch (IllegalArgumentException ignored) {
         return false;
      }
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private static Sound resolveLegacySound(String candidate) {
      if (candidate == null || !Sound.class.isEnum()) {
         return null;
      }

      try {
         return (Sound)Enum.valueOf((Class<? extends Enum>)Sound.class, candidate);
      } catch (IllegalArgumentException ignored) {
         return null;
      }
   }

   interface LegacySoundLookup {
      Sound resolve(String candidate);
   }
}
