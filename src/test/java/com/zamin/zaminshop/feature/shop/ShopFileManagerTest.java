package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.bukkit.configuration.file.YamlConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopFileManagerTest {
   @TempDir
   File dataFolder;

   @Test
   void deluxeStyleShopFileUsesFilenameAsShopId() throws Exception {
      File categoriesDirectory = new File(this.dataFolder, "shops/default/categories");
      Files.createDirectories(categoriesDirectory.toPath());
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

      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      BConfig mainConfig = mock(BConfig.class);
      YamlConfiguration yamlConfiguration = new YamlConfiguration();
      yamlConfiguration.set("shops.default.folder", "default");
      yamlConfiguration.set("shops.default.file", "main.yml");
      when(plugin.getDataFolder()).thenReturn(this.dataFolder);
      when(plugin.getConfigMain()).thenReturn(mainConfig);
      when(mainConfig.getConfig()).thenReturn(yamlConfiguration);

      List<ShopConfigSource> sources = new ShopFileManager(plugin).getShopSources(new ShopLoadReport());

      assertEquals(1, sources.size());
      assertEquals("default:minerals", sources.get(0).getShopId());
   }
}
