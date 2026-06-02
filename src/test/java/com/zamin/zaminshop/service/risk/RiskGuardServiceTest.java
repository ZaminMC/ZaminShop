package com.zamin.zaminshop.service.risk;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RiskGuardServiceTest {
   @TempDir
   Path dataFolder;

   @BeforeEach
   void configureRiskGuard() {
      Settings.riskGuardEnabled = true;
      Settings.riskGuardBlockCriticalShops = true;
      Settings.riskGuardAllowSellHigherThanBuy = false;
      Settings.riskGuardMaxSellBuyRatio = 0.8D;
   }

   @Test
   void ignoresDisabledBuyOrSellDirections() throws Exception {
      RiskGuardService service = new RiskGuardService(this.plugin());

      this.inspect(service, this.item(50.0D, -1.0D));
      this.inspect(service, this.item(50.0D, 0.0D));
      this.inspect(service, this.item(-1.0D, 5.0D));
      this.inspect(service, this.item(0.0D, 5.0D));

      assertEquals(0, service.getFindings().size());
   }

   @Test
   void flagsPositiveSellPriceAbovePositiveBuyPrice() throws Exception {
      RiskGuardService service = new RiskGuardService(this.plugin());

      this.inspect(service, this.item(5.0D, 50.0D));

      assertEquals(1, service.getFindings().size());
   }

   @Test
   void flagsCrossCategoryCraftingArbitrageFromBuyItem() throws Exception {
      RiskGuardService service = new RiskGuardService(this.plugin());
      ShopItem diamondBlock = this.item("blocks", "diamond_block", Material.DIAMOND_BLOCK, 50.0D, 0.0D, 1);
      ShopItem diamond = this.item("gems", "diamond", Material.DIAMOND, 0.0D, 100.0D, 1);

      this.inspectCrossShopConversions(service, Arrays.asList(diamondBlock.getShop(), diamond.getShop()));

      assertEquals(1, service.getFindings().size());
      assertEquals(true, service.isItemBlocked(diamondBlock));
      assertEquals(false, service.isItemBlocked(diamond));
   }

   private void inspect(RiskGuardService service, ShopItem item) throws Exception {
      Method method = RiskGuardService.class.getDeclaredMethod("inspectItem", ShopItem.class);
      method.setAccessible(true);
      method.invoke(service, item);
   }

   private void inspectCrossShopConversions(RiskGuardService service, Iterable<Shop> shops) throws Exception {
      Method method = RiskGuardService.class.getDeclaredMethod("inspectCrossShopConversions", java.util.Collection.class);
      method.setAccessible(true);
      java.util.List<Shop> shopList = new java.util.ArrayList<Shop>();
      for(Shop shop : shops) {
         shopList.add(shop);
      }
      method.invoke(service, shopList);
   }

   private ZaminShopPlugin plugin() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(new File(this.dataFolder.toFile(), "plugin"));
      return plugin;
   }

   private ShopItem item(double buyPrice, double sellPrice) {
      return this.item("blocks", "1", Material.STONE, buyPrice, sellPrice, 1);
   }

   private ShopItem item(String shopId, String itemId, Material material, double buyPrice, double sellPrice, int quantity) {
      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn(shopId);

      ShopItem item = mock(ShopItem.class);
      when(item.getShop()).thenReturn(shop);
      when(item.getId()).thenReturn(itemId);
      when(item.getType()).thenReturn(ShopItemType.ITEM);
      when(item.getBuyPrice()).thenReturn(buyPrice);
      when(item.getSellPrice()).thenReturn(sellPrice);
      when(item.getItem()).thenReturn(new ItemStack(material, 1));
      when(item.getBuyPriceForAmount(org.mockito.ArgumentMatchers.anyInt())).thenAnswer(invocation -> buyPrice * invocation.getArgument(0, Integer.class));
      when(item.getSellPriceForAmount(org.mockito.ArgumentMatchers.anyInt())).thenAnswer(invocation -> sellPrice * invocation.getArgument(0, Integer.class));
      when(shop.getShopItems()).thenReturn(java.util.Collections.singletonList(item));
      return item;
   }
}
