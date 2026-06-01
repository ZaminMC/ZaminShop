package com.zamin.zaminshop.platform.capability;

import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

public class ServerCapabilityDetector {
   public ServerCapabilities detect() {
      String version = "unknown";
      boolean hasLiveServer = false;
      try {
         version = Bukkit.getBukkitVersion();
         hasLiveServer = Bukkit.getServer() != null;
      } catch (RuntimeException ignored) {
      }

      if (!hasLiveServer) {
         return this.detectFromApi(version);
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

   private ServerCapabilities detectFromApi(String version) {
      boolean flattening = Material.getMaterial("RED_WOOL") != null;
      boolean customModelData = hasMethod(ItemMeta.class, "hasCustomModelData");
      boolean offhand = hasMethod(PlayerInventory.class, "getItemInOffHand");
      boolean hexColors = classExists("net.md_5.bungee.api.ChatColor");
      boolean modernSounds = classExists("org.bukkit.SoundCategory");
      boolean adventureComponents = classExists("net.kyori.adventure.text.Component");
      boolean longInventoryTitles = offhand;
      return new ServerCapabilities(version, flattening, !flattening, customModelData, hexColors, modernSounds, offhand, adventureComponents, longInventoryTitles);
   }

   private static boolean hasMethod(Class<?> type, String methodName, Class<?>... parameterTypes) {
      try {
         type.getMethod(methodName, parameterTypes);
         return true;
      } catch (NoSuchMethodException ignored) {
         return false;
      }
   }

   private static boolean classExists(String className) {
      try {
         Class.forName(className);
         return true;
      } catch (ClassNotFoundException ignored) {
         return false;
      }
   }
}
