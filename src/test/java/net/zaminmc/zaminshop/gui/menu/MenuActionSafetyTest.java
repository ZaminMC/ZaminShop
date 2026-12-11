package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import org.junit.jupiter.api.Test;

class MenuActionSafetyTest {
   @Test
   void malformedActionsFailClosed() {
      assertEquals(ZActionType.UNKNOWN, ZMenuActionParser.parse("broken-action").getType());
      assertEquals(ZActionType.UNKNOWN, ZMenuActionParser.parse("[not_real] hi").getType());
   }

   @Test
   void supportedActionsParseCleanly() {
      assertEquals(ZActionType.BUY, ZMenuActionParser.parse("[buy] 64").getType());
      assertEquals(ZActionType.OPEN, ZMenuActionParser.parse("[open] favorites").getType());
      assertEquals(ZActionType.SELL_ALL, ZMenuActionParser.parse("[sell_all]").getType());
   }
}
