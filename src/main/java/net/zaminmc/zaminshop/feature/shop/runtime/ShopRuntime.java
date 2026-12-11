package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ShopRuntime {
   private final Set<Shop> shops = new LinkedHashSet<Shop>();
   private final Map<String, ShopPackDefinition> shopPacksById = new LinkedHashMap<String, ShopPackDefinition>();
   private final Map<String, String> shopPackByCommand = new LinkedHashMap<String, String>();
   private final Map<String, String> shopByCommand = new LinkedHashMap<String, String>();
   private ShopLoadReport lastLoadReport = new ShopLoadReport();
   private boolean shopsLoaded;

   public Set<Shop> getShops() {
      return this.shops;
   }

   public Map<String, ShopPackDefinition> getShopPacksById() {
      return this.shopPacksById;
   }

   public Map<String, String> getShopPackByCommand() {
      return this.shopPackByCommand;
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

   public void replaceShopPacks(List<ShopPackDefinition> shopPacks) {
      this.shopPacksById.clear();
      if (shopPacks == null) {
         return;
      }

      for(ShopPackDefinition shopPack : shopPacks) {
         if (shopPack != null && shopPack.getId() != null) {
            this.shopPacksById.put(shopPack.getId().toLowerCase(java.util.Locale.ROOT), shopPack);
         }
      }
   }

   public void replaceShops(Set<Shop> shops) {
      this.shops.clear();
      if (shops != null) {
         this.shops.addAll(shops);
      }
   }

   public void replaceAll(List<ShopPackDefinition> shopPacks, Set<Shop> shops, ShopLoadReport report) {
      this.replaceShopPacks(shopPacks);
      this.replaceShops(shops);
      this.setLastLoadReport(report);
      this.shopsLoaded = true;
   }
}
