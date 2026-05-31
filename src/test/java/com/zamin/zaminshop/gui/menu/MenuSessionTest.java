package com.zamin.zaminshop.gui.menu;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MenuSessionTest {
   @Test
   void fallsBackToGenericClickActionsWhenSpecificBindingIsMissing() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      Map<String, java.util.List<String>> actions = new HashMap<>();
      actions.put("click", Arrays.asList("[open] sell"));
      session.registerConfiguredClickActions(18, actions);

      assertEquals(Arrays.asList("[open] sell"), session.getConfiguredClickActions(18, "left"));
      assertEquals(Arrays.asList("[open] sell"), session.getConfiguredClickActions(18, "shift_right"));
   }

   @Test
   void returnsSpecificClickActionsBeforeFallback() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      Map<String, java.util.List<String>> actions = new HashMap<>();
      actions.put("click", Arrays.asList("[message] fallback"));
      actions.put("left", Collections.singletonList("[open] sell"));
      session.registerConfiguredClickActions(18, actions);

      assertEquals(Collections.singletonList("[open] sell"), session.getConfiguredClickActions(18, "left"));
      assertEquals(Arrays.asList("[message] fallback"), session.getConfiguredClickActions(18, "right"));
   }

   @Test
   void returnsNullWhenSlotHasNoConfiguredActions() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      assertNull(session.getConfiguredClickActions(99, "left"));
   }
}
