package com.willfp.ecoitems.items;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the EcoItems API (see CustomStack fixture for the loader
 * rationale). Kotlin objects are represented as classes with public static INSTANCE fields.
 */
public class EcoItems {
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String id, Material material) {
      ITEMS.put(id, material);
   }

   public static final EcoItems INSTANCE = new EcoItems();

   public EcoItem getByID(String id) {
      if (!ITEMS.containsKey(id)) {
         return null;
      }
      RESOLUTIONS.merge(id, 1, Integer::sum);
      return new EcoItem(id);
   }
}
