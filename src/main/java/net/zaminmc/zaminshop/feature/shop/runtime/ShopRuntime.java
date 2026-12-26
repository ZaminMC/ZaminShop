package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCatalog;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class ShopRuntime {
   private final Set<Shop> shops = new LinkedHashSet<Shop>();
   private ShopCatalog catalog;
   private final Map<String, String> shopByCommand = new LinkedHashMap<String, String>();
   private ShopLoadReport lastLoadReport = new ShopLoadReport();
   private boolean shopsLoaded;

   public Set<Shop> getShops() {
      return this.shops;
   }

   public ShopCatalog getCatalog() {
      return this.catalog;
   }

   public Map<String, String> getShopByCommand() {
      return this.shopByCommand;
   }

   public ShopLoadReport getLastLoadReport() {
      return this.lastLoadReport;
   }

   public void setLastLoadReport(ShopLoadReport lastLoadReport) {
      this.lastLoadReport = lastLoadReport == null ? new ShopLoadReport() : lastLoadReport;
   }

   public boolean isShopsLoaded() {
      return this.shopsLoaded;
   }

   public void setShopsLoaded(boolean shopsLoaded) {
      this.shopsLoaded = shopsLoaded;
   }

   public void replaceCatalog(ShopCatalog catalog) {
      this.catalog = catalog;
   }

   public void replaceShops(Set<Shop> shops) {
      this.shops.clear();
      if (shops != null) {
         this.shops.addAll(shops);
      }
   }

   public void replaceAll(ShopCatalog catalog, Set<Shop> shops, ShopLoadReport report) {
      this.replaceCatalog(catalog);
      this.replaceShops(shops);
      this.setLastLoadReport(report);
      this.shopsLoaded = true;
   }
}
