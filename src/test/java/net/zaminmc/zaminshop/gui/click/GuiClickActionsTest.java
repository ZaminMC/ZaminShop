package net.zaminmc.zaminshop.gui.click;

import java.io.StringReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

   @Test
   void configuredKebabCaseClickTypesMapToBukkitClickTypes() {
      GuiClickActions actions = new GuiClickActions();
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "left: BUY\n" +
            "right: SELL\n" +
            "shift-right: SELL_ALL\n"));

      actions.load(yaml, false);

      assertEquals(GuiClickAction.BUY, actions.getGuiClickAction(ClickType.LEFT));
      assertEquals(GuiClickAction.SELL, actions.getGuiClickAction(ClickType.RIGHT));
      assertEquals(GuiClickAction.SELL_ALL, actions.getGuiClickAction(ClickType.SHIFT_RIGHT));
   }

   @Test
   void partialConfiguredMappingsKeepDefaultBuySellActions() {
      GuiClickActions actions = new GuiClickActions();
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "middle: Favorite\n"));

      actions.load(yaml, true);

      assertEquals(GuiClickAction.BUY, actions.getGuiClickAction(ClickType.LEFT));
      assertEquals(GuiClickAction.SELL, actions.getGuiClickAction(ClickType.RIGHT));
      assertEquals(GuiClickAction.FAVORITE, actions.getGuiClickAction(ClickType.MIDDLE));
   }

   @Test
   void supportsAdditionalShiftAndKeyboardStyleClickMappings() {
      GuiClickActions actions = new GuiClickActions();
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "shift-left: Favorite\n" +
            "drop: None\n"));

      actions.load(yaml, false);

      assertEquals(GuiClickAction.FAVORITE, actions.getGuiClickAction(ClickType.SHIFT_LEFT));
      assertEquals(GuiClickAction.NONE, actions.getGuiClickAction(ClickType.DROP));
   }
}
