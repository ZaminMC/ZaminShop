package com.zamin.zaminshop.util;

import java.lang.reflect.Method;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

/**
 * Bridges InventoryView access across Bukkit/Paper versions where the runtime
 * changed InventoryView from a class to an interface.
 */
public final class InventoryViewAccess {
   private InventoryViewAccess() {
   }

   public static Inventory getTopInventory(Player player) {
      return player == null ? null : getTopInventoryFromView(player.getOpenInventory());
   }

   public static Inventory getTopInventory(InventoryClickEvent event) {
      return event == null ? null : getTopInventoryFromView(event.getView());
   }

   public static Inventory getTopInventory(InventoryDragEvent event) {
      return event == null ? null : getTopInventoryFromView(event.getView());
   }

   public static Inventory getTopInventoryFromView(Object inventoryView) {
      if (inventoryView == null) {
         return null;
      }

      try {
         Method method = inventoryView.getClass().getMethod("getTopInventory");
         Object result = method.invoke(inventoryView);
         return result instanceof Inventory ? (Inventory)result : null;
      } catch (ReflectiveOperationException | RuntimeException exception) {
         return null;
      }
   }
}
