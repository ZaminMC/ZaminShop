package net.zaminmc.zaminshop.service.favorite;

public class FavoriteEntry {
   private final String shopId;
   private final String itemId;

   public FavoriteEntry(String shopId, String itemId) {
      this.shopId = shopId;
      this.itemId = itemId;
   }

   public String getShopId() {
      return this.shopId;
   }

   public String getItemId() {
      return this.itemId;
   }
}
