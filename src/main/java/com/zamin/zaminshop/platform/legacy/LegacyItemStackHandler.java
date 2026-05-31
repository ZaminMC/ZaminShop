package com.zamin.zaminshop.platform.legacy;

import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class LegacyItemStackHandler {
   private static final short LEGACY_PLAYER_HEAD_DATA = 3;

   private LegacyItemStackHandler() {
   }

   public static boolean isSpawner(Material material) {
      return matchesByVersion(material, "SPAWNER", "MOB_SPAWNER");
   }

   public static boolean isFirework(Material material) {
      return matchesByVersion(material, "FIREWORK_ROCKET", "FIREWORK");
   }

   public static boolean isFireworkStar(Material material) {
      return matchesByVersion(material, "FIREWORK_STAR", "FIREWORK_CHARGE");
   }

   public static boolean isBanner(Material material) {
      String materialName = material.name();
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13) ? materialName.endsWith("BANNER") : materialName.equals("BANNER");
   }

   public static boolean isPlayerHead(ItemStack itemStack) {
      Material material = itemStack.getType();
      if (NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13)) {
         return material.name().equals("PLAYER_HEAD");
      } else {
         return material.name().equals("SKULL_ITEM") && itemStack.getDurability() == LEGACY_PLAYER_HEAD_DATA;
      }
   }

   public static boolean isSpawnEgg(Material material) {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13) ? material.name().contains("SPAWN_EGG") : material.name().equals("MONSTER_EGG");
   }

   private static boolean matchesByVersion(Material material, String modernName, String legacyName) {
      String materialName = material.name();
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13) ? materialName.equals(modernName) : materialName.equals(legacyName);
   }
}


