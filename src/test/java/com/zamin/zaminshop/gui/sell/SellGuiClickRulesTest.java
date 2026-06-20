package com.zamin.zaminshop.gui.sell;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.junit.jupiter.api.Test;

class SellGuiClickRulesTest {

   @Test
   void blocksUnsafeClickTypes() {
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      when(event.getClick()).thenReturn(ClickType.NUMBER_KEY);
      when(event.getAction()).thenReturn(InventoryAction.NOTHING);

      assertTrue(SellGuiClickRules.isBlockedClick(event));
   }

   @Test
   void blocksUnsafeInventoryActions() {
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      when(event.getClick()).thenReturn(ClickType.LEFT);
      when(event.getAction()).thenReturn(InventoryAction.HOTBAR_SWAP);

      assertTrue(SellGuiClickRules.isBlockedClick(event));
   }

   @Test
   void keepsNormalLeftClickAllowed() {
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      when(event.getClick()).thenReturn(ClickType.LEFT);
      when(event.getAction()).thenReturn(InventoryAction.PICKUP_ALL);

      assertFalse(SellGuiClickRules.isBlockedClick(event));
   }
}
