package com.zamin.zaminshop.platform.capability;

import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.bukkit.Bukkit;

public class ServerCapabilityDetector {
   public ServerCapabilities detect() {
      String version = "unknown";
      try {
         version = Bukkit.getBukkitVersion();
      } catch (RuntimeException ignored) {
      }

      boolean flattening = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13);
      boolean customModelData = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_14);
      boolean hexColors = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_16);
      boolean modernSounds = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_17);
      boolean offhand = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9);
      boolean adventureComponents = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_16);
      boolean longInventoryTitles = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9);
      return new ServerCapabilities(version, flattening, !flattening, customModelData, hexColors, modernSounds, offhand, adventureComponents, longInventoryTitles);
   }
}
