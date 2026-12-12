package com.willfp.ecoitems.items;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.inventory.ItemStack;

/** Test fixture: the EcoItemFinder Kotlin object with the reverse {@code find} lookup. */
public class EcoItemFinder {
   public static final EcoItemFinder INSTANCE = new EcoItemFinder();

   public List<EcoItem> find(ItemStack itemStack) {
      List<EcoItem> found = new ArrayList<>();
      if (itemStack != null) {
         for (String id : EcoItems.ITEMS.keySet()) {
            if (EcoItems.ITEMS.get(id) == itemStack.getType()) {
               found.add(new EcoItem(id));
            }
         }
      }
      return found;
   }
}
