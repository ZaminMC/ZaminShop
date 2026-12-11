package net.zaminmc.zaminshop.hook.economy;

import java.util.concurrent.CompletableFuture;
import org.bukkit.entity.Player;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;

public abstract class EconomyProvider {
   private static final double EPSILON = 1.0E-6D;
   protected String currencyPrefix = "";
   protected String currencySuffix = "";

   public String getCurrencyPrefix() {
      return this.currencyPrefix;
   }

   public void setCurrencyPrefix(String currencyPrefix) {
      this.currencyPrefix = currencyPrefix;
   }

   public String getCurrencySuffix() {
      return this.currencySuffix;
   }

   public void setCurrencySuffix(String currencySuffix) {
      this.currencySuffix = currencySuffix;
   }

   public abstract String getName();

   public String getId() {
      return EconomyProviderIds.normalize(this.getName());
   }

   public boolean isReady() {
      return true;
   }

   public String explainStatus() {
      return "";
   }

   public boolean supportsCurrency(String currencyId) {
      return true;
   }

   public abstract double getBalance(Player player);

   /**
    * Resolves a balance for asynchronous commerce callers.
    *
    * <p>Legacy providers complete immediately and must be invoked from a thread
    * accepted by their backing API. Database-backed providers override this
    * method so callers never block a server thread.</p>
    *
    * @param player account owner
    * @return future containing the current balance
    */
   public CompletableFuture<Double> getBalanceAsync(Player player) {
      return CompletableFuture.completedFuture(this.getBalance(player));
   }

   public EconomyTransactionResult deposit(Player player, double amount) {
      if (player == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player is null");
      }

      if (!Double.isFinite(amount) || amount < 0.0D) {
         double balance = this.sanitizeBalance(this.getBalance(player));
         return EconomyTransactionResult.failure(balance, balance, amount, "deposit amount is invalid");
      }

      double balanceBefore = this.sanitizeBalance(this.getBalance(player));
      try {
         this.depositInternal(player, amount);
      } catch (Throwable exception) {
         return EconomyTransactionResult.failure(balanceBefore, this.sanitizeBalance(this.getBalance(player)), amount, "deposit threw an exception", exception);
      }

      double balanceAfter = this.sanitizeBalance(this.getBalance(player));
      if (balanceAfter + EPSILON < balanceBefore) {
         return EconomyTransactionResult.failure(balanceBefore, balanceAfter, amount, "balance decreased after deposit");
      }
      return EconomyTransactionResult.success(balanceBefore, balanceAfter, amount);
   }

   /**
    * Deposits money for asynchronous commerce callers.
    *
    * @param player account owner
    * @param amount amount to deposit
    * @return future containing the provider result
    */
   public CompletableFuture<EconomyTransactionResult> depositAsync(Player player, double amount) {
      return CompletableFuture.completedFuture(this.deposit(player, amount));
   }

   public EconomyTransactionResult withdraw(Player player, double amount) {
      if (player == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player is null");
      }

      if (!Double.isFinite(amount) || amount < 0.0D) {
         double balance = this.sanitizeBalance(this.getBalance(player));
         return EconomyTransactionResult.failure(balance, balance, amount, "withdraw amount is invalid");
      }

      double balanceBefore = this.sanitizeBalance(this.getBalance(player));
      if (balanceBefore + EPSILON < amount) {
         return EconomyTransactionResult.failure(balanceBefore, balanceBefore, amount, "insufficient balance");
      }

      try {
         this.withdrawInternal(player, amount);
      } catch (Throwable exception) {
         return EconomyTransactionResult.failure(balanceBefore, this.sanitizeBalance(this.getBalance(player)), amount, "withdraw threw an exception", exception);
      }

      double balanceAfter = this.sanitizeBalance(this.getBalance(player));
      if (balanceAfter - EPSILON > balanceBefore) {
         return EconomyTransactionResult.failure(balanceBefore, balanceAfter, amount, "balance increased after withdraw");
      }

      // A withdraw that moved nothing must not count as success, otherwise a
      // silently failed internal call hands out items for free.
      if (amount > EPSILON && balanceAfter + EPSILON >= balanceBefore) {
         return EconomyTransactionResult.failure(balanceBefore, balanceAfter, amount, "balance did not decrease after withdraw");
      }
      return EconomyTransactionResult.success(balanceBefore, balanceAfter, amount);
   }

   /**
    * Withdraws money for asynchronous commerce callers.
    *
    * @param player account owner
    * @param amount amount to withdraw
    * @return future containing the provider result
    */
   public CompletableFuture<EconomyTransactionResult> withdrawAsync(Player player, double amount) {
      return CompletableFuture.completedFuture(this.withdraw(player, amount));
   }

   public boolean has(Player player, double amount) {
      return Double.isFinite(amount) && this.sanitizeBalance(this.getBalance(player)) + EPSILON >= amount;
   }

   protected abstract void depositInternal(Player player, double amount);

   protected abstract void withdrawInternal(Player player, double amount);

   protected double sanitizeBalance(double balance) {
      return Double.isFinite(balance) && balance >= 0.0D ? balance : 0.0D;
   }

   /**
    * Converts a decimal amount to a whole-unit value for integer-backed
    * currencies (points, tokens). Rounding is economy-favorable in both
    * directions so fractional prices can never mint money: charges round up,
    * payouts round down.
    *
    * @param amount decimal amount to convert
    * @param charge true when the amount will be taken from the player
    */
   protected static long toWholeUnitAmount(double amount, boolean charge) {
      double epsilonShifted = charge ? amount - 1.0E-6D : amount + 1.0E-6D;
      return charge ? (long) Math.ceil(epsilonShifted) : (long) Math.floor(epsilonShifted);
   }
}
