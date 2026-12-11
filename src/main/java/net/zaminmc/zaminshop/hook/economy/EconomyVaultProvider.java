package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.util.Constants;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.entity.Player;

public class EconomyVaultProvider extends EconomyProvider {
   private final Economy economy;

   public EconomyVaultProvider(Economy economy) {
      this.currencyPrefix = "$";
      this.currencySuffix = "";
      this.economy = economy;
   }

   public String getName() {
      return Constants.PLUGIN_VAULT;
   }

   public double getBalance(Player player) {
      return this.economy.getBalance(player);
   }

   public EconomyTransactionResult deposit(Player player, double amount) {
      if (player == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player is null");
      }
      if (!Double.isFinite(amount) || amount < 0.0D) {
         double balance = this.getBalance(player);
         return EconomyTransactionResult.failure(balance, balance, amount, "deposit amount is invalid");
      }

      double balanceBefore = this.getBalance(player);
      EconomyResponse response = this.economy.depositPlayer(player, amount);
      if (response != null && response.transactionSuccess()) {
         return EconomyTransactionResult.success(balanceBefore, this.getBalance(player), amount);
      }

      String reason = response == null ? "vault deposit returned null" : response.errorMessage;
      return EconomyTransactionResult.failure(balanceBefore, this.getBalance(player), amount, reason);
   }

   public EconomyTransactionResult withdraw(Player player, double amount) {
      if (player == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player is null");
      }
      if (!Double.isFinite(amount) || amount < 0.0D) {
         double balance = this.getBalance(player);
         return EconomyTransactionResult.failure(balance, balance, amount, "withdraw amount is invalid");
      }

      double balanceBefore = this.getBalance(player);
      EconomyResponse response = this.economy.withdrawPlayer(player, amount);
      if (response != null && response.transactionSuccess()) {
         return EconomyTransactionResult.success(balanceBefore, this.getBalance(player), amount);
      }

      String reason = response == null ? "vault withdraw returned null" : response.errorMessage;
      return EconomyTransactionResult.failure(balanceBefore, this.getBalance(player), amount, reason);
   }

   protected void depositInternal(Player player, double amount) {
   }

   protected void withdrawInternal(Player player, double amount) {
   }
}
