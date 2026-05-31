package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.gui.click.GuiClickActions;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import java.io.StringReader;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ShopItemLoaderTest {
   @Test
   void missingSellPriceDisablesSellingWithoutNegativeConfigValue() throws Exception {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "buy-price: 50\n"));
      Method method = ShopItemLoader.class.getDeclaredMethod("readOptionalPrice", org.bukkit.configuration.ConfigurationSection.class, String.class, String.class, ShopLoadReport.class);
      method.setAccessible(true);

      Double buyPrice = (Double)method.invoke(new ShopItemLoader(mock(ZaminShopPlugin.class)), yaml, "buy-price", "buy-price", new ShopLoadReport());
      Double sellPrice = (Double)method.invoke(new ShopItemLoader(mock(ZaminShopPlugin.class)), yaml, "sell-price", "sell-price", new ShopLoadReport());

      assertEquals(50.0D, buyPrice);
      assertEquals(0.0D, sellPrice);
   }

   @Test
   void numericItemIdsAreRejected() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  1:\n" +
            "    type: SHOP_ITEM\n" +
            "    material: STONE\n" +
            "    amount: 1\n" +
            "    buy-price: 10\n" +
            "    slot: 10\n"));
      Shop shop = newShop("blocks");
      ShopLoadStats stats = new ShopItemLoader(mock(ZaminShopPlugin.class)).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(1, stats.getSkippedItems());
   }

   @Test
   void priceScalingUsesConfiguredQuantityNotDisplayAmount() {
      Shop shop = newShop("blocks");
      ShopItem item = new ShopItem(shop, "stone", ShopItemType.ITEM, new ItemStack(Material.STONE, 1), false, false, 1, 50.0D, 10.0D, 64);

      assertEquals(50.0D, item.getBuyPriceForAmount(64));
      assertEquals(25.0D, item.getBuyPriceForAmount(32));
      assertEquals(10.0D, item.getSellPriceForAmount(64));
      assertEquals(5.0D, item.getSellPriceForAmount(32));
   }

   @Test
   void menuOnlyCategoryControlsAreIgnoredByTransactionalShopItemLoader() {
      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new StringReader(
         "menu_title: '&8Blocks'\n" +
            "items:\n" +
            "  back:\n" +
            "    type: BACK\n" +
            "    material: BARRIER\n" +
            "    slot: 49\n" +
            "  next-page:\n" +
            "    type: NEXT_PAGE\n" +
            "    material: ARROW\n" +
            "    slot: 50\n"));
      Shop shop = newShop("blocks");
      ShopLoadStats stats = new ShopItemLoader(mock(ZaminShopPlugin.class)).loadShopItems(shop, source(yaml), new ShopLoadReport(), Collections.singleton(shop));

      assertEquals(0, stats.getLoadedItems());
      assertEquals(0, stats.getSkippedItems());
      assertTrue(shop.getShopItems().isEmpty());
   }

   private static Shop newShop(String id) {
      return new Shop(id, id, new HashMap<>(), 54, null, new ItemStack(Material.AIR), new GuiClickActions(), Collections.emptyList(), Collections.emptyList());
   }

   private static ShopConfigSource source(YamlConfiguration yaml) {
      return new ShopConfigSource(null, "shops/test.yml", "", yaml, "test");
   }
}
