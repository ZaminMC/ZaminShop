package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCatalog;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.Set;

public final class ShopRuntimeBuildResult {
   private final ShopCatalog catalog;
   private final Set<Shop> shops;
   private final ShopLoadReport report;

   public ShopRuntimeBuildResult(ShopCatalog catalog, Set<Shop> shops, ShopLoadReport report) {
      this.catalog = catalog;
      this.shops = shops;
      this.report = report;
   }

   public ShopCatalog getCatalog() {
      return this.catalog;
   }

   public Set<Shop> getShops() {
      return this.shops;
   }

   public ShopLoadReport getReport() {
      return this.report;
   }
}
