package net.zaminmc.zaminshop.feature.shop.item;

public class ShopLink {
   private String shopId;
   private int page;

   public ShopLink(String shopId, int page) {
      this.setShopId(shopId);
      this.setPage(page);
   }

   public String getShopId() {
      return this.shopId;
   }

   public int getPage() {
      return this.page;
   }

   public void setShopId(String shopId) {
      this.shopId = normalizeShopId(shopId);
   }

   public void setPage(int page) {
      this.page = Math.max(1, page);
   }

   public boolean targets(String otherShopId, int otherPage) {
      String normalizedOtherShopId = normalizeShopId(otherShopId);
      return this.page == otherPage && this.shopId != null && this.shopId.equals(normalizedOtherShopId);
   }

   private static String normalizeShopId(String value) {
      return value == null ? null : value.trim().toLowerCase(java.util.Locale.ROOT);
   }
}


