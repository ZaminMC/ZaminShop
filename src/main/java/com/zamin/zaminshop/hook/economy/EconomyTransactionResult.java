package com.zamin.zaminshop.hook.economy;

public class EconomyTransactionResult {
   private final boolean success;
   private final double beforeBalance;
   private final double afterBalance;
   private final double amount;
   private final String reason;
   private final Throwable error;

   private EconomyTransactionResult(boolean success, double beforeBalance, double afterBalance, double amount, String reason, Throwable error) {
      this.success = success;
      this.beforeBalance = beforeBalance;
      this.afterBalance = afterBalance;
      this.amount = amount;
      this.reason = reason;
      this.error = error;
   }

   public static EconomyTransactionResult success(double beforeBalance, double afterBalance, double amount) {
      return new EconomyTransactionResult(true, beforeBalance, afterBalance, amount, (String)null, (Throwable)null);
   }

   public static EconomyTransactionResult failure(double beforeBalance, double afterBalance, double amount, String reason) {
      return new EconomyTransactionResult(false, beforeBalance, afterBalance, amount, reason, (Throwable)null);
   }

   public static EconomyTransactionResult failure(double beforeBalance, double afterBalance, double amount, String reason, Throwable error) {
      return new EconomyTransactionResult(false, beforeBalance, afterBalance, amount, reason, error);
   }

   public boolean isSuccess() {
      return this.success;
   }

   public double getBeforeBalance() {
      return this.beforeBalance;
   }

   public double getAfterBalance() {
      return this.afterBalance;
   }

   public double getAmount() {
      return this.amount;
   }

   public String getReason() {
      return this.reason;
   }

   public Throwable getError() {
      return this.error;
   }
}
