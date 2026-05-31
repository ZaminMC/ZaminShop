package com.zamin.zaminshop.feature.shop;

final class ShopLoadStats {
   private int loadedItems;
   private int skippedItems;

   void markLoaded(int amount) {
      this.loadedItems += amount;
   }

   void markSkipped() {
      this.skippedItems++;
   }

   int getLoadedItems() {
      return this.loadedItems;
   }

   int getSkippedItems() {
      return this.skippedItems;
   }
}
