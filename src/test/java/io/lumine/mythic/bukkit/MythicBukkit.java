package io.lumine.mythic.bukkit;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the MythicBukkit API (see CustomStack fixture for the loader
 * rationale). Mirrors the entry points the reflective hook probes: static {@code inst()},
 * {@code getItemManager()} and the item manager's build/reverse-lookup members.
 */
public class MythicBukkit {
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String id, Material material) {
      ITEMS.put(id, material);
   }

   private static final MythicBukkit INSTANCE = new MythicBukkit();

   public static MythicBukkit inst() {
      return INSTANCE;
   }

   public ItemManager getItemManager() {
      return new ItemManager();
   }

   public static final class ItemManager {
      public ItemStack getItemStack(String id) {
         Material material = ITEMS.get(id);
         if (material == null) {
            return null;
         }
         RESOLUTIONS.merge(id, 1, Integer::sum);
         return new ItemStack(material, 1);
      }

      public boolean isMythicItem(ItemStack itemStack) {
         return mythicTypeFromItem(itemStack) != null;
      }

      public String getMythicTypeFromItem(ItemStack itemStack) {
         return mythicTypeFromItem(itemStack);
      }
   }

   private static String mythicTypeFromItem(ItemStack itemStack) {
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
