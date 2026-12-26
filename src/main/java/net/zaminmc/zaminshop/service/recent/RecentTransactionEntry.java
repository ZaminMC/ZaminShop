package net.zaminmc.zaminshop.service.recent;

public class RecentTransactionEntry {
   private final String shopId;
   private final String itemId;
   private final RecentTransactionAction action;
   private final int amount;
   private final double price;
   private final long timestamp;

   public RecentTransactionEntry(String shopId, String itemId, RecentTransactionAction action, int amount, double price, long timestamp) {
      this.shopId = shopId;
      this.itemId = itemId;
      this.action = action;
      this.amount = amount;
      this.price = price;
      this.timestamp = timestamp;
   }

   public String getShopId() {
      return this.shopId;
   }

   public String getItemId() {
      return this.itemId;
   }

   public RecentTransactionAction getAction() {
      return this.action;
   }

   public int getAmount() {
      return this.amount;
   }

   public double getPrice() {
      return this.price;
   }

   public long getTimestamp() {
      return this.timestamp;
   }
}
