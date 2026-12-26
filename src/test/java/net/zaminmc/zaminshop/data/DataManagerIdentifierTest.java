package net.zaminmc.zaminshop.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DataManagerIdentifierTest {

   @Test
   void acceptsPortableSqlIdentifiers() {
      assertEquals("zamin_players_2", DataManager.requireSafeSqlIdentifier("zamin_players_2", "table"));
   }

   @Test
   void rejectsSqlSyntaxInIdentifiers() {
      assertThrows(
         IllegalArgumentException.class,
         () -> DataManager.requireSafeSqlIdentifier("players; DROP TABLE players", "table")
      );
      assertThrows(IllegalArgumentException.class, () -> DataManager.requireSafeSqlIdentifier("players-table", "table"));
   }
}
