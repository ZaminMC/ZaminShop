package net.zaminmc.zaminshop.platform.item;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Keeps version-sensitive material checks out of the feature code.
 * The rest of the plugin can ask for semantic material families without
 * hard-linking modern enum constants into the compiled bytecode.
 */
public final class RuntimeMaterialMatcher {
   private RuntimeMaterialMatcher() {
   }

   public static boolean isType(ItemStack itemStack, String... materialNames) {
      return itemStack != null && isType(itemStack.getType(), materialNames);
   }

   public static boolean isType(Material material, String... materialNames) {
      if (material == null || materialNames == null) {
         return false;
      }

      for(String materialName : materialNames) {
         Material candidate = resolve(materialName);
         if (candidate != null && candidate == material) {
            return true;
         }
      }

      return false;
   }

   public static Material resolve(String materialName) {
      if (materialName == null || materialName.trim().isEmpty()) {
         return null;
      }

      Material material = Material.getMaterial(materialName);
      if (material != null) {
         return material;
      }

      return Material.getMaterial("LEGACY_" + materialName);
   }
}
