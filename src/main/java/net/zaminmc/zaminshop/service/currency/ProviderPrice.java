package net.zaminmc.zaminshop.service.currency;

/**
 * Optional buy and sell prices for one currency provider.
 */
public final class ProviderPrice {
   private final double buyPrice;
   private final double sellPrice;

   public ProviderPrice(double buyPrice, double sellPrice) {
      this.buyPrice = buyPrice;
      this.sellPrice = sellPrice;
   }

   public double getBuyPrice() {
      return this.buyPrice;
   }

   public double getSellPrice() {
      return this.sellPrice;
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }
      if (!(other instanceof ProviderPrice)) {
         return false;
      }
      ProviderPrice price = (ProviderPrice)other;
      return Double.compare(this.buyPrice, price.buyPrice) == 0
            && Double.compare(this.sellPrice, price.sellPrice) == 0;
   }

   @Override
   public int hashCode() {
      long buyBits = Double.doubleToLongBits(this.buyPrice);
      long sellBits = Double.doubleToLongBits(this.sellPrice);
      int result = (int)(buyBits ^ buyBits >>> 32);
      return 31 * result + (int)(sellBits ^ sellBits >>> 32);
   }
}
