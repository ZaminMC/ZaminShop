package com.zamin.zaminshop.gui.sell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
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
   void validationViewReadsMessagesFromGuiSettingsBehavior() {
      YamlConfiguration sellGui = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Sell'\n" +
            "size: 54\n" +
            "items:\n" +
            "  sell-area:\n" +
            "    type: SELL_SLOT\n" +
            "    slots:\n" +
            "      - '11-17'\n"));
      YamlConfiguration guiSettings = YamlConfiguration.loadConfiguration(new StringReader(
         "sellGui:\n" +
            "  messages:\n" +
            "    invalidItem: '&cBad item'\n" +
            "    sold: '&aSold'\n" +
            "    noItemsSold: '&cNone'\n" +
            "    inventoryFullReturned: '&eReturned'\n"));
      ZMenuDefinition definition = new ZMenuLoader().load("sell", sellGui);

      SellGuiConfig.ValidationView view = SellGuiConfig.createValidationView(sellGui, guiSettings.getConfigurationSection("sellGui"), definition);

      assertTrue(view.hasMessage("invalidItem"));
      assertTrue(view.hasMessage("sold"));
      assertEquals(7, view.getSellSlots().size());
   }

   @Test
   void validationViewFallsBackToLegacyLayoutWithoutMenuDefinition() {
      YamlConfiguration sellGui = YamlConfiguration.loadConfiguration(new StringReader(
         "rows: 6\n" +
            "sellSlots:\n" +
            "  - '11-17'\n" +
            "filler:\n" +
            "  slots:\n" +
            "    - '0-8'\n" +
            "customItems:\n" +
            "  info:\n" +
            "    slot: 49\n"));

      SellGuiConfig.ValidationView view = SellGuiConfig.createValidationView(sellGui, null, null);

      assertEquals(6, view.getRows());
      assertEquals(7, view.getSellSlots().size());
      assertEquals(2, view.getUtilitySlots().size());
      assertTrue(view.getUtilitySlots().containsKey("filler"));
      assertTrue(view.getUtilitySlots().containsKey("customItems.info"));
   }

   @Test
   void bundledSellGuiValidationViewMatchesCurrentResources() {
      YamlConfiguration sellGui = this.loadBundledYaml("guis/sell.yml");
      YamlConfiguration guiSettings = this.loadBundledYaml("guis/gui-settings.yml");
      ZMenuDefinition definition = new ZMenuLoader().load("sell", sellGui);

      SellGuiConfig.ValidationView view = SellGuiConfig.createValidationView(sellGui, guiSettings.getConfigurationSection("sellGui"), definition);

      assertNotNull(definition);
      assertEquals(54, view.getSize());
      assertEquals(28, view.getSellSlots().size());
      assertTrue(view.hasMessage("invalidItem"));
      assertTrue(view.getUtilitySlots().containsKey("summary"));
   }

   private YamlConfiguration loadBundledYaml(String path) {
      InputStream stream = this.getClass().getClassLoader().getResourceAsStream(path);
      assertNotNull(stream, "Missing bundled resource " + path);
      return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
   }
}
