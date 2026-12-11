package net.zaminmc.zaminshop.service.transaction;

import java.util.logging.Level;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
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
      if (!provider.isReady()) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, firstNonBlank(provider.explainStatus(), "economy provider is not ready"));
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

   EconomyTransactionResult safeDeposit(TransactionContext context, EconomyProvider provider, Player player, double amount) {
      return this.withContext(this.safeDeposit(provider, player, amount), context == null ? "" : context.getCurrencyProviderId(), provider);
   }

   EconomyTransactionResult safeWithdraw(EconomyProvider provider, Player player, double amount) {
      if (provider == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "economy provider is unavailable");
      }
      if (!provider.isReady()) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, firstNonBlank(provider.explainStatus(), "economy provider is not ready"));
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

   EconomyTransactionResult safeWithdraw(TransactionContext context, EconomyProvider provider, Player player, double amount) {
      return this.withContext(this.safeWithdraw(provider, player, amount), context == null ? "" : context.getCurrencyProviderId(), provider);
   }

   boolean safeHas(EconomyProvider provider, Player player, double amount) {
      if (provider == null || !provider.isReady() || player == null || !player.isOnline()) {
         return false;
      }

      try {
         return provider.has(player, amount);
      } catch (Throwable error) {
         this.transactionService.getPlugin().warning("Economy: balance validation failed for provider " + provider.getName() + '.');
         if (Settings.debug) {
            this.transactionService.getPlugin().getLogger().log(Level.WARNING, "Economy provider failed during balance validation.", error);
         }
         return false;
      }
   }

   EconomyTransactionResult safeRefundDeposit(TransactionContext context, Player player, double amount) {
      if (context == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "transaction context is unavailable");
      }

      EconomyProvider provider = context.getOriginalEconomyProvider();
      if (provider == null) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "original economy provider is unavailable");
      }
      if (!provider.isReady()) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, firstNonBlank(provider.explainStatus(), "original economy provider is not ready"));
      }

      EconomyTransactionResult result = this.safeDeposit(provider, player, amount);
      return this.withContext(result, context.getOriginalCurrencyProviderId(), provider);
   }

   EconomyTransactionResult withContext(EconomyTransactionResult result, String currencyId, EconomyProvider provider) {
      if (result == null) {
         return null;
      }

      String providerId = provider == null ? "" : provider.getId();
      return result.withContext(providerId, currencyId, !result.isSuccess() && provider != null && provider.isReady());
   }

   private static String firstNonBlank(String first, String fallback) {
      return first == null || first.trim().isEmpty() ? fallback : first;
   }
}
