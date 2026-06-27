package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.io.File;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopFileManagerTest {
   @TempDir
   File dataFolder;
   private ZaminShopPlugin plugin;
   private BConfig mainConfig;
   private YamlConfiguration yamlConfiguration;

   @BeforeEach
   void setUp() {
      this.plugin = mock(ZaminShopPlugin.class);
      this.mainConfig = mock(BConfig.class);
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

   private void writePackMain(File packFolder, String content) throws Exception {
      Files.createDirectories(packFolder.toPath());
      Files.write(new File(packFolder, "main.yml").toPath(), content.getBytes(StandardCharsets.UTF_8));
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

   @Test
   void deluxeStyleShopFileUsesFilenameAsShopId() throws Exception {
      File categoriesDirectory = new File(this.dataFolder, "shops/packs/default/categories");
      Files.createDirectories(categoriesDirectory.toPath());
      this.writePackMain(new File(this.dataFolder, "shops/packs/default"),
         "enabled: true\n" +
            "shop_name: 'Default'\n" +
            "menu_title: '&8Default'\n" +
            "items: {}\n");
      Files.write(new File(categoriesDirectory, "minerals.yml").toPath(),
         ("menu_title: '&8Minerals'\n" +
            "items:\n" +
            "  diamond:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: DIAMOND\n" +
            "    amount: 1\n" +
            "    buy-price: 100\n" +
            "    sell-price: 10\n" +
            "    slot: 10\n").getBytes(StandardCharsets.UTF_8));

      List<ShopConfigSource> sources = new ShopFileManager(this.plugin).getShopSources(new ShopLoadReport());

      assertEquals(1, sources.size());
      assertEquals("default:minerals", sources.get(0).getShopId());
   }

   @Test
   void disabledPackIsIgnored() throws Exception {
      File enabledFolder = new File(this.dataFolder, "shops/packs/enabled-pack");
      Files.createDirectories(new File(enabledFolder, "categories").toPath());
      this.writePackMain(enabledFolder,
         "enabled: true\n" +
            "shop_name: 'Enabled Pack'\n" +
            "menu_title: '&8Enabled'\n" +
            "items: {}\n");
      File disabledFolder = new File(this.dataFolder, "shops/packs/disabled-pack");
      Files.createDirectories(new File(disabledFolder, "categories").toPath());
      this.writePackMain(disabledFolder,
         "enabled: false\n" +
            "shop_name: 'Disabled Pack'\n" +
            "menu_title: '&8Disabled'\n" +
            "items: {}\n");

      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(new ShopLoadReport());

      assertEquals(1, packs.size());
      assertEquals("enabled-pack", packs.get(0).getId());
      assertEquals("Enabled Pack", packs.get(0).getDisplayName());
   }

   @Test
   void packMissingMainFileIsSkippedWithWarning() throws Exception {
      File missingMainFolder = new File(this.dataFolder, "shops/packs/broken-pack/categories");
      Files.createDirectories(missingMainFolder.toPath());

      ShopLoadReport report = new ShopLoadReport();
      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(report);

      assertTrue(packs.isEmpty() || packs.stream().noneMatch(pack -> "broken-pack".equals(pack.getId())));
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("missing main.yml")));
   }

   @Test
   void missingShopsSectionDoesNotFallBackToDefaultPack() {
      ShopLoadReport report = new ShopLoadReport();

      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(report);

      assertTrue(packs.isEmpty());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("no shop packs were found")));
   }

   @Test
   void emptyShopsDirectorySeedsDefaultPack() {
      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      fileManager.loadDefaultShopConfigs();

      assertTrue(new File(this.dataFolder, "shops/packs/survival_shop/main.yml").isFile());
      assertTrue(new File(this.dataFolder, "shops/packs/survival_shop/categories/building_blocks.yml").isFile());
   }

   @Test
   void existingCategoryFilesAreNotRewritten() throws Exception {
      File categoriesDirectory = new File(this.dataFolder, "shops/packs/survival_shop/categories");
      Files.createDirectories(categoriesDirectory.toPath());
      this.writePackMain(new File(this.dataFolder, "shops/packs/survival_shop"),
         "enabled: true\n" +
            "shop_name: 'Survival Shop'\n" +
            "menu_title: '&8Survival'\n" +
            "items: {}\n");
      Files.write(new File(categoriesDirectory, "blocks.yml").toPath(),
         ("menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  balance:\n" +
            "    type: CUSTOM\n" +
            "    material: EMERALD\n" +
            "    slot: 53\n" +
            "    display-name: '&aBalance'\n" +
            "    lore:\n" +
            "      - '&7Balance: &a%zaminshop_balance%'\n").getBytes(StandardCharsets.UTF_8));

      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      fileManager.loadDefaultShopConfigs();

      YamlConfiguration installedConfiguration = YamlConfiguration.loadConfiguration(new File(categoriesDirectory, "blocks.yml"));
      assertTrue(installedConfiguration.isConfigurationSection("items.balance"));
   }

   @Test
   void invalidCategoryYamlDoesNotCrashBundledItemSanitizer() throws Exception {
      File categoriesDirectory = new File(this.dataFolder, "shops/packs/broken_pack/categories");
      Files.createDirectories(categoriesDirectory.toPath());
      this.writePackMain(new File(this.dataFolder, "shops/packs/broken_pack"),
         "enabled: true\n" +
            "shop_name: 'Broken Pack'\n" +
            "menu_title: '&8Broken'\n" +
            "items: {}\n");
      Files.write(new File(categoriesDirectory, "broken.yml").toPath(),
         ("menu_title: '&8Broken'\n" +
            "items:\n" +
            "  filler:\n" +
            "    type: CUSTOM\n" +
            "    material: STONE\n" +
            "    slot: 10\n" +
            "  :\n").getBytes(StandardCharsets.UTF_8));

      ShopFileManager fileManager = new ShopFileManager(this.plugin);
      assertDoesNotThrow(fileManager::loadDefaultShopConfigs);
   }

   @Test
   void packSpecificSharedMenuSelectionsAreReadFromMainFile() throws Exception {
      File packFolder = new File(this.dataFolder, "shops/packs/custom-pack");
      Files.createDirectories(new File(packFolder, "categories").toPath());
      this.writePackMain(
         packFolder,
         "enabled: true\n"
            + "shop_name: 'Custom Pack'\n"
            + "menu_title: '&8Custom'\n"
            + "amount-selector: 'compact.yml'\n"
            + "bulk-buy: 'bulk-buy-alt.yml'\n"
            + "bulk-sell: 'bulk-sell-alt.yml'\n"
            + "purchase-confirmation: 'confirm-alt.yml'\n"
            + "items: {}\n"
      );

      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(new ShopLoadReport());

      assertEquals(1, packs.size());
      assertEquals("compact.yml", packs.get(0).getAmountSelectorFileName());
      assertEquals("bulk-buy-alt.yml", packs.get(0).getBulkBuyFileName());
      assertEquals("bulk-sell-alt.yml", packs.get(0).getBulkSellFileName());
      assertEquals("confirm-alt.yml", packs.get(0).getPurchaseConfirmationFileName());
   }
}
