package com.zamin.zaminshop.util;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.hook.item.ItemProvider;
import com.zamin.zaminshop.platform.item.ItemRuntimeSupport;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.meta.SkullMeta;
import de.tr7zw.changeme.nbtapi.NBTItem;

public final class ItemComparisonService {
   private static final ItemRuntimeSupport ITEM_RUNTIME = ItemRuntimeSupport.current();

   private ItemComparisonService() {
   }

   public static boolean compare(ItemStack firstItem, ItemStack secondItem, boolean compareMeta, boolean compareModel, boolean compareDamage, boolean compareNbt) {
      return compare(firstItem, secondItem, compareMeta, compareModel, compareDamage, compareNbt, true, true);
   }

   public static boolean compare(ItemStack firstItem, ItemStack secondItem, boolean compareMeta, boolean compareModel, boolean compareDamage, boolean compareNbt, boolean comparePotion) {
      return compare(firstItem, secondItem, compareMeta, compareModel, compareDamage, compareNbt, true, comparePotion);
   }

   public static boolean compare(ItemStack firstItem, ItemStack secondItem, boolean compareMeta, boolean compareModel, boolean compareDamage, boolean compareNbt, boolean compareRepairCost, boolean comparePotion) {
      if (firstItem == null || secondItem == null) {
         return false;
      }
      if (firstItem.getType() != secondItem.getType()) {
         return false;
      }
      if (compareDamage && firstItem.getDurability() != secondItem.getDurability()) {
         return false;
      }
      if (compareMeta && !compareItemMeta(firstItem.getItemMeta(), secondItem.getItemMeta(), compareRepairCost)) {
         return false;
      }
      if (!compareUnbreakable(firstItem, secondItem)) {
         return false;
      }
      if (!compareSpawnerEntity(firstItem, secondItem)) {
         return false;
      }
      if (!comparePlayerHead(firstItem, secondItem)) {
         return false;
      }
      if (comparePotion && isPotion(firstItem) && !firstItem.getItemMeta().equals(secondItem.getItemMeta())) {
         return false;
      }
      if (compareModel && ITEM_RUNTIME.supportsCustomModelData() && !compareCustomModelData(firstItem, secondItem)) {
         return false;
      }
      if (compareNbt && !(new NBTItem(firstItem)).equals(new NBTItem(secondItem))) {
         return false;
      }

      return compareCustomItemProvider(firstItem, secondItem);
   }

   private static boolean compareSpawnerEntity(ItemStack firstItem, ItemStack secondItem) {
      if (!ItemMetadataService.isSpawner(firstItem) || !ItemMetadataService.isSpawner(secondItem)) {
         return true;
      }
      return ZaminShopPlugin.getInstance().getSpawnerManager().getEntityType(firstItem)
            == ZaminShopPlugin.getInstance().getSpawnerManager().getEntityType(secondItem);
   }

   private static boolean comparePlayerHead(ItemStack firstItem, ItemStack secondItem) {
      if (!ItemMetadataService.isPlayerHead(firstItem)) {
         return true;
      }
      if (!firstItem.hasItemMeta() || !secondItem.hasItemMeta() || !compareBase64Skins(firstItem, secondItem)) {
         return false;
      }

      SkullMeta firstMeta = (SkullMeta) firstItem.getItemMeta();
      SkullMeta secondMeta = (SkullMeta) secondItem.getItemMeta();
      boolean bothOwnersSet = firstMeta.getOwner() != null && secondMeta.getOwner() != null;
      return !bothOwnersSet || firstMeta.getOwner().equalsIgnoreCase(secondMeta.getOwner());
   }

   private static boolean compareBase64Skins(ItemStack firstItem, ItemStack secondItem) {
      String firstSkin = NmsUtils.getHeadSkin(firstItem);
      String secondSkin = NmsUtils.getHeadSkin(secondItem);
      return firstSkin == null ? secondSkin == null : firstSkin.equals(secondSkin);
   }

   private static boolean compareCustomModelData(ItemStack firstItem, ItemStack secondItem) {
      boolean firstHasModel = firstItem.hasItemMeta() && firstItem.getItemMeta().hasCustomModelData();
      boolean secondHasModel = secondItem.hasItemMeta() && secondItem.getItemMeta().hasCustomModelData();
      if (!firstHasModel && !secondHasModel) {
         return true;
      }
      return firstHasModel && secondHasModel
            && firstItem.getItemMeta().getCustomModelData() == secondItem.getItemMeta().getCustomModelData();
   }

   private static boolean compareItemMeta(ItemMeta firstMeta, ItemMeta secondMeta, boolean compareRepairCost) {
      if (firstMeta == null || secondMeta == null) {
         return firstMeta == secondMeta;
      }

      ItemMeta firstCopy = firstMeta.clone();
      ItemMeta secondCopy = secondMeta.clone();
      if (!compareRepairCost && firstCopy instanceof Repairable && secondCopy instanceof Repairable) {
         ((Repairable) firstCopy).setRepairCost(0);
         ((Repairable) secondCopy).setRepairCost(0);
      }

      return firstCopy.equals(secondCopy);
   }

   private static boolean compareUnbreakable(ItemStack firstItem, ItemStack secondItem) {
      if (ITEM_RUNTIME.supportsUnbreakableApi()) {
         boolean firstUnbreakable = firstItem.hasItemMeta() && firstItem.getItemMeta().isUnbreakable();
         boolean secondUnbreakable = secondItem.hasItemMeta() && secondItem.getItemMeta().isUnbreakable();
         return firstUnbreakable == secondUnbreakable;
      }

      try {
         return isLegacyUnbreakable(firstItem) == isLegacyUnbreakable(secondItem);
      } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException ignored) {
         return true;
      }
   }

   private static boolean isLegacyUnbreakable(ItemStack itemStack) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
      if (!itemStack.hasItemMeta()) {
         return false;
      }

      Method spigotMethod = ItemMeta.class.getDeclaredMethod("spigot");
      spigotMethod.setAccessible(true);
      Object spigotMeta = spigotMethod.invoke(itemStack.getItemMeta());
      Method isUnbreakableMethod = spigotMeta.getClass().getDeclaredMethod("isUnbreakable");
      isUnbreakableMethod.setAccessible(true);
      return (Boolean) isUnbreakableMethod.invoke(spigotMeta);
   }

   private static boolean isPotion(ItemStack itemStack) {
      return ITEM_RUNTIME.supportsPotionMeta()
            && (itemStack.getType() == Material.POTION
            || itemStack.getType() == Material.LINGERING_POTION
            || itemStack.getType() == Material.SPLASH_POTION);
   }

   private static boolean compareCustomItemProvider(ItemStack firstItem, ItemStack secondItem) {
      ItemProvider firstProvider = ZaminShopPlugin.getInstance().getItemManager().getCustomItemProvider(firstItem);
      ItemProvider secondProvider = ZaminShopPlugin.getInstance().getItemManager().getCustomItemProvider(secondItem);
      if (firstProvider == null || secondProvider == null) {
         return true;
      }
      return firstProvider.equals(secondProvider) && firstProvider.compare(firstItem, secondItem);
   }
}
