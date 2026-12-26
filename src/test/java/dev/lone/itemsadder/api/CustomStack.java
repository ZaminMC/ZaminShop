package dev.lone.itemsadder.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the ItemsAdder API. Resolved ONLY through the child-first
 * fake provider class loader in tests; the copy on the test classpath is a different
 * instance of the class whose statics stay untouched.
 */
public class CustomStack {
   /** Counts every successful static lookup in THIS loader's copy of the class. */
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String id, Material material) {
      ITEMS.put(id, material);
   }

   private final String id;

   private CustomStack(String id) {
      this.id = id;
   }

   public static CustomStack getInstance(String id) {
      if (!ITEMS.containsKey(id)) {
         return null;
      }
      RESOLUTIONS.merge(id, 1, Integer::sum);
      return new CustomStack(id);
   }

   public static CustomStack byItemStack(ItemStack itemStack) {
      if (itemStack == null) {
         return null;
      }
      for (Map.Entry<String, Material> entry : ITEMS.entrySet()) {
         if (entry.getValue() == itemStack.getType()) {
            return new CustomStack(entry.getKey());
         }
      }
      return null;
   }

   public ItemStack getItemStack() {
      return new ItemStack(ITEMS.get(this.id), 1);
   }

   public String getId() {
      return this.id;
   }
}
