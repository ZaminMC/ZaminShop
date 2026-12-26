package net.zaminmc.zaminshop.util;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.hook.item.ItemProvider;
import net.zaminmc.zaminshop.platform.item.ItemRuntimeSupport;
import net.zaminmc.zaminshop.platform.item.RuntimeMaterialMatcher;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.meta.SkullMeta;
import de.tr7zw.changeme.nbtapi.NBTItem;

public final class ItemComparisonService {
   /**
    * Memoized reflective lookups for the meta accessors used on the comparison
    * hot path. {@code ItemMeta} is a fixed platform class, so each lookup is
    * resolved once per JVM; {@code null} memoizes "not present on this API" so
    * legacy servers never re-probe per comparison. Without this, every stack
    * merge/sell match ran {@code Class.getMethod} discovery per click.
    */
   private static final Method DIRECT_IS_UNBREAKABLE_METHOD = findNoArgumentMethod(ItemMeta.class, "isUnbreakable");
   private static final Method SPIGOT_METHOD = findNoArgumentMethod(ItemMeta.class, "spigot");
   private static final Map<Class<?>, Optional<Method>> SPIGOT_IS_UNBREAKABLE_METHODS = new ConcurrentHashMap<Class<?>, Optional<Method>>();
   private static final Method HAS_CUSTOM_MODEL_DATA_METHOD = findNoArgumentMethod(ItemMeta.class, "hasCustomModelData");
   private static final Method GET_CUSTOM_MODEL_DATA_METHOD = findNoArgumentMethod(ItemMeta.class, "getCustomModelData");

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
      return compareInternal(firstItem, secondItem, compareMeta, compareModel, compareDamage, compareNbt, compareRepairCost, comparePotion);
   }

   public static boolean compareForStacking(ItemStack firstItem, ItemStack secondItem) {
      return compareInternal(firstItem, secondItem, true, true, true, true, true, true);
   }

   private static boolean compareInternal(ItemStack firstItem, ItemStack secondItem, boolean compareMeta, boolean compareModel, boolean compareDamage, boolean compareNbt, boolean compareRepairCost, boolean comparePotion) {
      if (firstItem == null || secondItem == null) {
         return false;
      }
      if (firstItem.getType() != secondItem.getType()) {
         return false;
      }
      if (compareDamage && firstItem.getDurability() != secondItem.getDurability()) {
         return false;
      }
      if (!compareMeta && firstItem.hasItemMeta() != secondItem.hasItemMeta()) {
         return false;
      }
      if (compareMeta && !compareItemMeta(firstItem.getItemMeta(), secondItem.getItemMeta(), compareRepairCost)) {
         return false;
      }
      if (isInventoryBearingItem(firstItem) && !compareItemMeta(firstItem.getItemMeta(), secondItem.getItemMeta(), true)) {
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
      if (compareModel && ItemRuntimeSupport.current().supportsCustomModelData() && !compareCustomModelData(firstItem, secondItem)) {
         return false;
      }
      if (compareNbt && !new NBTItem(firstItem).equals(new NBTItem(secondItem))) {
         return false;
      }

      return compareCustomItemProvider(firstItem, secondItem);
   }

   private static boolean compareSpawnerEntity(ItemStack firstItem, ItemStack secondItem) {
      if (!ItemMetadataService.isSpawner(firstItem) || !ItemMetadataService.isSpawner(secondItem)) {
         return true;
      }

      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin == null) {
         return true;
      }

      return plugin.getSpawnerManager().getEntityType(firstItem)
            == plugin.getSpawnerManager().getEntityType(secondItem);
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
      Integer firstModelData = getCustomModelData(firstItem);
      Integer secondModelData = getCustomModelData(secondItem);
      boolean firstHasModel = firstModelData != null;
      boolean secondHasModel = secondModelData != null;
      if (!firstHasModel && !secondHasModel) {
         return true;
      }
      return firstHasModel && secondHasModel && firstModelData.equals(secondModelData);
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

      if (DIRECT_IS_UNBREAKABLE_METHOD != null) {
         return (Boolean) DIRECT_IS_UNBREAKABLE_METHOD.invoke(itemStack.getItemMeta());
      }

      // Legacy fallback: the API predates ItemMeta#isUnbreakable.
      if (SPIGOT_METHOD == null) {
         return false;
      }

      Object spigotMeta = SPIGOT_METHOD.invoke(itemStack.getItemMeta());
      if (spigotMeta == null) {
         return false;
      }

      Method isUnbreakableMethod = SPIGOT_IS_UNBREAKABLE_METHODS
         .computeIfAbsent(spigotMeta.getClass(), ItemComparisonService::findSpigotIsUnbreakableMethodOrNull)
         .orElse(null);
      if (isUnbreakableMethod == null) {
         return false;
      }

      return (Boolean) isUnbreakableMethod.invoke(spigotMeta);
   }

   private static Optional<Method> findSpigotIsUnbreakableMethodOrNull(Class<?> spigotMetaClass) {
      try {
         Method method = spigotMetaClass.getDeclaredMethod("isUnbreakable");
         method.setAccessible(true);
         return Optional.of(method);
      } catch (NoSuchMethodException ignored) {
         return Optional.empty();
      }
   }

   private static Method findNoArgumentMethod(Class<?> declaringClass, String methodName) {
      try {
         return declaringClass.getMethod(methodName);
      } catch (NoSuchMethodException ignored) {
         return null;
      }
   }

   private static boolean isPotion(ItemStack itemStack) {
      return ItemRuntimeSupport.current().supportsPotionMeta()
            && RuntimeMaterialMatcher.isType(itemStack, "POTION", "LINGERING_POTION", "SPLASH_POTION");
   }

   private static Integer getCustomModelData(ItemStack itemStack) {
      if (itemStack == null || !itemStack.hasItemMeta()) {
         return null;
      }

      if (HAS_CUSTOM_MODEL_DATA_METHOD == null || GET_CUSTOM_MODEL_DATA_METHOD == null) {
         return null;
      }

      try {
         if (!(Boolean)HAS_CUSTOM_MODEL_DATA_METHOD.invoke(itemStack.getItemMeta())) {
            return null;
         }

         Object modelData = GET_CUSTOM_MODEL_DATA_METHOD.invoke(itemStack.getItemMeta());
         return modelData instanceof Integer ? (Integer)modelData : null;
      } catch (ReflectiveOperationException ignored) {
         return null;
      }
   }

   private static boolean compareCustomItemProvider(ItemStack firstItem, ItemStack secondItem) {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin == null) {
         return true;
      }

      ItemProvider firstProvider = plugin.getItemManager().getCustomItemProvider(firstItem);
      ItemProvider secondProvider = plugin.getItemManager().getCustomItemProvider(secondItem);
      if (firstProvider == null && secondProvider == null) {
         return true;
      }
      if (firstProvider == null || secondProvider == null || !firstProvider.equals(secondProvider)) {
         return false;
      }

      try {
         return firstProvider.compare(firstItem, secondItem);
      } catch (RuntimeException | LinkageError exception) {
         return false;
      }
   }

   private static boolean isInventoryBearingItem(ItemStack itemStack) {
      if (itemStack == null || !itemStack.hasItemMeta()) {
         return false;
      }

      ItemMeta meta = itemStack.getItemMeta();
      if (meta == null) {
         return false;
      }
      if (meta instanceof BlockStateMeta) {
         return true;
      }

      String simpleName = meta.getClass().getSimpleName();
      return simpleName.contains("BlockStateMeta") || simpleName.contains("BundleMeta");
   }
}
