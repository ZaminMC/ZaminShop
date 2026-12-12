package com.willfp.ecoitems.items;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Test fixture: a single EcoItem carrying its id; the stack comes from the shared registry. */
public class EcoItem {
   private final String id;

   public EcoItem(String id) {
      this.id = id;
   }

   public ItemStack getItemStack() {
      Material material = EcoItems.ITEMS.get(this.id);
      return material == null ? new ItemStack(Material.STONE) : new ItemStack(material, 1);
   }

   public String getID() {
      return this.id;
   }
}
