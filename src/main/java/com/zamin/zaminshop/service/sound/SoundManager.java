package com.zamin.zaminshop.service.sound;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.sound.ResolvedSound;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class SoundManager {
   private ZaminShopPlugin main;
   private Map<SoundAction, String> sounds;
   private Map<SoundAction, Sound> legacySounds;
   private ServerCapabilities capabilities;
   private ConfiguredSoundSupport configuredSoundSupport;

   public SoundManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.sounds = new HashMap<>();
      this.legacySounds = new HashMap<>();
      this.capabilities = (new ServerCapabilityDetector()).detect();
      this.configuredSoundSupport = new ConfiguredSoundSupport(this.capabilities);
   }

   public void loadSounds() {
      this.sounds.clear();
      this.legacySounds.clear();
      this.capabilities = (new ServerCapabilityDetector()).detect();
      this.configuredSoundSupport = new ConfiguredSoundSupport(this.capabilities);
      ConfigurationSection soundSection = Settings.getGuiSettingsConfig().isConfigurationSection("sounds") ? Settings.getGuiSettingsConfig().getConfigurationSection("sounds") : this.main.getConfigMain().getConfig().getConfigurationSection("sounds");
      if (soundSection == null) {
         ZaminShopPlugin.getInstance().warning(Lang.WARN_SOUND_CONFIG_MISSING.toString());
      } else {
         Arrays.asList(SoundAction.values()).forEach((action) -> this.loadSound(soundSection, action));
         this.main.debug("Loaded " + (this.sounds.size() + this.legacySounds.size()) + " sounds.");
      }
   }

   private void loadSound(ConfigurationSection soundSection, SoundAction action) {
      String configured = soundSection.getString(action.name());
      ResolvedSound resolvedSound = this.configuredSoundSupport.resolve(configured);
      if (resolvedSound == null) {
         this.main.warning(
            Lang.WARN_SOUND_COMPATIBILITY.format(
               "%sound%", String.valueOf(configured),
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

   public void playSound(Player player, SoundAction action) {
      if (this.legacySounds.containsKey(action)) {
         Sound sound = (Sound)this.legacySounds.get(action);
         player.playSound(player.getLocation(), sound, 0.2F, 1.0F);
      } else if (this.sounds.containsKey(action)) {
         String soundKey = (String)this.sounds.get(action);
         player.playSound(player.getLocation(), soundKey, 0.2F, 1.0F);
      }

   }

   public int getLoadedSoundCount() {
      return this.sounds.size() + this.legacySounds.size();
   }
}


