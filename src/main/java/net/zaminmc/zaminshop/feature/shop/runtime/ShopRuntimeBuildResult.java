package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.List;
import java.util.Set;

public final class ShopRuntimeBuildResult {
   private final List<ShopPackDefinition> shopPacks;
   private final Set<Shop> shops;
   private final ShopLoadReport report;

   public ShopRuntimeBuildResult(List<ShopPackDefinition> shopPacks, Set<Shop> shops, ShopLoadReport report) {
      this.shopPacks = shopPacks;
      this.shops = shops;
      this.report = report;
   }

   public List<ShopPackDefinition> getShopPacks() {
      return this.shopPacks;
   }

   public Set<Shop> getShops() {
      return this.shops;
   }

   public ShopLoadReport getReport() {
      return this.report;
   }
}
