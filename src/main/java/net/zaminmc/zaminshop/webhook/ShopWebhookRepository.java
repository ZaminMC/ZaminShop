package net.zaminmc.zaminshop.webhook;

import net.zaminmc.zaminshop.data.DataManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persists webhook events before network delivery.
 */
public final class ShopWebhookRepository {
   private final DataManager dataManager;

   public ShopWebhookRepository(DataManager dataManager) {
      this.dataManager = dataManager;
   }

   public CompletableFuture<Boolean> enqueue(String module, String eventType, String payload, int maxPending) {
      return this.dataManager.submitTransaction(connection -> {
         String countSql = "SELECT COUNT(*) FROM " + this.dataManager.getWebhookOutboxTableName()
            + " WHERE state IN ('PENDING','RETRY')";
         try (PreparedStatement count = connection.prepareStatement(countSql);
              ResultSet result = count.executeQuery()) {
            if (result.next() && result.getInt(1) >= Math.max(1, maxPending)) {
               return false;
            }
         }
         long now = System.currentTimeMillis();
         String sql = "INSERT INTO " + this.dataManager.getWebhookOutboxTableName()
            + " (event_id, module, event_type, payload, state, attempts, next_attempt_at, created_at, updated_at)"
            + " VALUES (?, ?, ?, ?, 'PENDING', 0, ?, ?, ?)";
         try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, UUID.randomUUID().toString());
            statement.setString(2, module);
            statement.setString(3, eventType);
            statement.setString(4, payload);
            statement.setLong(5, now);
            statement.setLong(6, now);
            statement.setLong(7, now);
            statement.executeUpdate();
         }
         return true;
      });
   }

   public CompletableFuture<List<WebhookOutboxEntry>> listDue(long now, int limit) {
      return this.dataManager.submit(connection -> {
         List<WebhookOutboxEntry> entries = new ArrayList<WebhookOutboxEntry>();
         int rowLimit = Math.max(1, limit);
         String sql = dueQuerySql(this.dataManager.getWebhookOutboxTableName());
         try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, now);
            statement.setInt(2, rowLimit);
            try (ResultSet result = statement.executeQuery()) {
               while (result.next()) {
                  entries.add(new WebhookOutboxEntry(
                     result.getString("event_id"),
                     result.getString("module"),
                     result.getString("event_type"),
                     result.getString("payload"),
                     result.getInt("attempts")
                  ));
               }
            }
         }
         return entries;
      });
   }

   public CompletableFuture<Boolean> markSent(String eventId) {
      return this.updateState(eventId, "SENT", 0L);
   }

   public CompletableFuture<Boolean> markFailed(String eventId) {
      return this.updateState(eventId, "FAILED", 0L);
   }

   public CompletableFuture<Boolean> scheduleRetry(String eventId, long nextAttemptAt) {
      return this.updateState(eventId, "RETRY", nextAttemptAt);
   }

   public CompletableFuture<Integer> pendingCount() {
      return this.dataManager.submit(connection -> {
         String sql = "SELECT COUNT(*) FROM " + this.dataManager.getWebhookOutboxTableName()
            + " WHERE state IN ('PENDING','RETRY')";
         try (PreparedStatement statement = connection.prepareStatement(sql);
              ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
         }
      });
   }

   static String dueQuerySql(String tableName) {
      return "SELECT event_id, module, event_type, payload, attempts FROM "
         + tableName
         + " WHERE state IN ('PENDING','RETRY') AND next_attempt_at<=? ORDER BY created_at ASC LIMIT ?";
   }

   private CompletableFuture<Boolean> updateState(String eventId, String state, long nextAttemptAt) {
      return this.dataManager.submit(connection -> {
         String sql = "UPDATE " + this.dataManager.getWebhookOutboxTableName()
            + " SET state=?, attempts=attempts+1, next_attempt_at=?, updated_at=?"
            + " WHERE event_id=? AND state IN ('PENDING','RETRY')";
         try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, state);
            statement.setLong(2, nextAttemptAt);
            statement.setLong(3, System.currentTimeMillis());
            statement.setString(4, eventId);
            return statement.executeUpdate() == 1;
         }
      });
   }
}

