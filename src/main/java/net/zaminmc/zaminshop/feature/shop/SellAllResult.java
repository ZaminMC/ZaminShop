package net.zaminmc.zaminshop.feature.shop;

import java.util.Objects;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;

public class SellAllResult {
   private final ShopItem shopItem;
   private int quantity;
   private double price;

   public SellAllResult(ShopItem shopItem, int quantity, double price) {
      this.shopItem = shopItem;
      this.quantity = quantity;
      this.price = price;
   }

   public ShopItem getShopItem() {
      return this.shopItem;
   }

   public int getQuantity() {
      return this.quantity;
   }

   public void setQuantity(int quantity) {
      this.quantity = quantity;
   }

   public double getPrice() {
      return this.price;
   }

   public void setPrice(double price) {
      this.price = price;
   }

   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }

      if (!(other instanceof SellAllResult)) {
         return false;
      }

      SellAllResult result = (SellAllResult) other;
      return this.quantity == result.quantity
            && Double.compare(result.price, this.price) == 0
            && Objects.equals(this.shopItem, result.shopItem);
   }

   public int hashCode() {
      return Objects.hash(this.shopItem, this.quantity, this.price);
   }
}


