package net.zaminmc.zaminshop.service.overwatcher;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OverwatcherServiceTest {
   @TempDir
   Path dataFolder;

   @BeforeEach
   void configureOverwatcher() {
      Settings.overwatcherEnabled = true;
      Settings.overwatcherBlockCriticalShops = true;
      Settings.overwatcherAllowSellHigherThanBuy = false;
      Settings.overwatcherMaxSellBuyRatio = 0.8D;
      Settings.currencySafetyEnabled = true;
      Settings.currencySafetyDecimalPlaces = 2;
      Settings.currencySafetyMinimumTransactionValue = 0.01D;
      Settings.currencySafetyMaxTransactionValue = 1_000_000_000.0D;
      Settings.currencySafetyBlockNaNInfinity = true;
      Settings.currencySafetyRejectPricesWithTooManyDecimals = false;
   }

   @Test
   void ignoresDisabledBuyOrSellDirections() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());

      this.inspect(service, this.item(50.0D, -1.0D));
      this.inspect(service, this.item(50.0D, 0.0D));
      this.inspect(service, this.item(-1.0D, 5.0D));
      this.inspect(service, this.item(0.0D, 5.0D));

      assertEquals(0, service.getFindings().size());
   }

   @Test
   void flagsPositiveSellPriceAbovePositiveBuyPrice() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());

      this.inspect(service, this.item(5.0D, 50.0D));

      assertEquals(1, service.getFindings().size());
   }

   @Test
   void flagsCrossCategoryCraftingArbitrageFromBuyItem() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());
      ShopItem diamondBlock = this.item("blocks", "diamond_block", Material.DIAMOND_BLOCK, 50.0D, 0.0D, 1);
      ShopItem diamond = this.item("gems", "diamond", Material.DIAMOND, 0.0D, 100.0D, 1);

      this.inspectCrossShopConversions(service, Arrays.asList(diamondBlock.getShop(), diamond.getShop()));

      assertEquals(1, service.getFindings().size());
      assertEquals(true, service.isItemBlocked(diamondBlock));
      assertEquals(true, service.isItemBlocked(diamond));
      assertTrue(service.isShopBlocked(diamondBlock.getShop()));
      assertEquals(service.getItemBlocker(diamondBlock), service.getFirstShopBlocker(diamondBlock.getShop()));
   }

   @Test
   void confirmingFindingUnblocksEveryRelatedListing() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());
      ShopItem diamondBlock = this.item("blocks", "diamond_block", Material.DIAMOND_BLOCK, 50.0D, 0.0D, 1);
      ShopItem diamond = this.item("gems", "diamond", Material.DIAMOND, 0.0D, 100.0D, 1);
      this.inspectCrossShopConversions(service, Arrays.asList(diamondBlock.getShop(), diamond.getShop()));
      String findingId = service.getFindings().iterator().next().getFindingId();

      assertTrue(service.confirm(findingId.toLowerCase(java.util.Locale.ROOT)));

      assertEquals(false, service.isItemBlocked(diamondBlock));
      assertEquals(false, service.isItemBlocked(diamond));
   }

   @Test
   void flagsSameItemArbitrageAcrossDifferentPacks() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());
      ShopItem cheapLapis = this.item("survival:ores", "lapis_buy", Material.LAPIS_LAZULI, 50.0D, 0.0D, 1, (short)0);
      ShopItem expensiveLapis = this.item("skyblock:minerals", "lapis_sell", Material.LAPIS_LAZULI, 0.0D, 100.0D, 1, (short)0);

      this.inspectDirectSellArbitrage(service, Arrays.asList(cheapLapis.getShop(), expensiveLapis.getShop()));

      assertEquals(1, service.getFindings().size());
      assertTrue(service.isItemBlocked(cheapLapis));
      assertEquals(true, service.isItemBlocked(expensiveLapis));
   }

   @Test
   void ignoresDuplicateListingsThatDoNotCreateProfit() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());
      ShopItem source = this.item("survival:ores", "lapis_buy", Material.LAPIS_LAZULI, 50.0D, 0.0D, 1, (short)0);
      ShopItem target = this.item("survival:decor", "lapis_sell", Material.LAPIS_LAZULI, 0.0D, 50.0D, 1, (short)0);

      this.inspectDirectSellArbitrage(service, Arrays.asList(source.getShop(), target.getShop()));

      assertEquals(0, service.getFindings().size());
   }

   @Test
   void ignoresCraftingConversionsThatStopBeingProfitableAfterTransactionRounding() throws Exception {
      OverwatcherService service = new OverwatcherService(this.plugin());
      ShopItem diamondBlock = this.item("survival:blocks", "diamond_block", Material.DIAMOND_BLOCK, 50.0D, 0.0D, 1);
      ShopItem diamond = this.item("survival:gems", "diamond", Material.DIAMOND, 0.0D, 5.556D, 1);

      this.inspectCrossShopConversions(service, Arrays.asList(diamondBlock.getShop(), diamond.getShop()));

      assertEquals(0, service.getFindings().size());
   }

   private void inspect(OverwatcherService service, ShopItem item) throws Exception {
      Method method = OverwatcherService.class.getDeclaredMethod("inspectItem", ShopItem.class);
      method.setAccessible(true);
      method.invoke(service, item);
   }

   private void inspectCrossShopConversions(OverwatcherService service, Iterable<Shop> shops) throws Exception {
      Method method = OverwatcherService.class.getDeclaredMethod("inspectCrossShopConversions", java.util.Collection.class);
      method.setAccessible(true);
      java.util.List<Shop> shopList = new java.util.ArrayList<Shop>();
      for(Shop shop : shops) {
         shopList.add(shop);
      }
      method.invoke(service, shopList);
   }

   private void inspectDirectSellArbitrage(OverwatcherService service, Iterable<Shop> shops) throws Exception {
      Method method = OverwatcherService.class.getDeclaredMethod("inspectDirectSellArbitrage", java.util.Collection.class);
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
      return this.item(shopId, itemId, material, buyPrice, sellPrice, quantity, (short)0);
   }

   private ShopItem item(String shopId, String itemId, Material material, double buyPrice, double sellPrice, int quantity, short durability) {
      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn(shopId);

      ShopItem item = mock(ShopItem.class);
      when(item.getShop()).thenReturn(shop);
      when(item.getId()).thenReturn(itemId);
      when(item.getType()).thenReturn(ShopItemType.ITEM);
      when(item.getBuyPrice()).thenReturn(buyPrice);
      when(item.getSellPrice()).thenReturn(sellPrice);
      ItemStack configuredStack = mock(ItemStack.class);
      when(configuredStack.getType()).thenReturn(material);
      when(configuredStack.getDurability()).thenReturn(durability);
      when(item.getItem()).thenReturn(configuredStack);
      when(item.getOriginalStackSize()).thenReturn(quantity);
      when(item.getBuyPriceForAmount(org.mockito.ArgumentMatchers.anyInt())).thenAnswer(invocation -> buyPrice * invocation.getArgument(0, Integer.class));
      when(item.getSellPriceForAmount(org.mockito.ArgumentMatchers.anyInt())).thenAnswer(invocation -> sellPrice * invocation.getArgument(0, Integer.class));
      when(shop.getShopItems()).thenReturn(java.util.Collections.singletonList(item));
      when(shop.findShopItem(org.mockito.ArgumentMatchers.any(ItemStack.class), org.mockito.ArgumentMatchers.eq(true))).thenAnswer(invocation -> {
         ItemStack candidate = invocation.getArgument(0, ItemStack.class);
         ItemStack configured = item.getItem();
         if (candidate == null || configured == null) {
            return null;
         }

         return candidate.getType() == configured.getType() && candidate.getDurability() == configured.getDurability() && sellPrice > 0.0D ? item : null;
      });
      return item;
   }
}
