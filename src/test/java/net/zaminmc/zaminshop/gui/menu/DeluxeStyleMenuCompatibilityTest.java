package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class DeluxeStyleMenuCompatibilityTest {
   private final ZMenuLoader loader = new ZMenuLoader();

   @Test
   void bundledMenusUseDeluxeStyleKeys() {
      YamlConfiguration amountSelector = this.load("shops/shared_menus/amount-selectors/default.yml");
      YamlConfiguration favorites = this.load("menus/favorites_menu.yml");

      assertNotNull(amountSelector.getConfigurationSection("items"));
      assertTrue(amountSelector.getString("menu_title", "").contains("%zaminshop-current-category%"));
      assertTrue(amountSelector.getString("menu_title", "").contains("%zaminshop-current-item%"));
      assertFalse(amountSelector.isConfigurationSection("amountSelectionGUI"));
      assertEquals("FAVORITE_ITEM", favorites.getString("items.favorite-item.type"));
      assertFalse(favorites.isConfigurationSection("shopMenuItems"));
   }

   @Test
   void unsupportedNestedMenuStructureIsIgnored() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "shopMenuName: '&8Unsupported'\n" +
            "shopMenuItems:\n" +
            "  test:\n" +
            "    shop: blocks\n" +
            "    slot: 10\n"));

      assertTrue(this.loader.load("shop-directory", yaml).getItems().isEmpty());
   }

   @Test
   void shopCategoryItemsKeepConfiguredShopIdMetadata() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Shop'\n" +
            "size: 54\n" +
            "items:\n" +
            "  category_minerals:\n" +
            "    type: SHOP_CATEGORY\n" +
            "    material: DIAMOND\n" +
            "    slot: 24\n" +
            "    display_name: '&eMinerals'\n" +
            "    shop: minerals\n"));

      assertEquals("minerals", this.loader.load("shop-directory", yaml).getItems().get("category_minerals").getStringMetadata("shop"));
   }

   private YamlConfiguration load(String path) {
      InputStream stream = DeluxeStyleMenuCompatibilityTest.class.getClassLoader().getResourceAsStream(path);
      assertNotNull(stream, path + " must be bundled");
      return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
   }
}
