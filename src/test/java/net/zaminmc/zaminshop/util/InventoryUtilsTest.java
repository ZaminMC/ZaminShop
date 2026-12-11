package net.zaminmc.zaminshop.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class InventoryUtilsTest {

   @Test
   void compareInventoriesReturnsFalseWhenEitherInventoryIsNull() {
      Inventory inventory = mock(Inventory.class);
      assertFalse(InventoryUtils.compareInventories(inventory, null));
      assertFalse(InventoryUtils.compareInventories(null, inventory));
   }

   @Test
   void compareInventoriesAcceptsSameInventoryReference() {
      Inventory inventory = mock(Inventory.class);
      when(inventory.getContents()).thenReturn(new ItemStack[9]);
      assertTrue(InventoryUtils.compareInventories(inventory, inventory));
   }

   @Test
   void compareInventoriesRejectsDifferentInventoryShapes() {
      Inventory first = mock(Inventory.class);
      Inventory second = mock(Inventory.class);
      when(first.getType()).thenReturn(InventoryType.CHEST);
      when(second.getType()).thenReturn(InventoryType.HOPPER);
      when(first.getContents()).thenReturn(new ItemStack[27]);
      when(second.getContents()).thenReturn(new ItemStack[5]);
      assertFalse(InventoryUtils.compareInventories(first, second));
   }
}
