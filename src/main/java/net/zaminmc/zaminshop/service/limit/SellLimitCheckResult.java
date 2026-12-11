package net.zaminmc.zaminshop.service.limit;

public class SellLimitCheckResult {
   private final boolean allowed;
   private final String period;
   private final double remainingMoney;
   private final int remainingItems;
   private final String reason;

   private SellLimitCheckResult(boolean allowed, String period, double remainingMoney, int remainingItems, String reason) {
      this.allowed = allowed;
      this.period = period;
      this.remainingMoney = remainingMoney;
      this.remainingItems = remainingItems;
      this.reason = reason;
   }

   public static SellLimitCheckResult allowed() {
      return new SellLimitCheckResult(true, "", -1.0D, -1, "");
   }

   public static SellLimitCheckResult blocked(String period, double remainingMoney, int remainingItems, String reason) {
      return new SellLimitCheckResult(false, period, remainingMoney, remainingItems, reason);
   }

   public boolean isAllowed() {
      return this.allowed;
   }

   public String getPeriod() {
      return this.period;
   }

   public double getRemainingMoney() {
      return this.remainingMoney;
   }

   public int getRemainingItems() {
      return this.remainingItems;
   }

   public String getReason() {
      return this.reason;
   }
}
