package com.zamin.zaminshop.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ResourceYamlLoadTest {
   private static final Pattern ITEMS_HEADER = Pattern.compile("^(\\s*)items:\\s*(?:#.*)?$");
   private static final Pattern UNQUOTED_ITEM_ID = Pattern.compile("^(\\s*)([A-Za-z0-9_.-]+):.*$");

   @Test
   void bundledYamlResourcesLoad() {
      List<String> resources = Arrays.asList(
         "config.yml",
         "currency.yml",
         "gui-settings.yml",
         "shops_registration.yml",
         "shops/shared_menus/amount-selectors/default.yml",
         "shops/shared_menus/bulk-buy/default.yml",
         "shops/shared_menus/bulk-sell/default.yml",
         "shops/shared_menus/purchase-confirmation/default.yml",
         "menus/favorites_menu.yml",
         "menus/recent_menu.yml",
         "menus/search_menu.yml",
         "menus/sell_menu.yml",
         "lang/en_US.yml",
         "shops/packs/survival_shop/main.yml",
         "shops/packs/survival_shop/categories/building_blocks.yml",
         "shops/packs/survival_shop/categories/colorful_blocks.yml",
         "shops/packs/survival_shop/categories/food.yml",
         "shops/packs/survival_shop/categories/minerals.yml",
         "shops/packs/survival_shop/categories/miscellaneous.yml",
         "shops/packs/survival_shop/categories/mob_drops.yml",
         "shops/packs/survival_shop/categories/redstone_items.yml",
         "shops/packs/survival_shop/categories/spawners.yml"
      );

      for(String resource : resources) {
         assertDoesNotThrow(() -> {
            InputStream input = ResourceYamlLoadTest.class.getClassLoader().getResourceAsStream(resource);
            assertNotNull(input, resource + " is missing");
            YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
         }, resource + " must be valid YAML");
      }
   }

   @Test
   void bundledSellGuiUsesUnifiedMenuKeys() {
      InputStream input = ResourceYamlLoadTest.class.getClassLoader().getResourceAsStream("menus/sell_menu.yml");
      assertNotNull(input, "menus/sell_menu.yml is missing");
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));

      assertEquals("&8Sell Items", yaml.getString("menu_title"));
      assertEquals("SELL_SLOT", yaml.getString("items.sell-area.type"));
      assertEquals("SELL_SUMMARY", yaml.getString("items.summary.type"));
   }

   @Test
   void pluginDoesNotRequireProtocolLib() {
      InputStream input = ResourceYamlLoadTest.class.getClassLoader().getResourceAsStream("plugin.yml");
      assertNotNull(input, "plugin.yml is missing");
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));

      List<String> softdepend = yaml.getStringList("softdepend");
      List<String> depend = yaml.getStringList("depend");
      assertTrue(yaml.getBoolean("folia-supported", false), "plugin.yml must declare Folia support after the scheduler/input audit");
      assertFalse(softdepend.contains("ProtocolLib"), "ProtocolLib should not be listed when sign input no longer depends on it");
      assertFalse(depend.contains("ProtocolLib"), "ProtocolLib must not become a hard dependency");
      assertTrue(softdepend.contains("floodgate"), "Floodgate should stay optional so Bedrock sign fallback can be detected safely");
   }

   @Test
   void guiSettingsUseChatAsTheOnlyBundledFallback() {
      InputStream input = ResourceYamlLoadTest.class.getClassLoader().getResourceAsStream("gui-settings.yml");
      assertNotNull(input, "gui-settings.yml is missing");
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));

      assertFalse(yaml.isConfigurationSection("input.anvil"));
      assertEquals("CHAT", yaml.getString("input.search.fallback-mode"));
      assertEquals("CHAT", yaml.getString("input.amount.fallback-mode"));
      assertEquals("FALLBACK", yaml.getString("input.sign.bedrock-policy"));
      assertEquals("&cLimit exceeded", yaml.getString("input.amount.limit-exceeded-text"));
      assertEquals("REDSTONE_BLOCK", yaml.getString("input.amount.limit-exceeded-material"));
   }

   @Test
   void bundledShopFilesUseDeluxeStyleShopKeys() {
      List<String> shops = Arrays.asList(
         "building_blocks",
         "colorful_blocks",
         "food",
         "minerals",
         "miscellaneous",
         "mob_drops",
         "redstone_items",
         "spawners"
      );

      for(String shop : shops) {
         InputStream input = ResourceYamlLoadTest.class.getClassLoader().getResourceAsStream("shops/packs/survival_shop/categories/" + shop + ".yml");
         assertNotNull(input, "shops/packs/survival_shop/categories/" + shop + ".yml is missing");
         YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));

         assertTrue(yaml.isSet("menu_title"), shop + " must define menu_title");
         assertTrue(yaml.isInt("rows") || yaml.isInt("size"), shop + " must define rows or size");
         assertTrue(yaml.isConfigurationSection("items"), shop + " must define items");
         assertFalse(yaml.isConfigurationSection(shop), shop + " must not use the old rooted shop format");
         String firstItemPath = yaml.getConfigurationSection("items").getKeys(false).stream()
            .filter(itemId -> !"filler".equalsIgnoreCase(itemId))
            .findFirst()
            .orElseThrow(() -> new AssertionError(shop + " must define at least one shop item"));
         assertFalse(firstItemPath.matches("\\d+"), shop + " shop item IDs must be readable names");
         assertEquals("SHOP_ITEM", yaml.getString("items." + firstItemPath + ".type"), shop + " first shop item must use SHOP_ITEM");
         assertTrue(yaml.isString("items." + firstItemPath + ".material"), shop + " shop items must use top-level material");
         assertFalse(yaml.isSet("items." + firstItemPath + ".buyPrice"), shop + " must not use camelCase buyPrice");
         assertFalse(yaml.isSet("items." + firstItemPath + ".sellPrice"), shop + " must not use camelCase sellPrice");
      }
   }

   @Test
   void bundledItemIdsAreExplicitlyQuoted() throws Exception {
      Path resources = Paths.get("src", "main", "resources");
      try (java.util.stream.Stream<Path> paths = Files.walk(resources)) {
         for(Path path : (Iterable<Path>)paths.filter(file -> file.toString().endsWith(".yml"))::iterator) {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            Integer itemsIndent = null;
            for(int index = 0; index < lines.size(); index++) {
               String line = lines.get(index);
               Matcher header = ITEMS_HEADER.matcher(line);
               if (header.matches()) {
                  itemsIndent = header.group(1).length();
                  continue;
               }
               if (itemsIndent == null || line.trim().isEmpty() || line.trim().startsWith("#")) {
                  continue;
               }

               int indent = line.length() - line.trim().length();
               if (indent <= itemsIndent) {
                  itemsIndent = null;
                  continue;
               }
               if (indent == itemsIndent + 2) {
                  assertFalse(UNQUOTED_ITEM_ID.matcher(line).matches(), path + ":" + (index + 1) + " item ID must be quoted");
               }
            }
         }
      }
   }
}
