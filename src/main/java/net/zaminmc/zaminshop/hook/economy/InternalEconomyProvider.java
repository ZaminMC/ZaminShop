package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.commerce.economy.BalanceMutationResult;
import net.zaminmc.zaminshop.commerce.economy.InternalEconomyRepository;
import net.zaminmc.zaminshop.commerce.ledger.LedgerEntryType;
import net.zaminmc.zaminshop.commerce.money.CommerceMoney;
import net.zaminmc.zaminshop.data.DataManager;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/**
 * ZaminShop's durable, minimal internal economy provider.
 *
 * <p>Balance mutations are committed to SQL before the local read cache is
 * updated. The cache supports legacy display APIs only and is never used as the
 * authority for withdrawals.</p>
 */
public final class InternalEconomyProvider extends EconomyProvider {
   private final String currencyId;
   private final int decimalPlaces;
   private final InternalEconomyRepository repository;
   private final Map<UUID, CommerceMoney> displayBalances = new ConcurrentHashMap<UUID, CommerceMoney>();

   public InternalEconomyProvider(DataManager dataManager, String currencyId, int decimalPlaces) {
      this.currencyId = normalizeCurrencyId(currencyId);
      this.decimalPlaces = decimalPlaces;
      this.repository = new InternalEconomyRepository(dataManager, decimalPlaces);
   }

   @Override
   public String getName() {
      return "ZaminBalance";
   }

   @Override
   public String getId() {
      return EconomyProviderIds.ZAMIN_BALANCE;
   }

   @Override
   public double getBalance(Player player) {
      if (player == null) {
         return 0.0D;
      }
      CommerceMoney cached = this.displayBalances.get(player.getUniqueId());
      return cached == null ? 0.0D : cached.toDouble();
   }

   @Override
   public CompletableFuture<Double> getBalanceAsync(Player player) {
      if (player == null) {
         return failedFuture(new IllegalArgumentException("player is required"));
      }
      UUID playerId = player.getUniqueId();
      return this.repository.getBalance(playerId, this.currencyId).thenApply(balance -> {
         this.displayBalances.put(playerId, balance);
         return balance.toDouble();
      });
   }

   @Override
   public CompletableFuture<EconomyTransactionResult> depositAsync(Player player, double amount) {
      return this.mutate(player, amount, true);
   }

   @Override
   public CompletableFuture<EconomyTransactionResult> withdrawAsync(Player player, double amount) {
      return this.mutate(player, amount, false);
   }

   @Override
   protected void depositInternal(Player player, double amount) {
      EconomyTransactionResult result = await(this.depositAsync(player, amount), amount, "deposit");
      if (!result.isSuccess()) {
         throw new IllegalStateException(result.getReason());
      }
   }

   @Override
   protected void withdrawInternal(Player player, double amount) {
      EconomyTransactionResult result = await(this.withdrawAsync(player, amount), amount, "withdraw");
      if (!result.isSuccess()) {
         throw new IllegalStateException(result.getReason());
      }
   }

   private CompletableFuture<EconomyTransactionResult> mutate(Player player, double amount, boolean deposit) {
      if (player == null) {
         return CompletableFuture.completedFuture(EconomyTransactionResult.failure(0.0D, 0.0D, amount, "player is null"));
      }

      CommerceMoney money;
      try {
         money = CommerceMoney.exact(amount, this.decimalPlaces);
      } catch (RuntimeException exception) {
         double current = this.getBalance(player);
         return CompletableFuture.completedFuture(EconomyTransactionResult.failure(current, current, amount, "amount cannot be represented exactly", exception));
      }
      if (money.isNegative()) {
         double current = this.getBalance(player);
         return CompletableFuture.completedFuture(EconomyTransactionResult.failure(current, current, amount, "amount is negative"));
      }
      if (money.isZero()) {
         double current = this.getBalance(player);
         return CompletableFuture.completedFuture(EconomyTransactionResult.success(current, current, amount));
      }

      UUID playerId = player.getUniqueId();
      String playerName = player.getName();
      String transactionId = UUID.randomUUID().toString();
      CompletableFuture<BalanceMutationResult> mutation = deposit
         ? this.repository.deposit(playerId, playerName, this.currencyId, money, transactionId, LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         : this.repository.withdraw(playerId, playerName, this.currencyId, money, transactionId, LedgerEntryType.WITHDRAWAL, "ECONOMY_API", null);

      return mutation.handle((result, error) -> {
         if (error != null) {
            double current = this.getBalance(player);
            return EconomyTransactionResult.failure(current, current, amount, "database mutation failed", unwrap(error));
         }
         this.displayBalances.put(playerId, result.getBalanceAfter());
         if (!result.isSuccessful()) {
            return EconomyTransactionResult.failure(
               result.getBalanceBefore().toDouble(),
               result.getBalanceAfter().toDouble(),
               amount,
               result.getFailureReason()
            );
         }
         return EconomyTransactionResult.success(
            result.getBalanceBefore().toDouble(),
            result.getBalanceAfter().toDouble(),
            amount
         );
      });
   }

   private static String normalizeCurrencyId(String currencyId) {
      if (currencyId == null || currencyId.trim().isEmpty()) {
         return EconomyProviderIds.ZAMIN_BALANCE;
      }
      return EconomyProviderIds.normalize(currencyId);
   }

   private static Throwable unwrap(Throwable error) {
      return error.getCause() == null ? error : error.getCause();
   }

   private static EconomyTransactionResult await(CompletableFuture<EconomyTransactionResult> future, double amount, String operation) {
      try {
         EconomyTransactionResult result = future.get(5L, TimeUnit.SECONDS);
         return result == null ? EconomyTransactionResult.failure(0.0D, 0.0D, amount, "internal economy " + operation + " returned null") : result;
      } catch (Exception exception) {
         return EconomyTransactionResult.failure(0.0D, 0.0D, amount, "internal economy " + operation + " failed", unwrap(exception));
      }
   }

   private static <T> CompletableFuture<T> failedFuture(Throwable error) {
      CompletableFuture<T> future = new CompletableFuture<T>();
      future.completeExceptionally(error);
      return future;
   }
}
