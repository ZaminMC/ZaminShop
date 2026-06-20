package com.zamin.zaminshop.gui.sell;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;

class SellGuiSessionTest {

   @Test
   void matchesExactOwnerInventoryAndSession() {
      UUID playerId = UUID.randomUUID();
      UUID sessionId = UUID.randomUUID();
      Inventory inventory = mockInventory(playerId, sessionId);
      SellGuiSession session = new SellGuiSession(playerId, sessionId, inventory, Collections.singleton(0), "", "");

      assertTrue(session.matches(playerId, inventory));
   }

   @Test
   void rejectsDifferentInventoryInstance() {
      UUID playerId = UUID.randomUUID();
      UUID sessionId = UUID.randomUUID();
      Inventory inventory = mockInventory(playerId, sessionId);
      Inventory otherInventory = mockInventory(playerId, sessionId);
      SellGuiSession session = new SellGuiSession(playerId, sessionId, inventory, Collections.singleton(0), "", "");

      assertFalse(session.matches(playerId, otherInventory));
   }

   @Test
   void rejectsDifferentPlayer() {
      UUID playerId = UUID.randomUUID();
      UUID sessionId = UUID.randomUUID();
      Inventory inventory = mockInventory(playerId, sessionId);
      SellGuiSession session = new SellGuiSession(playerId, sessionId, inventory, Collections.singleton(0), "", "");

      assertFalse(session.matches(UUID.randomUUID(), inventory));
   }

   private static Inventory mockInventory(UUID playerId, UUID sessionId) {
      Inventory inventory = mock(Inventory.class);
      when(inventory.getHolder()).thenReturn(new SellGuiHolder(playerId, sessionId));
      return inventory;
   }
}
