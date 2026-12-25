package io.th0rgal.oraxen.items;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the Oraxen ItemBuilder. Resolved ONLY through the
 * child-first fake provider class loader in tests; the copy on the test classpath is a
 * different instance of the class whose statics stay untouched.
 */
public class ItemBuilder {
   private final String id;

   public ItemBuilder(String id) {
      this.id = id;
   }

   public ItemStack build() {
      Material material = io.th0rgal.oraxen.api.OraxenItems.ITEMS.get(this.id);
      return material == null ? null : new ItemStack(material, 1);
   }
}
