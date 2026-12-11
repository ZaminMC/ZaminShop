package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import org.junit.jupiter.api.Test;

class ShopTransactionRollbackTest {
   @Test
   void transactionBoundActionsRemainTypedAndNonRaw() {
      assertEquals(ZActionType.BUY, ZMenuActionParser.parse("[buy] 1").getType());
      assertEquals(ZActionType.SELL, ZMenuActionParser.parse("[sell] 1").getType());
      assertEquals(ZActionType.SELL_ALL, ZMenuActionParser.parse("[sell_all]").getType());
   }
}
