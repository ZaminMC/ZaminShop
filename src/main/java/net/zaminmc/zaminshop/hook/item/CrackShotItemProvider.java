package net.zaminmc.zaminshop.hook.item;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class CrackShotItemProvider extends ItemProvider {
   private final Object crackShot;
   private final Method generateWeapon;
   private final Method getWeaponTitle;

   public CrackShotItemProvider() {
      super("CrackShot");
      try {
         Class<?> utilityClass = Class.forName("com.shampaggon.crackshot.CSUtility");
         Constructor<?> constructor = utilityClass.getConstructor();
         this.crackShot = constructor.newInstance();
         this.generateWeapon = utilityClass.getMethod("generateWeapon", String.class);
         this.getWeaponTitle = utilityClass.getMethod("getWeaponTitle", ItemStack.class);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         throw new IllegalStateException("CrackShot API is not available", exception);
      }
   }

   @Override
   public boolean isValidItem(ItemStack itemStack) {
      return this.weaponTitle(itemStack) != null;
   }

   @Override
   public ItemStack loadItem(ConfigurationSection itemConfig) {
      String weaponId = itemConfig.getString("crackShot");
      Object generatedItem = this.invoke(this.generateWeapon, weaponId);
      return generatedItem instanceof ItemStack ? (ItemStack)generatedItem : null;
   }

   @Override
   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      String configuredWeapon = this.weaponTitle(configuredItem);
      String playerWeapon = this.weaponTitle(playerItem);
      if (configuredWeapon == null || playerWeapon == null) {
         return true;
      }

      return configuredWeapon.equals(playerWeapon);
   }

   private String weaponTitle(ItemStack itemStack) {
      Object title = itemStack == null ? null : this.invoke(this.getWeaponTitle, itemStack);
      return title instanceof String ? (String)title : null;
   }

   private Object invoke(Method method, Object argument) {
      try {
         return method.invoke(this.crackShot, argument);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }
}


