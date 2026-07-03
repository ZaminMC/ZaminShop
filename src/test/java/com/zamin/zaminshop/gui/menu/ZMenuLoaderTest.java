package com.zamin.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

import com.zamin.zaminshop.gui.pagination.MenuPageState;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import com.zamin.zaminshop.gui.menu.model.ZMenuItemDefinition;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ZMenuLoaderTest {
   @Test
   void plainConfiguredItemsDefaultToCustomTypeAndUsablePriority() {
      YamlConfiguration config = yaml(
         "menu_title: '&8Test'\n"
            + "items:\n"
            + "  filler:\n"
            + "    material: GRAY_STAINED_GLASS_PANE\n"
            + "  shop_item:\n"
            + "    type: SHOP_ITEM\n"
            + "    material: STONE\n"
      );

      ZMenuDefinition definition = new ZMenuLoader().load("test", config);
      ZMenuItemDefinition filler = definition.getItems().get("filler");
      ZMenuItemDefinition shopItem = definition.getItems().get("shop_item");

      assertEquals("CUSTOM", filler.getType());
      assertEquals(100, filler.getPriority());
      assertEquals("SHOP_ITEM", shopItem.getType());
      assertEquals(0, shopItem.getPriority());
   }

   @Test
   void resolvesStaticItemPageStateSlots() {
      YamlConfiguration config = yaml(
         "menu_title: '&8Test'\n"
            + "items:\n"
            + "  empty:\n"
            + "    material: BARRIER\n"
            + "    slots:\n"
            + "      single-page:\n"
            + "        - 10-12\n"
            + "      first-page:\n"
            + "        - 13-15\n"
            + "      middle-page:\n"
            + "        - 16-18\n"
            + "      last-page:\n"
            + "        - 19-21\n"
      );

      ZMenuDefinition definition = new ZMenuLoader().load("test", config);
      ZMenuItemDefinition empty = definition.getItems().get("empty");

      assertIterableEquals(java.util.Arrays.asList(10, 11, 12), ZMenuLoader.resolveSlotsForPage(empty.getSourceSection(), new MenuPageState(0, 0, 0, 0, java.util.Collections.<Integer>emptyList())));
      assertIterableEquals(java.util.Arrays.asList(13, 14, 15), ZMenuLoader.resolveSlotsForPage(empty.getSourceSection(), new MenuPageState(0, 2, 0, 0, java.util.Collections.<Integer>emptyList())));
      assertIterableEquals(java.util.Arrays.asList(16, 17, 18), ZMenuLoader.resolveSlotsForPage(empty.getSourceSection(), new MenuPageState(1, 2, 0, 0, java.util.Collections.<Integer>emptyList())));
      assertIterableEquals(java.util.Arrays.asList(19, 20, 21), ZMenuLoader.resolveSlotsForPage(empty.getSourceSection(), new MenuPageState(2, 2, 0, 0, java.util.Collections.<Integer>emptyList())));
   }

   private static YamlConfiguration yaml(String text) {
      YamlConfiguration config = new YamlConfiguration();
      try {
         config.loadFromString(text);
      } catch (Exception error) {
         throw new IllegalStateException(error);
      }
      return config;
   }
}
