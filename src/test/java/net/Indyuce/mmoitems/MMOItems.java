package net.Indyuce.mmoitems;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the MMOItems API (see CustomStack fixture for the loader
 * rationale). Mirrors the entry points the reflective hook probes: static {@code plugin}
 * field, {@code getTypes()}, a type registry with {@code get(String)}, instance
 * {@code getItem(Type, String)} on the plugin object, and static reverse lookups.
 */
public class MMOItems {
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String type, String id, Material material) {
      ITEMS.put(type + ":" + id, material);
   }

   public static Object plugin = new MMOItemsPlugin();

   public MMOItemsPlugin.MMOItemsTypes getTypes() {
      return new MMOItemsPlugin.MMOItemsTypes();
   }

   public ItemStack getItem(MMOItemsPlugin.Type type, String id) {
      Material material = ITEMS.get(type.getName() + ":" + id);
      if (material == null) {
         return null;
      }
      RESOLUTIONS.merge(type.getName() + ":" + id, 1, Integer::sum);
      return new ItemStack(material, 1);
   }

   public static String getTypeName(ItemStack itemStack) {
      return reverseLookup(itemStack)[0];
   }

   public static String getID(ItemStack itemStack) {
      return reverseLookup(itemStack)[1];
   }

   private static String[] reverseLookup(ItemStack itemStack) {
      if (itemStack == null) {
         return new String[]{null, null};
      }
      for (Map.Entry<String, Material> entry : ITEMS.entrySet()) {
         if (entry.getValue() == itemStack.getType()) {
            return entry.getKey().split(":", 2);
         }
      }
      return new String[]{null, null};
   }
}
