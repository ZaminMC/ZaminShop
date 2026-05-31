package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import java.lang.reflect.Method;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerListenerTest {
   @Test
   void allowsShiftClickFromTopInventoryForShopFavoriteTogglePath() throws Exception {
      PlayerListener listener = new PlayerListener(mock(ZaminShopPlugin.class));
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
      when(event.getAction()).thenReturn(InventoryAction.MOVE_TO_OTHER_INVENTORY);
      when(event.getRawSlot()).thenReturn(5);
      when(event.getView()).thenReturn(view);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(54);

      Method method = PlayerListener.class.getDeclaredMethod("isUnsafeClick", InventoryClickEvent.class);
      method.setAccessible(true);

      assertFalse((Boolean)method.invoke(listener, event));
   }

   @Test
   void stillBlocksShiftClickMoveToOtherInventoryFromPlayerInventory() throws Exception {
      PlayerListener listener = new PlayerListener(mock(ZaminShopPlugin.class));
      InventoryClickEvent event = mock(InventoryClickEvent.class);
      InventoryView view = mock(InventoryView.class);
      org.bukkit.inventory.Inventory topInventory = mock(org.bukkit.inventory.Inventory.class);
      when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
      when(event.getAction()).thenReturn(InventoryAction.MOVE_TO_OTHER_INVENTORY);
      when(event.getRawSlot()).thenReturn(60);
      when(event.getView()).thenReturn(view);
      when(view.getTopInventory()).thenReturn(topInventory);
      when(topInventory.getSize()).thenReturn(54);

      Method method = PlayerListener.class.getDeclaredMethod("isUnsafeClick", InventoryClickEvent.class);
      method.setAccessible(true);

      assertTrue((Boolean)method.invoke(listener, event));
   }
}
