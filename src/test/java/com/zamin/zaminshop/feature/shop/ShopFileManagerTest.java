package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
   }

   @Test
   void deluxeStyleShopFileUsesFilenameAsShopId() throws Exception {
      File categoriesDirectory = new File(this.dataFolder, "shops/default/categories");
      Files.createDirectories(categoriesDirectory.toPath());
      Files.createDirectories(new File(this.dataFolder, "shops/default").toPath());
      Files.writeString(new File(this.dataFolder, "shops/default/main.yml").toPath(),
         "menu_title: '&8Default'\nitems: {}\n",
         StandardCharsets.UTF_8);
      Files.writeString(new File(categoriesDirectory, "minerals.yml").toPath(),
         "menu_title: '&8Minerals'\n" +
            "items:\n" +
            "  diamond:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: DIAMOND\n" +
            "    amount: 1\n" +
            "    buy-price: 100\n" +
            "    sell-price: 10\n" +
            "    slot: 10\n",
         StandardCharsets.UTF_8);

      this.yamlConfiguration.set("shops.default.folder", "default");
      this.yamlConfiguration.set("shops.default.file", "main.yml");

      List<ShopConfigSource> sources = new ShopFileManager(this.plugin).getShopSources(new ShopLoadReport());

      assertEquals(1, sources.size());
      assertEquals("default:minerals", sources.get(0).getShopId());
   }

   @Test
   void disabledPackIsIgnored() throws Exception {
      File enabledFolder = new File(this.dataFolder, "shops/enabled-pack");
      Files.createDirectories(new File(enabledFolder, "categories").toPath());
      Files.writeString(new File(enabledFolder, "main.yml").toPath(), "menu_title: '&8Enabled'\nitems: {}\n", StandardCharsets.UTF_8);
      File disabledFolder = new File(this.dataFolder, "shops/disabled-pack");
      Files.createDirectories(new File(disabledFolder, "categories").toPath());
      Files.writeString(new File(disabledFolder, "main.yml").toPath(), "menu_title: '&8Disabled'\nitems: {}\n", StandardCharsets.UTF_8);

      this.yamlConfiguration.set("shops.enabled.folder", "enabled-pack");
      this.yamlConfiguration.set("shops.enabled.file", "main.yml");
      this.yamlConfiguration.set("shops.enabled.enabled", true);
      this.yamlConfiguration.set("shops.disabled.folder", "disabled-pack");
      this.yamlConfiguration.set("shops.disabled.file", "main.yml");
      this.yamlConfiguration.set("shops.disabled.enabled", false);

      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(new ShopLoadReport());

      assertEquals(1, packs.size());
      assertEquals("enabled", packs.get(0).getId());
   }

   @Test
   void packMissingMainFileIsSkippedWithWarning() throws Exception {
      File missingMainFolder = new File(this.dataFolder, "shops/broken-pack/categories");
      Files.createDirectories(missingMainFolder.toPath());
      this.yamlConfiguration.set("shops.broken.folder", "broken-pack");
      this.yamlConfiguration.set("shops.broken.file", "main.yml");

      ShopLoadReport report = new ShopLoadReport();
      List<ShopPackDefinition> packs = new ShopFileManager(this.plugin).getShopPacks(report);

      assertTrue(packs.isEmpty() || packs.stream().noneMatch(pack -> "broken".equals(pack.getId())));
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("missing main.yml")));
   }
}
