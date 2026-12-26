package net.zaminmc.zaminshop.commerce.economy;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.commerce.ledger.LedgerEntryType;
import net.zaminmc.zaminshop.commerce.money.CommerceMoney;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.DataManager;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Exercises the durable balance store: balances and their ledger entries must
 * move together inside one JDBC transaction, reject overdrafts and overflow,
 * and never rely on floating-point persistence.
 */
class InternalEconomyRepositoryTest {
   private TestDataManager dataManager;
   private InternalEconomyRepository repository;
   private UUID playerId;

   @BeforeEach
   void setUp() {
      Settings.databaseTableNamePlayers = "players";
      this.dataManager = new TestDataManager();
      this.dataManager.open();
      this.dataManager.setup();
      this.repository = new InternalEconomyRepository(this.dataManager, 2);
      this.playerId = UUID.randomUUID();
   }

   @AfterEach
   void tearDown() {
      this.dataManager.shutdown();
   }

   @Test
   void depositThenWithdrawMovesBalanceInExactMinorUnits() throws Exception {
      BalanceMutationResult deposit = this.repository
         .deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(1250L, 2), "tx-1", LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);
      assertEquals(1250L, deposit.getBalanceAfter().getMinorUnits());

      BalanceMutationResult withdraw = this.repository
         .withdraw(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(1200L, 2), "tx-2", LedgerEntryType.WITHDRAWAL, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);
      assertEquals(50L, withdraw.getBalanceAfter().getMinorUnits());

      assertEquals(50L, this.readBalanceMinor(this.playerId, "money"));
   }

   @Test
   void withdrawRejectsOverdraftAndLeavesBalanceUntouched() throws Exception {
      this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(100L, 2), "tx-1", LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);

      BalanceMutationResult result = this.repository
         .withdraw(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(101L, 2), "tx-2", LedgerEntryType.WITHDRAWAL, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);

      assertFalse(result.isSuccessful());
      assertEquals("insufficient balance", result.getFailureReason());
      assertEquals(100L, this.readBalanceMinor(this.playerId, "money"));
   }

   @Test
   void balancesNeverShareStateBetweenCurrencies() throws Exception {
      this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(500L, 2), "tx-1", LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);

      assertEquals(0L, this.repository.getBalance(this.playerId, "gems").get(2L, TimeUnit.SECONDS).getMinorUnits());
      assertEquals(500L, this.repository.getBalance(this.playerId, "money").get(2L, TimeUnit.SECONDS).getMinorUnits());
   }

   @Test
   void everyMutationWritesALedgerEntryWithBalanceAfter() throws Exception {
      this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(300L, 2), "tx-1", LedgerEntryType.DEPOSIT, "SHOP", "item-1")
         .get(2L, TimeUnit.SECONDS);
      this.repository.withdraw(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(120L, 2), "tx-2", LedgerEntryType.WITHDRAWAL, "SHOP", "item-1")
         .get(2L, TimeUnit.SECONDS);

      assertEquals(2L, this.countLedgerEntries(this.playerId, "money"));
      assertEquals(180L, this.readLatestLedgerBalanceAfter(this.playerId, "money"));
   }

   @Test
   void overflowIsRejectedAsFailureNotSilentWrap() throws Exception {
      this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(Long.MAX_VALUE, 2), "tx-1", LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);

      BalanceMutationResult result = this.repository
         .deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(1L, 2), "tx-2", LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);

      assertFalse(result.isSuccessful());
      assertEquals("balance overflow", result.getFailureReason());
      assertEquals(Long.MAX_VALUE, this.readBalanceMinor(this.playerId, "money"));
   }

   @Test
   void invalidArgumentsAreRejectedBeforeTouchingTheDatabase() {
      CommerceMoney amount = CommerceMoney.ofMinor(100L, 2);

      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(null, "Zamin", "money", amount, "tx", LedgerEntryType.DEPOSIT, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "bad id; DROP", amount, "tx", LedgerEntryType.DEPOSIT, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "money", amount, " ", LedgerEntryType.DEPOSIT, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "money", amount, "tx", null, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "money", null, "tx", LedgerEntryType.DEPOSIT, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(0L, 2), "tx", LedgerEntryType.DEPOSIT, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(-1L, 2), "tx", LedgerEntryType.DEPOSIT, null, null));
      assertThrows(IllegalArgumentException.class, () -> this.repository.deposit(this.playerId, "Zamin", "money", CommerceMoney.ofMinor(1L, 4), "tx", LedgerEntryType.DEPOSIT, null, null), "scale must match the repository currency scale");
      assertThrows(IllegalArgumentException.class, () -> this.repository.getBalance(this.playerId, "bad id; DROP"));
   }

   @Test
   void currencyIdsNormalizeToLowercase() throws Exception {
      this.repository.deposit(this.playerId, "Zamin", "Money", CommerceMoney.ofMinor(700L, 2), "tx-1", LedgerEntryType.DEPOSIT, "ECONOMY_API", null)
         .get(2L, TimeUnit.SECONDS);

      assertEquals(700L, this.readBalanceMinor(this.playerId, "money"));
   }

   @Test
   void unknownAccountReadsAsZeroBalance() throws Exception {
      CommerceMoney balance = this.repository.getBalance(UUID.randomUUID(), "money").get(2L, TimeUnit.SECONDS);

      assertEquals(0L, balance.getMinorUnits());
   }

   private long readBalanceMinor(UUID owner, String currencyId) throws Exception {
      PreparedStatement statement = this.dataManager.connection()
         .prepareStatement("SELECT balance_minor FROM commerce_balances WHERE player_uuid=? AND currency_id=?");
      statement.setString(1, owner.toString());
      statement.setString(2, currencyId);
      try (ResultSet result = statement.executeQuery()) {
         assertTrue(result.next(), "balance row must exist");
         return result.getLong("balance_minor");
      }
   }

   private long countLedgerEntries(UUID owner, String currencyId) throws Exception {
      PreparedStatement statement = this.dataManager.connection()
         .prepareStatement("SELECT COUNT(*) FROM commerce_ledger WHERE player_uuid=? AND currency_id=?");
      statement.setString(1, owner.toString());
      statement.setString(2, currencyId);
      try (ResultSet result = statement.executeQuery()) {
         result.next();
         return result.getLong(1);
      }
   }

   private long readLatestLedgerBalanceAfter(UUID owner, String currencyId) throws Exception {
      // rowid orders strictly by insertion; created_at ties within one millisecond.
      PreparedStatement statement = this.dataManager.connection()
         .prepareStatement("SELECT balance_after_minor FROM commerce_ledger WHERE player_uuid=? AND currency_id=? ORDER BY rowid DESC LIMIT 1");
      statement.setString(1, owner.toString());
      statement.setString(2, currencyId);
      try (ResultSet result = statement.executeQuery()) {
         result.next();
         return result.getLong("balance_after_minor");
      }
   }

   private static final class TestDataManager extends DataManager {
      private TestDataManager() {
         super(mock(ZaminShopPlugin.class));
      }

      java.sql.Connection connection() {
         return this.connection;
      }

      @Override
      public void open() {
         try {
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite::memory:");
         } catch (Exception exception) {
            throw new IllegalStateException(exception);
         }
      }

      @Override
      public void setup() {
         try {
            this.connection.createStatement().execute(
               "CREATE TABLE " + this.commerceBalancesTableName
                  + " (player_uuid TEXT NOT NULL, currency_id TEXT NOT NULL, last_known_name TEXT NOT NULL,"
                  + " balance_minor INTEGER NOT NULL, updated_at INTEGER NOT NULL,"
                  + " PRIMARY KEY (player_uuid, currency_id))"
            );
            this.connection.createStatement().execute(
               "CREATE TABLE " + this.commerceLedgerTableName
                  + " (entry_id TEXT PRIMARY KEY, transaction_id TEXT NOT NULL, player_uuid TEXT,"
                  + " currency_id TEXT NOT NULL, amount_minor INTEGER NOT NULL, balance_after_minor INTEGER,"
                  + " entry_type TEXT NOT NULL, reference_type TEXT NOT NULL, reference_id TEXT, created_at INTEGER NOT NULL)"
            );
         } catch (Exception exception) {
            throw new IllegalStateException(exception);
         }
      }
   }
}
