package net.zaminmc.zaminshop.util;

import net.zaminmc.zaminshop.platform.legacy.LegacyItemStackHandler;
import net.zaminmc.zaminshop.platform.item.RuntimeMaterialMatcher;
import java.util.ArrayList;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemMetadataService {
   private ItemMetadataService() {
   }

   public static boolean canApplyEnchantment(ItemStack itemStack, Enchantment enchantment, boolean allowLevelIncrease) {
      if (!enchantment.canEnchantItem(itemStack)) {
         return false;
      }

      for (Enchantment existingEnchantment : itemStack.getEnchantments().keySet()) {
         if ((!allowLevelIncrease || !existingEnchantment.equals(enchantment)) && enchantment.conflictsWith(existingEnchantment)) {
            return false;
         }
      }

      return true;
   }

   public static ItemStack stripItemMeta(ItemStack itemStack) {
      if (itemStack == null || !itemStack.hasItemMeta()) {
         return itemStack;
      }

      ItemMeta itemMeta = itemStack.getItemMeta();
      if (itemMeta.hasDisplayName()) {
         itemMeta.setDisplayName("");
      }
      if (itemMeta.hasLore()) {
         itemMeta.setLore(new ArrayList<>());
      }

      itemStack.setItemMeta(itemMeta);
      return itemStack;
   }

   public static boolean isSpawner(ItemStack itemStack) {
      return itemStack != null && LegacyItemStackHandler.isSpawner(itemStack.getType());
   }

   public static boolean isFirework(ItemStack itemStack) {
      return itemStack != null && LegacyItemStackHandler.isFirework(itemStack.getType());
   }

   public static boolean isFireworkStar(ItemStack itemStack) {
      return itemStack != null && LegacyItemStackHandler.isFireworkStar(itemStack.getType());
   }

   public static boolean isBanner(ItemStack itemStack) {
      return itemStack != null && LegacyItemStackHandler.isBanner(itemStack.getType());
   }

   public static boolean isPlayerHead(ItemStack itemStack) {
      return LegacyItemStackHandler.isPlayerHead(itemStack);
   }

   public static boolean isSpawnEgg(ItemStack itemStack) {
      return itemStack != null && LegacyItemStackHandler.isSpawnEgg(itemStack.getType());
   }

   public static boolean isShield(ItemStack itemStack) {
      return RuntimeMaterialMatcher.isType(itemStack, "SHIELD");
   }

   public static boolean isGoatHorn(ItemStack itemStack) {
      return RuntimeMaterialMatcher.isType(itemStack, "GOAT_HORN");
   }

   public static boolean isArmorPiece(ItemStack itemStack) {
      if (itemStack == null || !itemStack.hasItemMeta()) {
         return false;
      }

      try {
         Class<?> armorMetaClass = Class.forName("org.bukkit.inventory.meta.ArmorMeta");
         return armorMetaClass.isInstance(itemStack.getItemMeta());
      } catch (ClassNotFoundException ignored) {
         return false;
      }
   }
}
