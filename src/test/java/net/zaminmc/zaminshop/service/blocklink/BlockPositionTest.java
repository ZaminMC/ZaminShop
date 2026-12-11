package net.zaminmc.zaminshop.service.blocklink;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BlockPositionTest {
   @Test
   void roundTripsStableWorldCoordinates() {
      BlockPosition position = new BlockPosition("world_nether", -12, 64, 230);

      assertEquals(position, BlockPosition.parse(position.serialize()));
      assertEquals("world_nether,-12,64,230", position.serialize());
   }

   @Test
   void rejectsMalformedPositions() {
      assertThrows(IllegalArgumentException.class, () -> BlockPosition.parse("world,1,2"));
      assertThrows(IllegalArgumentException.class, () -> BlockPosition.parse("world,x,2,3"));
   }
}
