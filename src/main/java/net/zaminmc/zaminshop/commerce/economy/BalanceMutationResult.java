package net.zaminmc.zaminshop.commerce.economy;

import net.zaminmc.zaminshop.commerce.money.CommerceMoney;

/**
 * Result of one durable internal balance mutation.
 */
public final class BalanceMutationResult {
   private final boolean successful;
   private final CommerceMoney balanceBefore;
   private final CommerceMoney balanceAfter;
   private final String failureReason;

   private BalanceMutationResult(boolean successful, CommerceMoney balanceBefore, CommerceMoney balanceAfter, String failureReason) {
      this.successful = successful;
      this.balanceBefore = balanceBefore;
      this.balanceAfter = balanceAfter;
      this.failureReason = failureReason;
   }

   public static BalanceMutationResult success(CommerceMoney before, CommerceMoney after) {
      return new BalanceMutationResult(true, before, after, null);
   }

   public static BalanceMutationResult failure(CommerceMoney balance, String reason) {
      return new BalanceMutationResult(false, balance, balance, reason);
   }

   public boolean isSuccessful() {
      return this.successful;
   }

   public CommerceMoney getBalanceBefore() {
      return this.balanceBefore;
   }

   public CommerceMoney getBalanceAfter() {
      return this.balanceAfter;
   }

   public String getFailureReason() {
      return this.failureReason;
   }
}
