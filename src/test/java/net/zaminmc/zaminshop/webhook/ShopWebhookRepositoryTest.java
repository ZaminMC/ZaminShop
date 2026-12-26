package net.zaminmc.zaminshop.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.DataManager;
import java.sql.DriverManager;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShopWebhookRepositoryTest {
   private TestDataManager dataManager;
   private ShopWebhookRepository repository;

   @BeforeEach
   void setUp() {
      Settings.databaseTableNamePlayers = "players";
      this.dataManager = new TestDataManager();
      this.dataManager.open();
      this.dataManager.setup();
      this.repository = new ShopWebhookRepository(this.dataManager);
   }

   @AfterEach
   void tearDown() {
      this.dataManager.shutdown();
   }

   @Test
   void enforcesQueueLimitAndCompletesDelivery() throws Exception {
      assertTrue(this.repository.enqueue("shop", "sale", "{}", 1).get(2L, TimeUnit.SECONDS));
      assertFalse(this.repository.enqueue("shop", "sale", "{}", 1).get(2L, TimeUnit.SECONDS));

      List<WebhookOutboxEntry> due = this.repository.listDue(System.currentTimeMillis(), 10)
         .get(2L, TimeUnit.SECONDS);
      assertEquals(1, due.size());
      assertTrue(this.repository.markSent(due.get(0).getEventId()).get(2L, TimeUnit.SECONDS));
      assertEquals(0, this.repository.pendingCount().get(2L, TimeUnit.SECONDS));
   }

   @Test
   void retriesRemainPendingUntilDue() throws Exception {
      this.repository.enqueue("shop", "sale", "{}", 10).get(2L, TimeUnit.SECONDS);
      WebhookOutboxEntry entry = this.repository.listDue(System.currentTimeMillis(), 10)
         .get(2L, TimeUnit.SECONDS).get(0);
      long dueAt = System.currentTimeMillis() + 60000L;
      assertTrue(this.repository.scheduleRetry(entry.getEventId(), dueAt).get(2L, TimeUnit.SECONDS));
      assertTrue(this.repository.listDue(System.currentTimeMillis(), 10).get(2L, TimeUnit.SECONDS).isEmpty());
      assertEquals(1, this.repository.listDue(dueAt, 10).get(2L, TimeUnit.SECONDS).size());
   }

   @Test
   void dueQueryUsesSqlLimitAndReturnsOnlyRequestedRows() throws Exception {
      assertTrue(ShopWebhookRepository.dueQuerySql("zaminshop_webhook_outbox").contains("LIMIT ?"));
      assertTrue(this.repository.enqueue("shop", "sale", "one", 10).get(2L, TimeUnit.SECONDS));
      assertTrue(this.repository.enqueue("shop", "sale", "two", 10).get(2L, TimeUnit.SECONDS));

      List<WebhookOutboxEntry> due = this.repository.listDue(System.currentTimeMillis(), 1)
         .get(2L, TimeUnit.SECONDS);

      assertEquals(1, due.size());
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
         } catch (Exception error) {
            throw new IllegalStateException(error);
         }
      }

      @Override
      public void setup() {
         try {
            this.connection.createStatement().execute(
               "CREATE TABLE " + this.commerceWebhookOutboxTableName
                  + " (event_id TEXT PRIMARY KEY, module TEXT NOT NULL, event_type TEXT NOT NULL,"
                  + " payload TEXT NOT NULL, state TEXT NOT NULL, attempts INTEGER NOT NULL,"
                  + " next_attempt_at INTEGER NOT NULL, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)"
            );
         } catch (Exception error) {
            throw new IllegalStateException(error);
         }
      }
   }
}

