package com.zamin.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.Test;

class InventoryClickSafetyTest {

   @Test
   void blocksOffhandSwapClickType() {
      assertTrue(InventoryClickSafety.isBlockedClickType(ClickType.SWAP_OFFHAND));
   }

   @Test
   void blocksHotbarSwapAction() {
      assertTrue(InventoryClickSafety.isBlockedInventoryAction(InventoryAction.HOTBAR_SWAP));
   }

   @Test
   void detectsShiftMoveFromTopInventory() {
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
      when(event.getAction()).thenReturn(InventoryAction.MOVE_TO_OTHER_INVENTORY);
      when(event.getRawSlot()).thenReturn(5);
      when(event.getView()).thenReturn(view);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(54);

      assertTrue(InventoryClickSafety.isShiftMoveFromTopInventory(event));
   }

   @Test
   void rejectsShiftMoveFromPlayerInventory() {
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
      when(event.getAction()).thenReturn(InventoryAction.MOVE_TO_OTHER_INVENTORY);
      when(event.getRawSlot()).thenReturn(60);
      when(event.getView()).thenReturn(view);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(54);

      assertFalse(InventoryClickSafety.isShiftMoveFromTopInventory(event));
   }
}
