package net.zaminmc.zaminshop.gui.sell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class SellGuiConfigTest {
   @Test
   void parsesSlotRangesAndIgnoresInvalidValues() {
      Set<Integer> slots = SellGuiConfig.parseSlots(Arrays.asList("10-12", "15", 99, "bad", "-1"), 54);

      assertEquals(4, slots.size());
      assertTrue(slots.contains(10));
      assertTrue(slots.contains(11));
      assertTrue(slots.contains(12));
      assertTrue(slots.contains(15));
      assertFalse(slots.contains(99));
   }

   @Test
   void parsesReversedSlotRangesSafely() {
      Set<Integer> slots = SellGuiConfig.parseSlots(Arrays.asList("12-10"), 54);

      assertEquals(3, slots.size());
      assertTrue(slots.contains(10));
      assertTrue(slots.contains(11));
      assertTrue(slots.contains(12));
   }

   @Test
   void customItemsCanUseSlotAndSlots() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("item.slot", "47-48");
      config.set("item.slots", Arrays.asList(50, "52-53"));

      Set<Integer> slots = SellGuiConfig.parseItemSlots(config.getConfigurationSection("item"), 54);

      assertEquals(5, slots.size());
      assertTrue(slots.contains(47));
      assertTrue(slots.contains(48));
      assertTrue(slots.contains(50));
      assertTrue(slots.contains(52));
      assertTrue(slots.contains(53));
   }

   @Test
   void resolvesHyphenAndCamelCaseBehaviorKeys() throws Exception {
      YamlConfiguration config = new YamlConfiguration();
      config.loadFromString(
         "sellGui:\n"
            + "  allowShiftClick: false\n"
            + "  allow-drag-into-sell-slots: false\n"
      );

      ConfigurationSection section = config.getConfigurationSection("sellGui");

      java.lang.reflect.Method getBoolean = SellGuiConfig.class.getDeclaredMethod("getBoolean", ConfigurationSection.class, String.class, boolean.class);
      getBoolean.setAccessible(true);

      boolean allowShiftClick = (Boolean) getBoolean.invoke(null, section, "allow-shift-click", true);
      boolean allowDrag = (Boolean) getBoolean.invoke(null, section, "allow-drag-into-sell-slots", true);

      assertFalse(allowShiftClick);
      assertFalse(allowDrag);
   }
}
