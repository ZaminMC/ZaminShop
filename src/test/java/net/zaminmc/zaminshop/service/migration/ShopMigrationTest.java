package net.zaminmc.zaminshop.service.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Paths;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ShopMigrationTest {
   @Test
   void migratesShopGuiPlusShopsFromRealSchema() throws Exception {
      File shopsFolder = this.fixture("migration/shopguiplus/shops");
      MigrationReport report = new MigrationReport();

      List<ShopPackWriter.MigratedCategory> categories = ShopGuiPlusMigrator.migrate(shopsFolder, report);

      assertEquals(2, categories.size(), "both shops should become categories");
      assertEquals(6, report.getLoadedItems(), "4 food items + 2 block items");
      assertEquals(1, report.getSkippedItems(), "the BALANCE special item is skipped");

      ShopPackWriter.MigratedCategory food = this.findCategory(categories, "food");
      assertNotNull(food);
      assertEquals("&2&lFood", food.getTitle(), "page marker is stripped from the title");

      ShopPackWriter.MigratedItem melon = food.getItems().get(0);
      assertEquals("MELON", melon.getMaterial());
      assertEquals(Integer.valueOf(10), melon.getQuantity());
      assertEquals(Double.valueOf(30.0D), melon.getBuyPrice());
      assertEquals(Double.valueOf(6.0D), melon.getSellPrice());

      // WOOD:1 legacy durability becomes material + damage.
      ShopPackWriter.MigratedItem sprucePlanks = food.getItems().get(3);
      assertEquals("WOOD", sprucePlanks.getMaterial());
      assertEquals(Integer.valueOf(1), sprucePlanks.getDamage());

      ShopPackWriter.MigratedCategory blocks = this.findCategory(categories, "blocks");
      ShopPackWriter.MigratedItem sword = blocks.getItems().get(0);
      assertEquals("DIAMOND_SWORD", sword.getMaterial());
      assertEquals(java.util.Arrays.asList("SHARPNESS:10", "MENDING:1"), sword.getEnchantments());

      ShopPackWriter.MigratedItem ruby = blocks.getItems().get(1);
      assertEquals("itemsadder-gems:ruby", ruby.getMaterial(), "provider colon syntax maps to the zaminshop directive");
      assertNull(ruby.getSellPrice(), "missing sell price stays missing");
   }

   @Test
   void migratesEconomyShopGuiShopsFromRealSchema() throws Exception {
      MigrationReport report = new MigrationReport();
      List<ShopPackWriter.MigratedCategory> categories = EconomyShopGuiMigrator.migrate(
         this.fixture("migration/economyshopgui/shops"),
         this.fixture("migration/economyshopgui/sections"),
         report);

      assertEquals(1, categories.size());
      assertEquals(7, report.getLoadedItems());

      ShopPackWriter.MigratedCategory blocks = categories.get(0);
      assertEquals("blocks", blocks.getId());
      assertEquals("&2&lBlocks", blocks.getTitle(), "section title carries over");
      assertEquals("GRASS_BLOCK", blocks.getIconMaterial(), "section icon becomes the main menu button material");

      ShopPackWriter.MigratedItem first = blocks.getItems().get(0);
      assertEquals("GRAY_STAINED_GLASS_PANE", first.getMaterial());
      assertEquals(Double.valueOf(50.0D), first.getBuyPrice());
      assertEquals(Double.valueOf(27.25D), first.getSellPrice());
      assertEquals("&6Example item", first.getDisplayName());

      ShopPackWriter.MigratedItem sword = blocks.getItems().get(1);
      assertEquals("&b&lKnight's sword", sword.getDisplayName());
      assertEquals(java.util.Arrays.asList("SHARPNESS:10", "MENDING:1"), sword.getEnchantments());
      assertNotNull(sword.getLore());

      ShopPackWriter.MigratedItem potion = blocks.getItems().get(3);
      assertEquals("POTION_OF-LONG_FIRE_RESISTANCE", potion.getMaterial(),
         "potiontypes map to the potion_of directive using the first effect");
      assertEquals(Double.valueOf(5000.0D), potion.getBuyPrice());

      ShopPackWriter.MigratedItem hayBlock = blocks.getItems().get(5);
      assertEquals("HAY_BLOCK", hayBlock.getMaterial());
      assertEquals(Double.valueOf(10.0D), hayBlock.getBuyPrice());
      assertNull(hayBlock.getSellPrice());

      ShopPackWriter.MigratedItem wool = blocks.getItems().get(6);
      assertEquals("BLACK_WOOL", wool.getMaterial(), "page 2 items follow page 1 in order");
      assertEquals(1, report.getSkippedItems(), "the buy -1 / sell -1 entry is skipped");
   }

   @Test
   void writesMigratedCategoriesIntoTheSingleShopLayout() throws Exception {
      File dataFolder = java.nio.file.Files.createTempDirectory("zaminshop-migrate").toFile();
      try {
         MigrationReport report = new MigrationReport();
         List<ShopPackWriter.MigratedCategory> categories = ShopGuiPlusMigrator.migrate(this.fixture("migration/shopguiplus/shops"), report);
         File categoriesFolder = ShopPackWriter.write(dataFolder, "shopguiplus", "&3&lShop", categories);

         assertTrue(new File(dataFolder, "shops/main-menu.yml").isFile(), "the shop main menu is created when missing");
         assertTrue(new File(categoriesFolder, "shopguiplus-food.yml").isFile());
         assertTrue(new File(categoriesFolder, "shopguiplus-blocks.yml").isFile());
         assertFalse(new File(dataFolder, "shops_registration.yml").exists(), "the legacy registration file stays out of the single-shop layout");

         YamlConfiguration mainMenu = YamlConfiguration.loadConfiguration(new File(dataFolder, "shops/main-menu.yml"));
         assertEquals("shop", mainMenu.getString("open_command"));
         // ShopGUIPlus shop files carry no section icon, so the button falls back to CHEST.
         assertEquals("CHEST", mainMenu.getString("items.category_shopguiplus-blocks.material"));
         assertEquals("SHOP_CATEGORY", mainMenu.getString("items.category_shopguiplus-food.type"));
         assertEquals("shopguiplus-food", mainMenu.getString("items.category_shopguiplus-food.shop"));
         int buttonSlot = mainMenu.getInt("items.category_shopguiplus-food.slot");
         int secondSlot = mainMenu.getInt("items.category_shopguiplus-blocks.slot");
         assertTrue(buttonSlot != secondSlot, "each migrated category gets its own grid slot");

         // A second migration run must not overwrite the first one's files and
         // must still wire its categories into the main menu.
         List<ShopPackWriter.MigratedCategory> secondRun = ShopGuiPlusMigrator.migrate(this.fixture("migration/shopguiplus/shops"), report);
         ShopPackWriter.write(dataFolder, "shopguiplus", "&3&lShop", secondRun);
         assertTrue(new File(categoriesFolder, "shopguiplus-food-2.yml").isFile(), "colliding category files get a suffix");
         YamlConfiguration afterSecond = YamlConfiguration.loadConfiguration(new File(dataFolder, "shops/main-menu.yml"));
         assertEquals("shopguiplus-food-2", afterSecond.getString("items.category_shopguiplus-food-2.shop"), "the second run's buttons are merged into the main menu");

         YamlConfiguration category = YamlConfiguration.loadConfiguration(new File(categoriesFolder, "shopguiplus-food.yml"));
         assertEquals("&2&lFood", category.getString("menu_title"));
         assertEquals("SHOP_ITEM", category.getString("items.item-0001.type"));
         assertEquals("MELON", category.getString("items.item-0001.material"));
         assertEquals(30.0D, category.getDouble("items.item-0001.buy-price"), 0.0001D);
         assertEquals(10, category.getInt("items.item-0001.quantity"));
         assertEquals("WOOD", category.getString("items.item-0004.material"));
         assertEquals(1, category.getInt("items.item-0004.damage"));

         YamlConfiguration blocksCategory = YamlConfiguration.loadConfiguration(new File(categoriesFolder, "shopguiplus-blocks.yml"));
         assertEquals("itemsadder-gems:ruby", blocksCategory.getString("items.item-0002.material"));
      } finally {
         this.deleteRecursively(dataFolder);
      }
   }

   private ShopPackWriter.MigratedCategory findCategory(List<ShopPackWriter.MigratedCategory> categories, String id) {
      for (ShopPackWriter.MigratedCategory category : categories) {
         if (category.getId().equals(id)) {
            return category;
         }
      }

      return null;
   }

   private File fixture(String resourcePath) throws URISyntaxException {
      return Paths.get(getClass().getClassLoader().getResource(resourcePath).toURI()).toFile();
   }

   private void deleteRecursively(File file) {
      File[] children = file.listFiles();
      if (children != null) {
         for (File child : children) {
            this.deleteRecursively(child);
         }
      }

      file.delete();
   }
}
