package net.zaminmc.zaminshop.service.sound;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilities;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.sound.ResolvedSound;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class SoundManager {
   private ZaminShopPlugin main;
   private Map<SoundAction, String> sounds;
   private Map<SoundAction, Sound> legacySounds;
   private ServerCapabilities capabilities;

   public SoundManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.sounds = new HashMap<>();
      this.legacySounds = new HashMap<>();
      this.capabilities = (new ServerCapabilityDetector()).detect();
   }

   public void loadSounds() {
      this.sounds.clear();
      this.legacySounds.clear();
      this.capabilities = (new ServerCapabilityDetector()).detect();
      ConfigurationSection soundSection = Settings.getGuiSettingsConfig().isConfigurationSection("sounds") ? Settings.getGuiSettingsConfig().getConfigurationSection("sounds") : this.main.getConfigMain().getConfig().getConfigurationSection("sounds");
      if (soundSection == null) {
         ZaminShopPlugin.getInstance().warning(Lang.WARN_SOUND_CONFIG_MISSING.toString());
      } else {
         Arrays.asList(SoundAction.values()).forEach((action) -> this.loadSound(soundSection, action));
         this.main.debug("Loaded " + (this.sounds.size() + this.legacySounds.size()) + " sounds.");
      }
   }

   private void loadSound(ConfigurationSection soundSection, SoundAction action) {
      String configuredSound = this.resolveConfiguredSound(soundSection, action);
      if (this.isDisabledSound(configuredSound)) {
         return;
      }

      SoundResolver resolver = new SoundResolver(this.capabilities);
      ResolvedSound resolvedSound = resolver.resolve(new CanonicalSoundSpec(configuredSound));
      if (resolvedSound == null) {
         this.main.warning(
            Lang.WARN_SOUND_COMPATIBILITY.format(
               "%sound%", configuredSound,
               "%action%", action.name(),
               "%version%", this.capabilities.getServerVersion()
            )
         );
         return;
      }

      if (resolvedSound.isModern()) {
         this.sounds.put(action, resolvedSound.getModernSoundKey());
      } else {
         this.legacySounds.put(action, resolvedSound.getLegacySound());
      }
   }

   String resolveConfiguredSound(ConfigurationSection soundSection, SoundAction action) {
      if (soundSection == null || action == null) {
         return null;
      }

      String kebabCaseKey = action.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
      if (soundSection.isSet(kebabCaseKey)) {
         return soundSection.getString(kebabCaseKey);
      }
      if (soundSection.isSet(action.name())) {
         return soundSection.getString(action.name());
      }
      return null;
   }

   public static boolean isDisabledSound(String configuredSound) {
      if (configuredSound == null) {
         return true;
      }

      String normalized = configuredSound.trim();
      if (normalized.isEmpty()) {
         return true;
      }

      normalized = normalized.toLowerCase(java.util.Locale.ROOT);
      return "none".equals(normalized)
         || "disabled".equals(normalized)
         || "off".equals(normalized)
         || "false".equals(normalized)
         || "null".equals(normalized);
   }

   public void playSound(Player player, SoundAction action) {
      if (this.legacySounds.containsKey(action)) {
         Sound sound = (Sound)this.legacySounds.get(action);
         player.playSound(player.getLocation(), sound, 0.2F, 1.0F);
      } else if (this.sounds.containsKey(action)) {
         String soundKey = (String)this.sounds.get(action);
         player.playSound(player.getLocation(), soundKey, 0.2F, 1.0F);
      }

   }

   /**
    * Plays an optional configuration sound through the same version-aware
    * resolver used by built-in GUI sounds.
    *
    * @param player sound recipient
    * @param configuredSound legacy enum name or modern sound key
    */
   public void playConfiguredSound(Player player, String configuredSound) {
      if (player == null || configuredSound == null || configuredSound.trim().isEmpty()) {
         return;
      }
      ResolvedSound resolved = new SoundResolver(this.capabilities).resolve(new CanonicalSoundSpec(configuredSound));
      if (resolved == null) {
         return;
      }
      if (resolved.isModern()) {
         player.playSound(player.getLocation(), resolved.getModernSoundKey(), 0.2F, 1.0F);
      } else {
         player.playSound(player.getLocation(), resolved.getLegacySound(), 0.2F, 1.0F);
      }
   }

   public int getLoadedSoundCount() {
      return this.sounds.size() + this.legacySounds.size();
   }
}
