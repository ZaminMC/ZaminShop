package net.zaminmc.zaminshop.commerce.economy;

import net.zaminmc.zaminshop.commerce.ledger.LedgerEntryType;
import net.zaminmc.zaminshop.commerce.money.CommerceMoney;
import net.zaminmc.zaminshop.data.DataManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persists internal balances and their immutable ledger entries.
 *
 * <p>All methods execute on {@link DataManager}'s serialized database owner.
 * A successful mutation updates the balance and writes its ledger entry in the
 * same JDBC transaction.</p>
 */
public final class InternalEconomyRepository {
   private final DataManager dataManager;
   private final int decimalPlaces;

   public InternalEconomyRepository(DataManager dataManager, int decimalPlaces) {
      if (dataManager == null) {
         throw new IllegalArgumentException("dataManager is required");
      }
      this.dataManager = dataManager;
      this.decimalPlaces = decimalPlaces;
   }

   public CompletableFuture<CommerceMoney> getBalance(UUID playerId, String currencyId) {
      requireIdentity(playerId, currencyId);
      return this.dataManager.submit(connection -> this.readBalance(connection, playerId, currencyId));
   }

   public CompletableFuture<BalanceMutationResult> deposit(
      UUID playerId,
      String lastKnownName,
      String currencyId,
      CommerceMoney amount,
      String transactionId,
      LedgerEntryType entryType,
      String referenceType,
      String referenceId
   ) {
      requirePositiveAmount(amount);
      return this.mutate(playerId, lastKnownName, currencyId, amount.getMinorUnits(), transactionId, entryType, referenceType, referenceId);
   }

   public CompletableFuture<BalanceMutationResult> withdraw(
      UUID playerId,
      String lastKnownName,
      String currencyId,
      CommerceMoney amount,
      String transactionId,
      LedgerEntryType entryType,
      String referenceType,
      String referenceId
   ) {
      requirePositiveAmount(amount);
      return this.mutate(playerId, lastKnownName, currencyId, -amount.getMinorUnits(), transactionId, entryType, referenceType, referenceId);
   }

   private CompletableFuture<BalanceMutationResult> mutate(
      UUID playerId,
      String lastKnownName,
      String currencyId,
      long deltaMinor,
      String transactionId,
      LedgerEntryType entryType,
      String referenceType,
      String referenceId
   ) {
      requireIdentity(playerId, currencyId);
      if (transactionId == null || transactionId.trim().isEmpty()) {
         throw new IllegalArgumentException("transactionId is required");
      }
      if (entryType == null) {
         throw new IllegalArgumentException("entryType is required");
      }

      return this.dataManager.submitTransaction(connection -> {
         CommerceMoney before = this.readBalance(connection, playerId, currencyId);
         long afterMinor;
         try {
            afterMinor = Math.addExact(before.getMinorUnits(), deltaMinor);
         } catch (ArithmeticException exception) {
            return BalanceMutationResult.failure(before, "balance overflow");
         }
         if (afterMinor < 0L) {
            return BalanceMutationResult.failure(before, "insufficient balance");
         }

         CommerceMoney after = CommerceMoney.ofMinor(afterMinor, this.decimalPlaces);
         this.writeBalance(connection, playerId, lastKnownName, currencyId, afterMinor);
         this.writeLedger(connection, playerId, currencyId, deltaMinor, afterMinor, transactionId, entryType, referenceType, referenceId);
         return BalanceMutationResult.success(before, after);
      });
   }

   private CommerceMoney readBalance(Connection connection, UUID playerId, String currencyId) throws SQLException {
      String sql = "SELECT balance_minor FROM " + this.dataManager.getCommerceBalancesTableName() + " WHERE player_uuid=? AND currency_id=?";
      try (PreparedStatement statement = connection.prepareStatement(sql)) {
         statement.setString(1, playerId.toString());
         statement.setString(2, normalizeCurrencyId(currencyId));
         try (ResultSet result = statement.executeQuery()) {
            return result.next()
               ? CommerceMoney.ofMinor(result.getLong("balance_minor"), this.decimalPlaces)
               : CommerceMoney.ofMinor(0L, this.decimalPlaces);
         }
      }
   }

   private void writeBalance(Connection connection, UUID playerId, String lastKnownName, String currencyId, long balanceMinor) throws SQLException {
      String normalizedCurrency = normalizeCurrencyId(currencyId);
      long now = System.currentTimeMillis();
      String updateSql = "UPDATE " + this.dataManager.getCommerceBalancesTableName() + " SET last_known_name=?, balance_minor=?, updated_at=? WHERE player_uuid=? AND currency_id=?";
      try (PreparedStatement update = connection.prepareStatement(updateSql)) {
         update.setString(1, safeName(lastKnownName));
         update.setLong(2, balanceMinor);
         update.setLong(3, now);
         update.setString(4, playerId.toString());
         update.setString(5, normalizedCurrency);
         if (update.executeUpdate() > 0) {
            return;
         }
      }

      String insertSql = "INSERT INTO " + this.dataManager.getCommerceBalancesTableName() + " (player_uuid, currency_id, last_known_name, balance_minor, updated_at) VALUES (?, ?, ?, ?, ?)";
      try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
         insert.setString(1, playerId.toString());
         insert.setString(2, normalizedCurrency);
         insert.setString(3, safeName(lastKnownName));
         insert.setLong(4, balanceMinor);
         insert.setLong(5, now);
         insert.executeUpdate();
      }
   }

   private void writeLedger(
      Connection connection,
      UUID playerId,
      String currencyId,
      long amountMinor,
      long balanceAfterMinor,
      String transactionId,
      LedgerEntryType entryType,
      String referenceType,
      String referenceId
   ) throws SQLException {
      String sql = "INSERT INTO " + this.dataManager.getCommerceLedgerTableName()
         + " (entry_id, transaction_id, player_uuid, currency_id, amount_minor, balance_after_minor, entry_type, reference_type, reference_id, created_at)"
         + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
      try (PreparedStatement statement = connection.prepareStatement(sql)) {
         statement.setString(1, UUID.randomUUID().toString());
         statement.setString(2, transactionId);
         statement.setString(3, playerId.toString());
         statement.setString(4, normalizeCurrencyId(currencyId));
         statement.setLong(5, amountMinor);
         statement.setLong(6, balanceAfterMinor);
         statement.setString(7, entryType.name());
         statement.setString(8, referenceType == null ? "GENERAL" : referenceType);
         statement.setString(9, referenceId);
         statement.setLong(10, System.currentTimeMillis());
         statement.executeUpdate();
      }
   }

   private static void requireIdentity(UUID playerId, String currencyId) {
      if (playerId == null) {
         throw new IllegalArgumentException("playerId is required");
      }
      normalizeCurrencyId(currencyId);
   }

   private void requirePositiveAmount(CommerceMoney amount) {
      if (amount == null || amount.getDecimalPlaces() != this.decimalPlaces || amount.isNegative() || amount.isZero()) {
         throw new IllegalArgumentException("amount must be positive and use the repository currency scale");
      }
   }

   private static String normalizeCurrencyId(String currencyId) {
      if (currencyId == null || !currencyId.trim().matches("[A-Za-z0-9_-]{1,64}")) {
         throw new IllegalArgumentException("currencyId must contain only letters, numbers, underscores, or dashes");
      }
      return currencyId.trim().toLowerCase(java.util.Locale.ROOT);
   }

   private static String safeName(String name) {
      if (name == null) {
         return "";
      }
      String trimmed = name.trim();
      return trimmed.length() > 64 ? trimmed.substring(0, 64) : trimmed;
   }
}
