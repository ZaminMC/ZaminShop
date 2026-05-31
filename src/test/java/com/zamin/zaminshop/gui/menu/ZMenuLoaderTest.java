package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import java.io.StringReader;
import java.util.Arrays;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZMenuLoaderTest {
   private final ZMenuLoader loader = new ZMenuLoader();

   @Test
   void ignoresUnsupportedNestedAmountSelectorFormat() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "amountSelectionGUI:\n" +
            "  rows: 6\n" +
            "  itemSlot: 22\n" +
            "  fillItem:\n" +
            "    material: BLACK_STAINED_GLASS_PANE\n" +
            "    quantity: 1\n" +
            "  buttons:\n" +
            "    confirm:\n" +
            "      item:\n" +
            "        material: GREEN_STAINED_GLASS\n" +
            "        quantity: 1\n" +
            "        name: '&aConfirm'\n" +
            "      slot: 39\n"));

      ZMenuDefinition definition = this.loader.load("amount-selector", yaml);

      assertEquals(54, definition.getSize());
      assertTrue(definition.getItems().isEmpty());
   }

   @Test
   void loadsModernDeluxeStyleItemsAndActions() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
            "menu_title: '&8Tools Shop'\n" +
            "rows: 6\n" +
            "update_interval: 20\n" +
            "items:\n" +
            "  filler:\n" +
            "    material: BLACK_STAINED_GLASS_PANE\n" +
            "    slot: 0-8\n" +
            "    display-name: ' '\n" +
            "  back:\n" +
            "    material: ARROW\n" +
            "    slot: 49\n" +
            "    display-name: '&cBack'\n" +
            "    left_click_actions:\n" +
            "      - '[back]'\n"));

      ZMenuDefinition definition = this.loader.load("shop-directory", yaml);
      ZMenuItemDefinition back = definition.getItems().get("back");

      assertEquals("&8Tools Shop", definition.getTitle());
      assertEquals(20, definition.getUpdateInterval());
      assertEquals(Arrays.asList(49), back.getSlots());
      assertEquals("&cBack", back.getItemSpec().getName());
      assertEquals(Arrays.asList("[back]"), back.getClickActions("left"));
      assertEquals(Arrays.asList(0, 1, 2, 3, 4, 5, 6, 7, 8), definition.getItems().get("filler").getSlots());
   }

   @Test
   void parsesRequirementsAndViewPriorityData() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Req Test'\n" +
            "size: 9\n" +
            "items:\n" +
            "  gated:\n" +
            "    material: DIAMOND\n" +
            "    slot: 0\n" +
            "    priority: 1\n" +
            "    view_requirement:\n" +
            "      requirements:\n" +
            "        perm:\n" +
            "          type: has permission\n" +
            "          permission: zaminshop.test\n"));

      ZMenuDefinition definition = this.loader.load("test", yaml);
      ZMenuItemDefinition gated = definition.getItems().get("gated");

      assertEquals(1, gated.getPriority());
      assertFalse(gated.getViewRequirement().isEmpty());
      assertEquals("has permission", gated.getViewRequirement().getRules().get("perm").getType());
   }

   @Test
   void parsesOptionalDisplayPageForConfiguredItems() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Paged'\n" +
            "size: 54\n" +
            "items:\n" +
            "  page-two:\n" +
            "    material: LIME_STAINED_GLASS_PANE\n" +
            "    slot: 10\n" +
            "    display-page: 2\n" +
            "    priority: 5\n"));

      ZMenuDefinition definition = this.loader.load("paged-menu", yaml);
      ZMenuItemDefinition item = definition.getItems().get("page-two");

      assertEquals(2, item.getDisplayPage());
      assertFalse(item.isVisibleOnPage(1));
      assertTrue(item.isVisibleOnPage(2));
   }
}
