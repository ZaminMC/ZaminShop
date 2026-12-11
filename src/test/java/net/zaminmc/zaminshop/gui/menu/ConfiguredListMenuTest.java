package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.util.PlaceholderUtils;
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
   void staticClickActionsDoNotCreateDynamicItemSlots() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("custom.slot", 7);
      config.set("custom.left_click_actions", Arrays.asList("[clear_recent]", "[message] done"));

      Map<String, List<String>> actions = ZMenuLoader.parseClickActions(config.getConfigurationSection("custom"));

      assertEquals(Arrays.asList("[clear_recent]", "[message] done"), actions.get("left"));
      assertFalse(actions.containsKey("recent-item"));
   }

   @Test
   void bundledRecentAndFavoritesGuiYamlLoad() {
      YamlConfiguration recent = this.loadBundledGui("menus/recent_menu.yml");
      YamlConfiguration favorites = this.loadBundledGui("menus/favorites_menu.yml");

      assertEquals(54, recent.getInt("size"));
      assertEquals(54, favorites.getInt("size"));
      assertTrue(recent.getString("menu_title", "").contains("Recents"));
      assertTrue(favorites.getString("menu_title", "").contains("Favorite"));
      assertTrue(recent.getStringList("pagination.recent-item-slots.single-page").contains("9-17"));
      assertTrue(recent.getStringList("pagination.recent-item-slots.single-page").contains("18-26"));
      assertTrue(favorites.getStringList("pagination.favorite-item-slots.single-page").contains("10-16"));
      assertTrue(favorites.getStringList("pagination.favorite-item-slots.single-page").contains("19-25"));
      assertEquals("SORT_CYCLE", recent.getString("items.sort.type"));
      assertEquals("SORT_CYCLE", favorites.getString("items.sort.type"));
   }

   @Test
   void bundledSearchGuiYamlUsesConfigurableSearchItems() {
      YamlConfiguration search = this.loadBundledGui("menus/search_menu.yml");

      assertEquals(54, search.getInt("size"));
      assertEquals("search", search.getString("open_command"));
      assertTrue(search.getBoolean("register_command"));
      assertTrue(search.getString("menu_title", "").startsWith("&8ZaminShop"));
      assertTrue(search.getString("menu_title", "").contains("Search: %query%"));
      assertEquals("SEARCH_ITEM", search.getString("items.search-item.type"));
      assertTrue(search.getStringList("pagination.search-item-slots.single-page").contains("10-16"));
      assertTrue(search.getStringList("pagination.search-item-slots.middle-page").contains("9-17"));
      assertTrue(search.getStringList("pagination.search-item-slots.middle-page").contains("18-26"));
      assertTrue(search.getStringList("pagination.search-item-slots.middle-page").contains("27-35"));
      assertEquals("SORT_CYCLE", search.getString("items.sort.type"));
      // Pagination is click-action driven in the bundled menus.
      assertEquals(java.util.Collections.singletonList("[PREVIOUS]"), search.getStringList("items.previous.click_actions"));
      assertEquals(java.util.Collections.singletonList("[NEXT]"), search.getStringList("items.next.click_actions"));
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
      String resolved = PlaceholderUtils.apply(null, "&a%zaminshop-item%", java.util.Collections.singletonMap("%zaminshop-item%", "Diamond"));

      assertEquals("&aDiamond", resolved);
   }

   private YamlConfiguration loadBundledGui(String path) {
      InputStream stream = ConfiguredListMenuTest.class.getClassLoader().getResourceAsStream(path);
      assertNotNull(stream, path + " must be bundled");
      return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
   }
}
