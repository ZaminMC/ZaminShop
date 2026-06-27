package com.zamin.zaminshop.service.transaction;

import java.util.logging.Level;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.hook.economy.EconomyTransactionResult;
import org.bukkit.entity.Player;

final class TransactionCurrencyService {
   private final ShopTransactionService transactionService;

   TransactionCurrencyService(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   EconomyTransactionResult safeDeposit(EconomyProvider provider, Player player, double amount) {
      if (provider == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider is unavailable");
      }
      if (player == null || !player.isOnline()) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player went offline before deposit");
      }

      try {
         EconomyTransactionResult result = provider.deposit(player, amount);
         return result == null
            ? EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider returned null")
            : result;
      } catch (Throwable error) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider threw during deposit", error);
      }
   }

   EconomyTransactionResult safeWithdraw(EconomyProvider provider, Player player, double amount) {
      if (provider == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider is unavailable");
      }
      if (player == null || !player.isOnline()) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player went offline before withdraw");
      }

      try {
         EconomyTransactionResult result = provider.withdraw(player, amount);
         return result == null
            ? EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider returned null")
            : result;
      } catch (Throwable error) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider threw during withdraw", error);
      }
   }

   boolean safeHas(EconomyProvider provider, Player player, double amount) {
      if (provider == null || player == null || !player.isOnline()) {
         return false;
      }

      try {
         return provider.has(player, amount);
      } catch (Throwable error) {
         this.transactionService.getPlugin().getLogger().log(Level.WARNING, "Economy provider failed during balance validation.", error);
         return false;
      }
   }
}
