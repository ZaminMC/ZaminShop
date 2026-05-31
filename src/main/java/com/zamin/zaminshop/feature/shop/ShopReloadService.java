package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.event.ShopsPostLoadEvent;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;

public class ShopReloadService {
   private final ZaminShopPlugin plugin;
   private final ShopManager shopManager;
   private final ShopDefinitionLoader definitionLoader;
   private final ShopItemLoader itemLoader;

   public ShopReloadService(ZaminShopPlugin plugin, ShopManager shopManager) {
      this.plugin = plugin;
      this.shopManager = shopManager;
      this.definitionLoader = new ShopDefinitionLoader();
      this.itemLoader = new ShopItemLoader(plugin);
   }

   public ShopLoadReport loadInto(Set<Shop> activeShops) {
      ShopLoadReport report = this.loadShops(activeShops, true);
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
      return report;
   }

   public ShopLoadReport validateOnly(Set<Shop> currentShops) {
      return this.loadShops(currentShops, false);
   }

   private ShopLoadReport loadShops(Set<Shop> targetShops, boolean activateLoadedShops) {
      ShopLoadReport report = new ShopLoadReport();
      Set<Shop> compiledShops = activateLoadedShops ? targetShops : new HashSet<Shop>();
      compiledShops.clear();
      Map<String, ShopConfigSource> loadedSources = new LinkedHashMap<String, ShopConfigSource>();
      this.shopManager.setShopPacks(this.plugin.getShopFileManager().getShopPacks(report));

      for(ShopConfigSource source : this.plugin.getShopFileManager().getShopSources(report)) {
         String shopId = source.getShopId();
         if (this.findShop(compiledShops, shopId) != null) {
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

      this.loadItems(compiledShops, loadedSources, report);
      if (activateLoadedShops) {
         report.logToConsole(this.plugin, false);
      }

      return report;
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

   private Shop findShop(Set<Shop> shops, String shopId) {
      for(Shop shop : shops) {
         if (shop.getId().equalsIgnoreCase(shopId)) {
            return shop;
         }
      }
      return null;
   }
}
