package net.zaminmc.zaminshop.platform.capability;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

public class ServerCapabilityDetector {
   public ServerCapabilities detect() {
      String version = "unknown";
      try {
         version = Bukkit.getBukkitVersion();
      } catch (RuntimeException ignored) {
      }

      boolean hasLiveServer = false;
      try {
         hasLiveServer = Bukkit.getServer() != null;
      } catch (RuntimeException ignored) {
      }

      return this.detectFromApi(version, hasLiveServer);
   }

   private ServerCapabilities detectFromApi(String version, boolean liveServer) {
      boolean flattening = Material.getMaterial("RED_WOOL") != null;
      boolean customModelData = hasMethod(ItemMeta.class, "hasCustomModelData");
      boolean offhand = hasMethod(PlayerInventory.class, "getItemInOffHand");
      boolean hexColors = hasStaticMethod("net.md_5.bungee.api.ChatColor", "of", String.class);
      boolean modernSounds = flattening;
      boolean adventureComponents = classExists("net.kyori.adventure.text.Component");
      boolean longInventoryTitles = offhand;
      return new ServerCapabilities(version, liveServer, flattening, !flattening, customModelData, hexColors, modernSounds, offhand, adventureComponents, longInventoryTitles);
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

   private static boolean hasStaticMethod(String className, String methodName, Class<?>... parameterTypes) {
      try {
         Class<?> type = Class.forName(className);
         type.getMethod(methodName, parameterTypes);
         return true;
      } catch (ClassNotFoundException | NoSuchMethodException ignored) {
         return false;
      }
   }
}
