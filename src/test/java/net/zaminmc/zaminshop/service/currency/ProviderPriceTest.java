package net.zaminmc.zaminshop.service.currency;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.service.economy.EconomyType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProviderPriceTest {
   @Test
   void providerPricesOverrideLegacyPricesWithoutEnablingMissingActions() {
      Shop shop = new Shop("survival:blocks", "Blocks", 54, EconomyType.VAULT, Collections.<String>emptyList(), Collections.<String>emptyList());
      ShopItem item = new ShopItem(shop, "stone", ShopItemType.ITEM, new ItemStack(Material.STONE), false, false, 1, 50.0D, 20.0D, 1);
      Map<String, ProviderPrice> prices = new LinkedHashMap<String, ProviderPrice>();
      prices.put("vault", new ProviderPrice(12.5D, 0.0D));
      prices.put("playerpoints", new ProviderPrice(30.0D, 8.0D));
      item.setProviderPrices(prices);

      assertEquals(12.5D, item.getBuyPrice("vault"));
      assertEquals(0.0D, item.getSellPrice("vault"));
      assertEquals(30.0D, item.getBuyPrice("playerpoints"));
      assertEquals(8.0D, item.getSellPrice("playerpoints"));
      assertEquals(0.0D, item.getBuyPrice("unknown"));
   }

   @Test
   void legacyPricesRemainAvailableWhenNoProviderPricesExist() {
      Shop shop = new Shop("survival:blocks", "Blocks", 54, EconomyType.VAULT, Collections.<String>emptyList(), Collections.<String>emptyList());
      ShopItem item = new ShopItem(shop, "stone", ShopItemType.ITEM, new ItemStack(Material.STONE), false, false, 1, 50.0D, 20.0D, 1);

      assertEquals(50.0D, item.getBuyPrice("vault"));
      assertEquals(20.0D, item.getSellPrice("vault"));
   }
}
