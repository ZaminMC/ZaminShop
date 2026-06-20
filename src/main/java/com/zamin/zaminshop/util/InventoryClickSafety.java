package com.zamin.zaminshop.util;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class InventoryClickSafety {
   private InventoryClickSafety() {
   }

   public static boolean isBlockedClickType(ClickType clickType) {
      return clickType == ClickType.DOUBLE_CLICK
            || clickType == ClickType.NUMBER_KEY
            || clickType == ClickType.CREATIVE
            || clickType == ClickType.UNKNOWN
            || clickType != null && "SWAP_OFFHAND".equalsIgnoreCase(clickType.name());
   }

   public static boolean isBlockedInventoryAction(InventoryAction action) {
      return action == InventoryAction.COLLECT_TO_CURSOR
            || action == InventoryAction.HOTBAR_SWAP
            || action == InventoryAction.HOTBAR_MOVE_AND_READD
            || action == InventoryAction.UNKNOWN;
   }

   public static boolean isShiftMoveFromTopInventory(InventoryClickEvent event) {
      if (event == null || event.getAction() != InventoryAction.MOVE_TO_OTHER_INVENTORY) {
         return false;
      }

      ClickType clickType = event.getClick();
      if (clickType != ClickType.SHIFT_LEFT && clickType != ClickType.SHIFT_RIGHT) {
         return false;
      }

      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      int topSize = topInventory == null ? 0 : topInventory.getSize();
      return event.getRawSlot() >= 0 && event.getRawSlot() < topSize;
   }
}
