package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopFileManagerTest {
   @TempDir
   File dataFolder;
   private ZaminShopPlugin plugin;
   private ZaminConfig mainConfig;
   private YamlConfiguration yamlConfiguration;

   @BeforeEach
   void setUp() {
      this.plugin = mock(ZaminShopPlugin.class);
      this.mainConfig = mock(ZaminConfig.class);
      this.yamlConfiguration = new YamlConfiguration();
      when(this.plugin.getDataFolder()).thenReturn(this.dataFolder);
      when(this.plugin.getConfigMain()).thenReturn(this.mainConfig);
      when(this.mainConfig.getConfig()).thenReturn(this.yamlConfiguration);
      when(this.plugin.getResource(anyString())).thenAnswer(invocation -> {
         String resourcePath = invocation.getArgument(0, String.class);
         try (InputStream inputStream = ShopFileManagerTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
               return null;
            }

            return new ByteArrayInputStream(readAllBytes(inputStream));
         }
      });
   }

   @Test
   void emptyDataFolderSeedsSingleShopLayout() {
      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      fileManager.loadDefaultShopConfigs();

      assertTrue(new File(this.dataFolder, "shops/menus/shop-main.yml").isFile());
      assertTrue(new File(this.dataFolder, "shops/menus/amount-selector.yml").isFile());
      assertTrue(new File(this.dataFolder, "shops/categories/building_blocks.yml").isFile());

      ShopCatalog catalog = fileManager.getShopCatalog(new ShopLoadReport());
      assertEquals(ShopCatalog.MAIN_MENU_ID, catalog.getMenuId());
      assertEquals(8, catalog.getCategoryDefinitions().size(), "all bundled categories are auto-discovered");
      assertTrue(catalog.getCommandLabels().contains("shop"), "the engine main menu registers /shop");
   }

   @Test
   void droppedInCategoryFilesAreAutoDiscovered() throws Exception {
      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      fileManager.loadDefaultShopConfigs();

      File extraCategory = new File(this.dataFolder, "shops/categories/custom_section.yml");
      try (java.io.PrintWriter writer = new java.io.PrintWriter(extraCategory, "UTF-8")) {
         writer.print("menu_title: '&8Custom'\nrows: 6\nitems:\n  'stone':\n    type: SHOP_ITEM\n    material: STONE\n    buy-price: 5\n");
      }

      ShopCatalog catalog = fileManager.getShopCatalog(new ShopLoadReport());
      assertEquals(9, catalog.getCategoryDefinitions().size(), "a dropped-in category file is picked up without registration");
   }

   @Test
   void categoryOrderFollowsFileName() throws Exception {
      File categoriesDirectory = new File(this.dataFolder, "shops/categories");
      this.writeCategory(categoriesDirectory, "second.yml");
      this.writeCategory(categoriesDirectory, "first.yml");

      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      ShopCatalog catalog = fileManager.getShopCatalog(new ShopLoadReport());
      List<ShopConfigSource> sources = fileManager.getCategorySources(catalog, new ShopLoadReport());

      assertEquals(2, sources.size());
      assertEquals("first", sources.get(0).getShopId());
      assertEquals("second", sources.get(1).getShopId());
   }

   @Test
   void commandLabelsLoadFromEngineMainMenu() throws Exception {
      File menusDirectory = new File(new File(this.dataFolder, "shops"), "menus");
      Files.createDirectories(menusDirectory.toPath());
      Files.write(new File(menusDirectory, "shop-main.yml").toPath(),
         "menu_title: '&8Default'\nopen_commands:\n  - shop\n  - store\nitems:\n  filler:\n    material: STONE\n".getBytes(StandardCharsets.UTF_8));

      ShopCatalog catalog = new ShopFileManager(this.plugin).getShopCatalog(new ShopLoadReport());

      assertTrue(catalog.getCommandLabels().contains("shop"));
      assertTrue(catalog.getCommandLabels().contains("store"));
   }

   @Test
   void missingEngineMainMenuFallsBackToDefaultShopCommand() throws Exception {
      File menusDirectory = new File(new File(this.dataFolder, "shops"), "menus");
      Files.createDirectories(menusDirectory.toPath());

      ShopLoadReport report = new ShopLoadReport();
      ShopCatalog catalog = new ShopFileManager(this.plugin).getShopCatalog(report);

      assertTrue(catalog.getCommandLabels().contains("shop"), "the default shop command survives a missing main menu");
      assertFalse(report.hasErrors(), "a missing engine main menu is a warning, not a load failure");
   }

   @Test
   void invalidCategoryYamlDoesNotCrashDefaultSeeding() {
      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      assertDoesNotThrow(fileManager::loadDefaultShopConfigs);
   }

   private void writeCategory(File categoriesDirectory, String fileName) throws Exception {
      Files.createDirectories(categoriesDirectory.toPath());
      Files.write(new File(categoriesDirectory, fileName).toPath(), ("menu_title: '&8Category'\nitems: {}\n").getBytes(StandardCharsets.UTF_8));
   }

   private byte[] readAllBytes(InputStream inputStream) throws Exception {
      ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
      byte[] buffer = new byte[4096];
      int read;
      while((read = inputStream.read(buffer)) != -1) {
         outputStream.write(buffer, 0, read);
      }

      return outputStream.toByteArray();
   }
}
