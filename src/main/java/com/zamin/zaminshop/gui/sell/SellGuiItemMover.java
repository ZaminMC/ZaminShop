package com.zamin.zaminshop.gui.sell;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

final class SellGuiItemMover {
   private SellGuiItemMover() {
   }

   static int addToSellSlots(Inventory inventory, SellGuiSession session, ItemStack item) {
      if (inventory == null || session == null || item == null || item.getType() == Material.AIR || item.getAmount() <= 0) {
         return item == null ? 0 : item.getAmount();
      }

      int remaining = item.getAmount();
      for(int slot : session.getSellSlots()) {
         if (remaining <= 0) {
            break;
         }

         ItemStack existing = inventory.getItem(slot);
         int maxStack = Math.min(item.getMaxStackSize(), 64);
         if (existing == null || existing.getType() == Material.AIR) {
            int moved = Math.min(remaining, maxStack);
            ItemStack placed = item.clone();
            placed.setAmount(moved);
            inventory.setItem(slot, placed);
            remaining -= moved;
         } else if (existing.isSimilar(item) && existing.getAmount() < maxStack) {
            int moved = Math.min(remaining, maxStack - existing.getAmount());
            existing.setAmount(existing.getAmount() + moved);
            remaining -= moved;
         }
      }

      return remaining;
   }
}
