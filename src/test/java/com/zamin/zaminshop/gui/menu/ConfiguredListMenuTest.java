package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.util.PlaceholderUtils;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguredListMenuTest {
   @Test
   void parsesSingleSlotsAndRanges() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("item.slots", Arrays.asList("9-11", "15", "18-19"));

      List<Integer> slots = ConfiguredListMenu.parseSlots(config.getConfigurationSection("item"));

      assertEquals(Arrays.asList(9, 10, 11, 15, 18, 19), slots);
   }

   @Test
   void cyclesSortModesForwardBackwardAndWraps() {
      List<String> modes = Arrays.asList("RECENT", "OLDEST", "MOST_BOUGHT");

      assertEquals("OLDEST", ConfiguredListMenu.cycleMode(modes, "RECENT", "RECENT", 1));
      assertEquals("MOST_BOUGHT", ConfiguredListMenu.cycleMode(modes, "RECENT", "RECENT", -1));
      assertEquals("RECENT", ConfiguredListMenu.cycleMode(modes, "MOST_BOUGHT", "RECENT", 1));
   }

   @Test
   void customClickActionsDoNotCreateDynamicItemSlots() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("custom.type", "CUSTOM");
      config.set("custom.slot", 7);
      config.set("custom.left_click_actions", Arrays.asList("[clear_recent]", "[message] done"));

      Map<String, List<String>> actions = ZMenuLoader.parseClickActions(config.getConfigurationSection("custom"));

      assertEquals(Arrays.asList("[clear_recent]", "[message] done"), actions.get("left"));
      assertFalse(actions.containsKey("recent-item"));
   }

   @Test
   void bundledRecentAndFavoritesGuiYamlLoad() {
      YamlConfiguration recent = this.loadBundledGui("shops/menus/recent.yml");
      YamlConfiguration favorites = this.loadBundledGui("shops/menus/favorites.yml");

      assertEquals(45, recent.getInt("size"));
      assertEquals(45, favorites.getInt("size"));
      assertEquals("&8Recent Items", recent.getString("menu_title"));
      assertEquals("&8Favorite Items", favorites.getString("menu_title"));
      assertTrue(recent.getStringList("pagination.recent-item-slots.single-page").contains("9-17"));
      assertTrue(recent.getStringList("pagination.recent-item-slots.single-page").contains("18-26"));
      assertTrue(favorites.getStringList("pagination.favorite-item-slots.single-page").contains("9-17"));
      assertTrue(favorites.getStringList("pagination.favorite-item-slots.single-page").contains("18-26"));
      assertEquals("RECENT_ITEM", recent.getString("items.recent-item.type"));
      assertEquals("FAVORITE_ITEM", favorites.getString("items.favorite-item.type"));
      assertEquals("SORT_CYCLE", recent.getString("items.sort.type"));
      assertEquals("SORT_CYCLE", favorites.getString("items.sort.type"));
      assertTrue(recent.getBoolean("items.empty.show-when-empty"));
      assertTrue(favorites.getBoolean("items.empty.show-when-empty"));
   }

   @Test
   void bundledSearchGuiYamlUsesConfigurableSearchItems() {
      YamlConfiguration search = this.loadBundledGui("shops/menus/search.yml");

      assertEquals("dynamic", search.getString("size"));
      assertEquals("search", search.getString("open_command"));
      assertTrue(search.getBoolean("register_command"));
      assertTrue(search.getString("menu_title", "").startsWith("&8ZaminShop"));
      assertTrue(search.getString("menu_title", "").contains("Search: %query%"));
      assertEquals("SEARCH_ITEM", search.getString("items.search-item.type"));
      assertTrue(search.getStringList("pagination.search-item-slots.single-page").contains("9-17"));
      assertTrue(search.getStringList("pagination.search-item-slots.single-page").contains("18-26"));
      assertTrue(search.getStringList("pagination.search-item-slots.middle-page").contains("9-17"));
      assertTrue(search.getStringList("pagination.search-item-slots.middle-page").contains("18-26"));
      assertTrue(search.getStringList("pagination.search-item-slots.middle-page").contains("27-35"));
      assertEquals("SORT_CYCLE", search.getString("items.sort.type"));
      assertEquals(0, search.getInt("items.sort.slot"));
      assertEquals("PREVIOUS_PAGE", search.getString("items.previous.type"));
      assertEquals("NEXT_PAGE", search.getString("items.next.type"));
      assertFalse(search.getBoolean("items.previous.show-when-unavailable", true));
      assertFalse(search.getBoolean("items.next.show-when-unavailable", true));
   }

   @Test
   void customDynamicMenuDefinitionsResolveToSharedListKinds() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("menu_title", "&8Custom Search");
      config.set("size", 54);
      config.set("items.results.type", "SEARCH_ITEM");
      config.set("pagination.search-item-slots", Arrays.asList("9-44"));

      assertEquals(ConfiguredListMenu.Kind.SEARCH, ConfiguredListMenu.detectKind(new ZMenuLoader().load("player/custom-search", config)));
   }

   @Test
   void placeholderResolverWorksWithoutPlaceholderApi() {
      String resolved = PlaceholderUtils.apply(null, "&a%zaminshop_item%", java.util.Collections.singletonMap("%zaminshop_item%", "Diamond"));

      assertEquals("&aDiamond", resolved);
   }

   private YamlConfiguration loadBundledGui(String path) {
      InputStream stream = ConfiguredListMenuTest.class.getClassLoader().getResourceAsStream(path);
      assertNotNull(stream, path + " must be bundled");
      return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
   }
}
