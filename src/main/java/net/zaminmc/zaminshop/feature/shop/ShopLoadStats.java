package net.zaminmc.zaminshop.feature.shop;

public final class ShopLoadStats {
   private int loadedItems;
   private int skippedItems;

   public void markLoaded(int amount) {
      this.loadedItems += amount;
   }

   public void markSkipped() {
      this.skippedItems++;
   }

   public int getLoadedItems() {
      return this.loadedItems;
   }

   public int getSkippedItems() {
      return this.skippedItems;
   }
}
