package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class WeaponMechanicsItemProvider extends ItemProvider {
   private static final String API_CLASS = "me.deecaad.weaponmechanics.WeaponMechanicsAPI";

   public WeaponMechanicsItemProvider() {
      super("WeaponMechanics");
      if (!HookReflection.isClassAvailable(API_CLASS)) {
         throw new IllegalStateException("WeaponMechanics API is not available");
      }
   }

   public boolean isValidItem(ItemStack itemStack) {
      return HookReflection.invokeStatic(API_CLASS, "getWeaponTitle", new Class[]{ItemStack.class}, itemStack) != null
         || HookReflection.invokeStatic(API_CLASS, "getCurrentAmmo", new Class[]{ItemStack.class}, itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection section) {
      ConfigurationSection weaponSection = section.getConfigurationSection("weaponMechanics");
      if (weaponSection == null) {
         return null;
      }

      Object generatedItem = null;
      if (weaponSection.isString("weapon")) {
         generatedItem = HookReflection.invokeStatic(API_CLASS, "generateWeapon", new Class[]{String.class}, weaponSection.getString("weapon"));
      } else if (weaponSection.isString("ammo")) {
         generatedItem = HookReflection.invokeStatic(API_CLASS, "generateAmmo", new Class[]{String.class, Boolean.TYPE}, weaponSection.getString("ammo"), false);
      }
      return generatedItem instanceof ItemStack ? (ItemStack)generatedItem : null;
   }

   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      if (!this.isValidItem(firstItem) || !this.isValidItem(secondItem)) {
         return true;
      }

      return this.getItemStackTitle(firstItem).equals(this.getItemStackTitle(secondItem));
   }

   private String getItemStackTitle(ItemStack itemStack) {
      Object weaponTitle = HookReflection.invokeStatic(API_CLASS, "getWeaponTitle", new Class[]{ItemStack.class}, itemStack);
      if (weaponTitle instanceof String) {
         return (String)weaponTitle;
      }

      Object currentAmmo = HookReflection.invokeStatic(API_CLASS, "getCurrentAmmo", new Class[]{ItemStack.class}, itemStack);
      if (currentAmmo == null) {
         return "";
      }

      Object ammoTitle = HookReflection.invoke(currentAmmo, "getAmmoTitle");
      return ammoTitle instanceof String ? (String)ammoTitle : "";
   }
}
