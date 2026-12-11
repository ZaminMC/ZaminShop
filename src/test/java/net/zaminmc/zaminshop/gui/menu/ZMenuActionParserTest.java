package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ZMenuActionParserTest {
   @Test
   void parsesBracketActionAndArgument() {
      ZAction action = ZMenuActionParser.parse("[sound] ENTITY_EXPERIENCE_ORB_PICKUP 1 1.2");

      assertEquals(ZActionType.SOUND, action.getType());
      assertEquals("ENTITY_EXPERIENCE_ORB_PICKUP 1 1.2", action.getArgument());
   }

   @Test
   void unknownStringsRemainUnknown() {
      ZAction action = ZMenuActionParser.parse("not-an-action");

      assertEquals(ZActionType.UNKNOWN, action.getType());
      assertEquals("not-an-action", action.getArgument());
   }

   @Test
   void openGuiMenuAliasMapsToOpen() {
      ZAction action = ZMenuActionParser.parse("[openguimenu] player/favorites");

      assertEquals(ZActionType.OPEN, action.getType());
      assertEquals("player/favorites", action.getArgument());
   }

   @Test
   void openShopMenuAliasMapsToShopMenuAction() {
      ZAction action = ZMenuActionParser.parse("[openshopmenu] survival_shop");

      assertEquals(ZActionType.OPEN_SHOP_MENU, action.getType());
      assertEquals("survival_shop", action.getArgument());
   }

   @Test
   void openShopCategoryAliasMapsToShopCategoryAction() {
      ZAction action = ZMenuActionParser.parse("[openshopcategory] survival_shop building_blocks");

      assertEquals(ZActionType.OPEN_SHOP_CATEGORY, action.getType());
      assertEquals("survival_shop building_blocks", action.getArgument());
   }

   @Test
   void parsesSearchAction() {
      ZAction action = ZMenuActionParser.parse("[search] chat");

      assertEquals(ZActionType.SEARCH, action.getType());
      assertEquals("chat", action.getArgument());
   }

   @Test
   void parsesChangeAmountAction() {
      ZAction action = ZMenuActionParser.parse("[change_amount] sign");

      assertEquals(ZActionType.CHANGE_AMOUNT, action.getType());
      assertEquals("sign", action.getArgument());
   }

   @Test
   void parsesAmountConfirmAction() {
      ZAction action = ZMenuActionParser.parse("[amount_confirm]");

      assertEquals(ZActionType.AMOUNT_CONFIRM, action.getType());
      assertEquals("", action.getArgument());
   }

   @Test
   void parsesBulkBuyAlias() {
      ZAction action = ZMenuActionParser.parse("[bulk_buy] 4");

      assertEquals(ZActionType.BUY_STACKS, action.getType());
      assertEquals("4", action.getArgument());
   }

   @Test
   void parsesBackOnCloseAction() {
      ZAction action = ZMenuActionParser.parse("[BACK_ON_CLOSE]");

      assertEquals(ZActionType.BACK_ON_CLOSE, action.getType());
      assertEquals("", action.getArgument());
   }
}
