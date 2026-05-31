package com.zamin.zaminshop.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ResourceYamlLoadTest {
   @Test
   void bundledYamlResourcesLoad() {
      List<String> resources = Arrays.asList(
         "config.yml",
         "guis/amount-selector.yml",
         "guis/bulk-buy.yml",
         "guis/bulk-sell.yml",
         "guis/favorites.yml",
         "guis/gui-settings.yml",
         "guis/recent.yml",
         "guis/search.yml",
         "guis/sell.yml",
         "guis/shop-directory.yml",
         "lang/en_US.yml",
         "shops/armor.yml",
         "shops/blocks.yml",
         "shops/drops.yml",
         "shops/dyes.yml",
         "shops/farming.yml",
         "shops/food.yml",
         "shops/miscellaneous.yml",
         "shops/ores.yml",
         "shops/tools.yml"
      );

      for(String resource : resources) {
         assertDoesNotThrow(() -> {
            InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream(resource);
            assertNotNull(input, resource + " is missing");
            YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
         }, resource + " must be valid YAML");
      }
   }

   @Test
   void bundledSellGuiUsesUnifiedMenuKeys() {
      InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream("guis/sell.yml");
      assertNotNull(input, "guis/sell.yml is missing");
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));

      assertEquals("&8Sell Items", yaml.getString("menu_title"));
      assertEquals("SELL_SLOT", yaml.getString("items.sell-area.type"));
      assertEquals("SELL_SUMMARY", yaml.getString("items.summary.type"));
   }

   @Test
   void bundledShopFilesUseDeluxeStyleShopKeys() {
      List<String> shops = Arrays.asList(
         "armor",
         "blocks",
         "drops",
         "dyes",
         "farming",
         "food",
         "miscellaneous",
         "ores",
         "tools"
      );

      for(String shop : shops) {
         InputStream input = Thread.currentThread().getContextClassLoader().getResourceAsStream("shops/" + shop + ".yml");
         assertNotNull(input, "shops/" + shop + ".yml is missing");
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
         assertTrue(yaml.isInt("items." + firstItemPath + ".amount"), shop + " shop items must use top-level amount");
         assertFalse(yaml.isSet("items." + firstItemPath + ".buyPrice"), shop + " must not use camelCase buyPrice");
         assertFalse(yaml.isSet("items." + firstItemPath + ".sellPrice"), shop + " must not use camelCase sellPrice");
      }
   }
}
