package net.zaminmc.zaminshop.hook.economy;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.DataManager;
import java.sql.DriverManager;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InternalEconomyProviderTest {
   private TestDataManager dataManager;
   private InternalEconomyProvider provider;
   private Player player;

   @BeforeEach
   void setUp() {
      Settings.databaseTableNamePlayers = "players";
      this.dataManager = new TestDataManager();
      this.dataManager.open();
      this.dataManager.setup();
      this.provider = new InternalEconomyProvider(this.dataManager, "money", 2);
      this.player = mock(Player.class);
      when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(this.player.getName()).thenReturn("Zamin");
   }

   @AfterEach
   void tearDown() {
      this.dataManager.shutdown();
   }

   @Test
   void persistsBeforeUpdatingDisplayBalance() throws Exception {
      EconomyTransactionResult result = this.provider.depositAsync(this.player, 25.50D).get(2L, TimeUnit.SECONDS);

      assertTrue(result.isSuccess());
      assertEquals(25.50D, this.provider.getBalance(this.player));
      assertEquals(25.50D, this.provider.getBalanceAsync(this.player).get(2L, TimeUnit.SECONDS));
   }

   @Test
   void rejectsOverdraftWithoutChangingBalance() throws Exception {
      EconomyTransactionResult result = this.provider.withdrawAsync(this.player, 0.01D).get(2L, TimeUnit.SECONDS);

      assertFalse(result.isSuccess());
      assertEquals(0.0D, this.provider.getBalance(this.player));
   }

   private static final class TestDataManager extends DataManager {
      private TestDataManager() {
         super(mock(ZaminShopPlugin.class));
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
