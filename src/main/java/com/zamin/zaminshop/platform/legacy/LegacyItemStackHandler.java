package com.zamin.zaminshop.platform.legacy;

import com.zamin.zaminshop.platform.item.ItemRuntimeSupport;
import com.zamin.zaminshop.platform.item.RuntimeMaterialMatcher;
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
      return ItemRuntimeSupport.current().supportsFlattening()
         ? material != null && RuntimeMaterialMatcher.resolve("WHITE_BANNER") != null && material.name().endsWith("BANNER")
         : RuntimeMaterialMatcher.isType(material, "BANNER");
   }

   public static boolean isPlayerHead(ItemStack itemStack) {
      Material material = itemStack.getType();
      if (ItemRuntimeSupport.current().supportsFlattening()) {
         return RuntimeMaterialMatcher.isType(material, "PLAYER_HEAD");
      } else {
         return RuntimeMaterialMatcher.isType(material, "SKULL_ITEM") && itemStack.getDurability() == LEGACY_PLAYER_HEAD_DATA;
      }
   }

   public static boolean isSpawnEgg(Material material) {
      return ItemRuntimeSupport.current().supportsFlattening()
         ? material != null && material.name().endsWith("SPAWN_EGG")
         : RuntimeMaterialMatcher.isType(material, "MONSTER_EGG");
   }

   private static boolean matchesByVersion(Material material, String modernName, String legacyName) {
      return ItemRuntimeSupport.current().supportsFlattening()
         ? RuntimeMaterialMatcher.isType(material, modernName)
         : RuntimeMaterialMatcher.isType(material, legacyName);
   }
}


