package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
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
}
