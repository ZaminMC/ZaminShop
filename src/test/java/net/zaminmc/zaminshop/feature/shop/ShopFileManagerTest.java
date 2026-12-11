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
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

      assertTrue(new File(this.dataFolder, "shops/main-menu.yml").isFile());
      assertTrue(new File(this.dataFolder, "shops/categories/building_blocks.yml").isFile());

      List<ShopPackDefinition> packs = fileManager.getShopPacks(new ShopLoadReport());
      assertEquals(1, packs.size(), "the single-shop layout is exactly one pack");
      assertEquals(ShopFileManager.DEFAULT_PACK_ID, packs.get(0).getId());
      assertEquals(8, packs.get(0).getCategoryDefinitions().size(), "all bundled categories are auto-discovered");
      assertTrue(packs.get(0).getCommandLabels().contains("shop"), "the bundled main menu registers /shop");
   }

   @Test
   void singleShopCategoriesDoNotNeedRegistrationEntries() throws Exception {
      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      fileManager.loadDefaultShopConfigs();

      File extraCategory = new File(this.dataFolder, "shops/categories/custom_section.yml");
      try (java.io.PrintWriter writer = new java.io.PrintWriter(extraCategory, "UTF-8")) {
         writer.print("menu_title: '&8Custom'\nrows: 6\nitems:\n  'stone':\n    type: SHOP_ITEM\n    material: STONE\n    buy-price: 5\n");
      }

      List<ShopPackDefinition> packs = fileManager.getShopPacks(new ShopLoadReport());
      assertEquals(1, packs.size());
      assertEquals(9, packs.get(0).getCategoryDefinitions().size(), "a dropped-in category file is picked up without registration");
   }

   @Test
   void registryOrderControlsPackAndCategoryOrder() throws Exception {
      File alphaPack = new File(this.dataFolder, "shops/packs/alpha");
      File betaPack = new File(this.dataFolder, "shops/packs/beta");
      this.writeMainMenu(alphaPack, "menu_title: '&8Alpha'\nopen_command: alpha\nitems: {}\n");
      this.writeMainMenu(betaPack, "menu_title: '&8Beta'\nopen_command: beta\nitems: {}\n");
      this.writeCategory(alphaPack, "second.yml");
      this.writeCategory(alphaPack, "first.yml");
      this.writeCategory(betaPack, "only.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  beta:\n"
            + "    folder: beta\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      only:\n"
            + "        file: categories/only.yml\n"
            + "  alpha:\n"
            + "    folder: alpha\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      second:\n"
            + "        file: categories/second.yml\n"
            + "      first:\n"
            + "        file: categories/first.yml\n"
      );

      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      List<ShopPackDefinition> packs = fileManager.getShopPacks(new ShopLoadReport());
      List<ShopConfigSource> alphaSources = fileManager.getCategorySources(packs.get(1), new ShopLoadReport());

      assertEquals("beta", packs.get(0).getId());
      assertEquals("alpha", packs.get(1).getId());
      assertEquals("alpha:second", alphaSources.get(0).getShopId());
      assertEquals("alpha:first", alphaSources.get(1).getShopId());
   }

   @Test
   void registryOnlyLoadingIgnoresUnlistedCategoryFiles() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/default");
      this.writeMainMenu(packFolder, "menu_title: '&8Default'\nopen_command: shop\nitems: {}\n");
      this.writeCategory(packFolder, "listed.yml");
      this.writeCategory(packFolder, "stray.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  default:\n"
            + "    folder: default\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      listed:\n"
            + "        file: categories/listed.yml\n"
      );

      List<ShopConfigSource> sources = new ShopFileManager(this.plugin).getShopSources(new ShopLoadReport());

      assertEquals(1, sources.size());
      assertEquals("default:listed", sources.get(0).getShopId());
   }

   @Test
   void disabledPackIsIgnored() throws Exception {
      File enabledFolder = new File(this.dataFolder, "shops/packs/enabled-pack");
      File disabledFolder = new File(this.dataFolder, "shops/packs/disabled-pack");
      this.writeMainMenu(enabledFolder, "menu_title: '&8Enabled'\nopen_command: enabled\nitems: {}\n");
      this.writeMainMenu(disabledFolder, "menu_title: '&8Disabled'\nopen_command: disabled\nitems: {}\n");
      this.writeCategory(enabledFolder, "food.yml");
      this.writeCategory(disabledFolder, "food.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  enabled-pack:\n"
            + "    enabled: true\n"
            + "    folder: enabled-pack\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      food:\n"
            + "        file: categories/food.yml\n"
            + "  disabled-pack:\n"
            + "    enabled: false\n"
            + "    folder: disabled-pack\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      food:\n"
            + "        file: categories/food.yml\n"
      );

      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(new ShopLoadReport());

      assertEquals(1, packs.size());
      assertEquals("enabled-pack", packs.get(0).getId());
   }

   @Test
   void packCommandsStillLoadFromMainMenu() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/default");
      this.writeMainMenu(packFolder, "menu_title: '&8Default'\nopen_commands:\n  - shop\n  - store\nitems: {}\n");
      this.writeCategory(packFolder, "food.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  default:\n"
            + "    folder: default\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      food:\n"
            + "        file: categories/food.yml\n"
      );

      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(new ShopLoadReport());

      assertEquals(1, packs.size());
      assertTrue(packs.get(0).getCommandLabels().contains("shop"));
      assertTrue(packs.get(0).getCommandLabels().contains("store"));
   }

   @Test
   void mainMenuRemovedRuntimeKeysFailValidation() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/default");
      this.writeMainMenu(
         packFolder,
         "menu_title: '&8Default'\nopen_command: shop\ncurrencies:\n  - vault\nitems: {}\n"
      );
      this.writeCategory(packFolder, "food.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  default:\n"
            + "    folder: default\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      food:\n"
            + "        file: categories/food.yml\n"
      );

      ShopLoadReport report = new ShopLoadReport();
      new ShopFileManager(this.plugin).getShopPacks(report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("now belongs in shops_registration.yml")));
   }

   @Test
   void categoryPathTraversalIsRejected() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/default");
      this.writeMainMenu(packFolder, "menu_title: '&8Default'\nopen_command: shop\nitems: {}\n");
      this.writeRegistry(
         "shop-packs:\n"
            + "  default:\n"
            + "    folder: default\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      escape:\n"
            + "        file: ../escape.yml\n"
      );

      ShopLoadReport report = new ShopLoadReport();
      new ShopFileManager(this.plugin).getShopPacks(report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("path traversal")));
   }

   @Test
   void categoryPermissionSplitIsStoredInConfigSource() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/default");
      this.writeMainMenu(packFolder, "menu_title: '&8Default'\nopen_command: shop\nitems: {}\n");
      this.writeCategory(packFolder, "food.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  default:\n"
            + "    folder: default\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      food:\n"
            + "        file: categories/food.yml\n"
            + "        view-permission: shop.food.view\n"
            + "        buy-permission: shop.food.buy\n"
      );

      ShopConfigSource source = new ShopFileManager(this.plugin).getShopSources(new ShopLoadReport()).get(0);

      assertEquals(1, source.getViewPermissions().size());
      assertEquals("shop.food.view", source.getViewPermissions().get(0));
      assertEquals(1, source.getBuyPermissions().size());
      assertEquals("shop.food.buy", source.getBuyPermissions().get(0));
   }

   @Test
   void compactAndSplitCategoryPermissionsCannotBeMixed() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/default");
      this.writeMainMenu(packFolder, "menu_title: '&8Default'\nopen_command: shop\nitems: {}\n");
      this.writeCategory(packFolder, "food.yml");
      this.writeRegistry(
         "shop-packs:\n"
            + "  default:\n"
            + "    folder: default\n"
            + "    main-menu: main.yml\n"
            + "    currencies:\n"
            + "      - vault\n"
            + "    menus:\n"
            + "      amount-selector: default.yml\n"
            + "      bulk-buy: default.yml\n"
            + "      bulk-sell: default.yml\n"
            + "      purchase-confirmation: default.yml\n"
            + "    categories:\n"
            + "      food:\n"
            + "        file: categories/food.yml\n"
            + "        permission: shop.food\n"
            + "        buy-permission: shop.food.buy\n"
      );

      ShopLoadReport report = new ShopLoadReport();
      new ShopFileManager(this.plugin).getShopPacks(report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("either permission or view-permission/buy-permission")));
   }

   @Test
   void invalidCategoryYamlDoesNotCrashDefaultSeeding() {
      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      assertDoesNotThrow(fileManager::loadDefaultShopConfigs);
   }

   private void writeRegistry(String content) throws Exception {
      Files.write(new File(this.dataFolder, "shops_registration.yml").toPath(), content.getBytes(StandardCharsets.UTF_8));
   }

   private void writeMainMenu(File packFolder, String content) throws Exception {
      Files.createDirectories(packFolder.toPath());
      Files.write(new File(packFolder, "main.yml").toPath(), content.getBytes(StandardCharsets.UTF_8));
   }

   private void writeCategory(File packFolder, String fileName) throws Exception {
      File categoriesDirectory = new File(packFolder, "categories");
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
