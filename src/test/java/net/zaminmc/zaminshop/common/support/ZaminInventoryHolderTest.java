package net.zaminmc.zaminshop.common.support;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.Test;

class ZaminInventoryHolderTest {
   @Test
   void acceptsOnlyTheBoundViewerAndSession() {
      ZaminInventoryHolder holder = new ZaminInventoryHolder(mock(Inventory.class), "Shop");
      UUID viewer = UUID.randomUUID();

      assertFalse(holder.matchesSession(viewer, "session-a"));

      holder.bindSession(viewer, "session-a");

      assertTrue(holder.matchesSession(viewer, "session-a"));
      assertFalse(holder.matchesSession(UUID.randomUUID(), "session-a"));
      assertFalse(holder.matchesSession(viewer, "session-b"));
   }
}
