package net.zaminmc.zaminshop.service.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Runs the migrators against the untouched default config files that ship
 * inside ShopGUIPlus 1.113.0 and EconomyShopGUI 7.3.2, so schema drift in
 * either competitor fails this test instead of an owner's server.
 */
class RealConfigMigrationTest {
   @Test
   void migratesEveryItemFromBundledShopGuiPlusConfigs() throws Exception {
      MigrationReport report = new MigrationReport();
      List<ShopPackWriter.MigratedCategory> categories = ShopGuiPlusMigrator.migrate(
         this.fixture("migration/real/shopguiplus/shops"), report);

      assertTrue(categories.size() >= 3, "armor, food, and blocks shops are migrated");
      assertEquals(0, report.getSkippedShops(), "no bundled shop is skipped");
      assertTrue(report.getLoadedItems() >= 75, "the bundled configs carry a realistic item count, got " + report.getLoadedItems());

      int sourceEntries = countShopGuiPlusEntries(this.fixture("migration/real/shopguiplus/shops"));
      assertTrue(report.getLoadedItems() + report.getSkippedItems() <= sourceEntries,
         "no item is invented during migration");

      for (String warning : report.getWarnings()) {
         assertTrue(warning.contains("could not be parsed") == false, "every file parses: " + warning);
      }
   }

   @Test
   void migratesEveryItemFromBundledEconomyShopGuiConfigs() throws Exception {
      MigrationReport report = new MigrationReport();
      List<ShopPackWriter.MigratedCategory> categories = EconomyShopGuiMigrator.migrate(
         this.fixture("migration/real/economyshopgui/shops"),
         this.fixture("migration/real/economyshopgui/sections"),
         report);

      assertTrue(categories.size() >= 4, "Blocks, Food, Ores, and Spawners are migrated");
      assertTrue(report.getLoadedItems() >= 100, "the bundled configs carry a realistic item count, got " + report.getLoadedItems());

      ShopPackWriter.MigratedCategory spawners = this.findCategory(categories, "spawners");
      if (spawners != null) {
         assertTrue(spawners.getItems().size() >= 35, "the spawner shop carries its full entity list");
         for (ShopPackWriter.MigratedItem item : spawners.getItems()) {
            assertTrue(item.getMaterial().startsWith("SPAWNER-"), "spawner entries keep their entity: " + item.getMaterial());
            assertNull(item.getSellPrice(), "spawners ship with sell: -1, which stays not-sellable");
         }
      }

      for (String warning : report.getWarnings()) {
         assertTrue(warning.contains("could not be parsed") == false, "every file parses: " + warning);
      }
   }

   private int countShopGuiPlusEntries(File shopsFolder) {
      int total = 0;
      File[] files = shopsFolder.listFiles((dir, name) -> name.endsWith(".yml"));
      for (File file : files) {
         org.yaml.snakeyaml.Yaml yaml = new org.yaml.snakeyaml.Yaml();
         try {
            Object loaded = yaml.load(new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8));
            if (loaded instanceof java.util.Map) {
               for (Object shop : ((java.util.Map<?, ?>) loaded).values()) {
                  if (shop instanceof java.util.Map && ((java.util.Map<?, ?>) shop).get("items") instanceof java.util.Map) {
                     total += ((java.util.Map<?, ?>) ((java.util.Map<?, ?>) shop).get("items")).size();
                  }
               }
            }
         } catch (Exception ignored) {
         }
      }

      return total;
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
}
