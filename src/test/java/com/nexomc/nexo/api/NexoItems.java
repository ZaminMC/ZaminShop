package com.nexomc.nexo.api;

import com.nexomc.nexo.items.ItemBuilder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the Nexo API. Resolved ONLY through the child-first
 * fake provider class loader in tests; the copy on the test classpath is a different
 * instance of the class whose statics stay untouched.
 */
public class NexoItems {
   /** Counts every successful static lookup in THIS loader's copy of the class. */
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   /** Fixture registry; public so the fixture ItemBuilder (another subpackage) can read it. */
   public static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String id, Material material) {
      ITEMS.put(id, material);
   }

   public static ItemBuilder itemFromId(String id) {
      if (!ITEMS.containsKey(id)) {
         return null;
      }
      RESOLUTIONS.merge(id, 1, Integer::sum);
      return new ItemBuilder(id);
   }

   public static String idFromItem(ItemStack itemStack) {
      if (itemStack == null) {
         return null;
      }
      for (Map.Entry<String, Material> entry : ITEMS.entrySet()) {
         if (entry.getValue() == itemStack.getType()) {
            return entry.getKey();
         }
      }
      return null;
   }
}
