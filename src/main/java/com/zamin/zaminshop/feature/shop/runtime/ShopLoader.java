package com.zamin.zaminshop.feature.shop.runtime;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopDefinitionLoader;
import com.zamin.zaminshop.feature.shop.ShopFileManager;
import com.zamin.zaminshop.feature.shop.ShopItemLoader;
import com.zamin.zaminshop.feature.shop.ShopLoadStats;
import com.zamin.zaminshop.feature.shop.ShopPackDefinition;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ShopLoader {
   private final ZaminShopPlugin plugin;
   private final ShopDefinitionLoader definitionLoader;
   private final ShopItemLoader itemLoader;
   private final ShopValidationService validationService;

   public ShopLoader(ZaminShopPlugin plugin, ShopDefinitionLoader definitionLoader, ShopItemLoader itemLoader, ShopValidationService validationService) {
      this.plugin = plugin;
      this.definitionLoader = definitionLoader;
      this.itemLoader = itemLoader;
      this.validationService = validationService;
   }

   public ShopRuntimeBuildResult prepareFullRuntime() {
      ShopLoadReport report = new ShopLoadReport();
      List<ShopPackDefinition> shopPacks = this.plugin.getShopFileManager().getShopPacks(report);
      Set<Shop> compiledShops = new LinkedHashSet<Shop>();
      Map<String, ShopConfigSource> loadedSources = new LinkedHashMap<String, ShopConfigSource>();

      for(ShopPackDefinition shopPack : shopPacks) {
         for(ShopConfigSource source : this.plugin.getShopFileManager().getCategorySources(shopPack, report)) {
            String shopId = source.getShopId();
            if (findShop(compiledShops, shopId) != null) {
               report.incrementSkippedShops();
               report.error(source.describe(""), "duplicate shop id '" + shopId + "', shop skipped.");
               continue;
            }

            try {
               Shop shop = this.definitionLoader.load(source, report);
               compiledShops.add(shop);
               loadedSources.put(shopId, source);
               report.incrementLoadedShops();
            } catch (RuntimeException exception) {
               report.incrementSkippedShops();
               report.error(source.describe(""), "shop not loaded: " + exception.getMessage());
            }
         }
      }

      loadItems(compiledShops, loadedSources, report);
      this.validationService.validateCommandMappings(compiledShops, shopPacks, report);
      return new ShopRuntimeBuildResult(shopPacks, compiledShops, report);
   }

   private void loadItems(Set<Shop> compiledShops, Map<String, ShopConfigSource> loadedSources, ShopLoadReport report) {
      int loadedItems = 0;
      int skippedItems = 0;
      for(Shop shop : compiledShops) {
         ShopConfigSource source = loadedSources.get(shop.getId());
         if (source == null) {
            continue;
         }

         ShopLoadStats stats = this.itemLoader.loadShopItems(shop, source, report, compiledShops);
         loadedItems += stats.getLoadedItems();
         skippedItems += stats.getSkippedItems();
      }

      report.addLoadedItems(loadedItems);
      report.addSkippedItems(skippedItems);
   }

   private Shop findShop(Set<Shop> compiledShops, String shopId) {
      if (shopId == null) {
         return null;
      }

      for(Shop shop : compiledShops) {
         if (shop != null && shopId.equalsIgnoreCase(shop.getId())) {
            return shop;
         }
      }

      return null;
   }
}
