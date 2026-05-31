package com.zamin.zaminshop.gui.click;

import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiClickActionsTest {
   @Test
   void defaultMappingsDoNotBindMiddleClickAnymore() {
      GuiClickActions actions = new GuiClickActions();
      actions.load(null, true);

      assertTrue(actions.hasClickType(ClickType.LEFT));
      assertTrue(actions.hasClickType(ClickType.RIGHT));
      assertFalse(actions.hasClickType(ClickType.MIDDLE));
   }
}
