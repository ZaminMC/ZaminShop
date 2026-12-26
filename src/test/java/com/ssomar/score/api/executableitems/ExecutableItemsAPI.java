package com.ssomar.score.api.executableitems;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Test fixture standing in for the SCore ExecutableItems API (see CustomStack fixture for
 * the loader rationale). Mirrors the manager + executable item surface the reflective hook
 * probes, including the Optional return types.
 */
public class ExecutableItemsAPI {
   public static final Map<String, Integer> RESOLUTIONS = new ConcurrentHashMap<>();
   static final Map<String, Material> ITEMS = new ConcurrentHashMap<>();

   public static void register(String id, Material material) {
      ITEMS.put(id, material);
   }

   public static Manager getExecutableItemsManager() {
      return new Manager();
   }

   public static final class Manager {
      public Optional<ExecutableItem> getExecutableItem(String id) {
         if (!ITEMS.containsKey(id)) {
            return Optional.empty();
         }
         RESOLUTIONS.merge(id, 1, Integer::sum);
         return Optional.of(new ExecutableItem(id));
      }

      public Optional<ExecutableItem> getExecutableItem(ItemStack itemStack) {
         if (itemStack == null) {
            return Optional.empty();
         }
         for (Map.Entry<String, Material> entry : ITEMS.entrySet()) {
            if (entry.getValue() == itemStack.getType()) {
               return Optional.of(new ExecutableItem(entry.getKey()));
            }
         }
         return Optional.empty();
      }
   }

   public static final class ExecutableItem {
      private final String id;

      private ExecutableItem(String id) {
         this.id = id;
      }

      public ItemStack buildItem(int amount, Optional<?> unused) {
         return new ItemStack(ITEMS.get(this.id), amount);
      }

      public String getId() {
         return this.id;
      }
   }
}
