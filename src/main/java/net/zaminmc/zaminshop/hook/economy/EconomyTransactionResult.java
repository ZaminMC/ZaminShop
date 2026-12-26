package net.zaminmc.zaminshop.hook.economy;

public class EconomyTransactionResult {
   private final boolean success;
   private final double beforeBalance;
   private final double afterBalance;
   private final double amount;
   private final String reason;
   private final Throwable error;
    private final String providerId;
    private final String currencyId;
    private final boolean retryable;

   private EconomyTransactionResult(boolean success, double beforeBalance, double afterBalance, double amount, String reason, Throwable error, String providerId, String currencyId, boolean retryable) {
      this.success = success;
      this.beforeBalance = beforeBalance;
      this.afterBalance = afterBalance;
      this.amount = amount;
      this.reason = reason;
      this.error = error;
      this.providerId = providerId == null ? "" : providerId;
      this.currencyId = currencyId == null ? "" : currencyId;
      this.retryable = retryable;
   }

   public static EconomyTransactionResult success(double beforeBalance, double afterBalance, double amount) {
      return new EconomyTransactionResult(true, beforeBalance, afterBalance, amount, (String)null, (Throwable)null, "", "", false);
   }

   public static EconomyTransactionResult failure(double beforeBalance, double afterBalance, double amount, String reason) {
      return new EconomyTransactionResult(false, beforeBalance, afterBalance, amount, reason, (Throwable)null, "", "", false);
   }

   public static EconomyTransactionResult failure(double beforeBalance, double afterBalance, double amount, String reason, Throwable error) {
      return new EconomyTransactionResult(false, beforeBalance, afterBalance, amount, reason, error, "", "", false);
   }

   public EconomyTransactionResult withContext(String providerId, String currencyId, boolean retryable) {
      return new EconomyTransactionResult(this.success, this.beforeBalance, this.afterBalance, this.amount, this.reason, this.error, providerId, currencyId, retryable);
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

   public String getProviderId() {
      return this.providerId;
   }

   public String getCurrencyId() {
      return this.currencyId;
   }

   public boolean isRetryable() {
      return this.retryable;
   }
}
