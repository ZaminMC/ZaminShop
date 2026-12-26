package net.momirealms.craftengine.bukkit.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the CraftEngine API (see CustomStack fixture for the loader
 * rationale). Exposes BOTH alias ladders the reflective hook understands: byId(String) plus
 * buildBukkitItem (upstream) and byId(Key) plus buildItemStack (typed-key builds).
 */
public class CraftEngineItems {
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String namespace, String id, Material material) {
      ITEMS.put(namespace + ":" + id, material);
   }

   public static Definition byId(String id) {
      return definitionFor(id);
   }

   public static Definition byId(Key key) {
      return definitionFor(key.asString());
   }

   public static Definition byItemStack(ItemStack itemStack) {
      if (itemStack == null) {
         return null;
      }
      for (Map.Entry<String, Material> entry : ITEMS.entrySet()) {
         if (entry.getValue() == itemStack.getType()) {
            return new Definition(entry.getKey());
         }
      }
      return null;
   }

   public static String getCustomItemId(ItemStack itemStack) {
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

   private static Definition definitionFor(String id) {
      if (!ITEMS.containsKey(id)) {
         return null;
      }
      RESOLUTIONS.merge(id, 1, Integer::sum);
      return new Definition(id);
   }

   public static final class Definition {
      private final String id;

      private Definition(String id) {
         this.id = id;
      }

      public ItemStack buildBukkitItem() {
         return new ItemStack(ITEMS.get(this.id), 1);
      }

      public ItemStack buildBukkitItem(Player holder) {
         // viewer-dependent builds produce the same stack in the fixture
         return new ItemStack(ITEMS.get(this.id), 1);
      }

      public ItemStack buildItemStack() {
         return new ItemStack(ITEMS.get(this.id), 1);
      }

      public Key id() {
         String[] parts = this.id.split(":", 2);
         return Key.of(parts[0], parts[1]);
      }
   }
}
