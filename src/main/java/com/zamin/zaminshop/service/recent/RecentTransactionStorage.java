package com.zamin.zaminshop.service.recent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.data.DataManager;

/**
 * Stores bounded recent transaction history and coalesces repeated writes.
 *
 * <p>A purchase burst may update the same player's history several times in a
 * few ticks. Persisting every intermediate state creates unnecessary database
 * pressure, so only the latest state in each short burst is written.</p>
 */
public class RecentTransactionStorage {
   private final ZaminShopPlugin main;
   private final Map<UUID, Deque<RecentTransactionEntry>> entriesByPlayer = new HashMap<>();
   private final Set<UUID> dirtyPlayers = new HashSet<>();
   private boolean flushScheduled;
   private boolean initialized;

   public RecentTransactionStorage(ZaminShopPlugin main) {
      this.main = main;
   }

   public synchronized List<RecentTransactionEntry> get(UUID playerId) {
      this.ensureInitialized();
      Deque<RecentTransactionEntry> entries = this.entriesByPlayer.get(playerId);
      return entries == null ? new ArrayList<>() : new ArrayList<>(entries);
   }

   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords) {
      this.add(playerId, entry, maxRecords, false);
   }

   /**
    * Adds a recent transaction and optionally replaces an older entry for the same item and action.
    * Replacement happens before the history limit is applied so repeated purchases cannot push
    * unrelated items out of a player's recent menu.
    *
    * @param playerId player identity used by the configured storage backend
    * @param entry transaction to place at the front of the history
    * @param maxRecords maximum number of entries retained for the player
    * @param mergeDuplicates whether an older matching item/action entry should be removed
    */
   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords, boolean mergeDuplicates) {
      this.ensureInitialized();
      Deque<RecentTransactionEntry> entries = (Deque)this.entriesByPlayer.computeIfAbsent(playerId, (ignored) -> new ArrayDeque<>());
      if (mergeDuplicates) {
         entries.removeIf(existing -> hasSameIdentity(existing, entry));
      }
      entries.addFirst(entry);

      while(entries.size() > maxRecords) {
         entries.removeLast();
      }

      this.queueReplaceEntries(playerId);
   }

   private static boolean hasSameIdentity(RecentTransactionEntry first, RecentTransactionEntry second) {
      return first != null
         && second != null
         && first.getAction() == second.getAction()
         && first.getShopId().equalsIgnoreCase(second.getShopId())
         && first.getItemId().equalsIgnoreCase(second.getItemId());
   }

   public synchronized void clear(UUID playerId) {
      this.ensureInitialized();
      if (this.entriesByPlayer.remove(playerId) != null) {
         this.queueReplaceEntries(playerId);
      }
   }

   public void shutdown() {
      DataManager dataManager = this.main.getDataManager();
      boolean needsFlush;
      synchronized(this) {
         needsFlush = !this.dirtyPlayers.isEmpty() || this.flushScheduled;
      }
      if (dataManager != null && needsFlush) {
         dataManager.executeAndWait(this::flushDirtyPlayers);
      }
   }

   public synchronized void initialize() {
      if (this.initialized) {
         return;
      }

      this.loadFromDatabase();
      this.initialized = true;
   }

   private void ensureInitialized() {
      if (!this.initialized) {
         this.initialize();
      }
   }

   private void loadFromDatabase() {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null) {
         return;
      }

      this.entriesByPlayer.clear();
      String sql = "SELECT player_uuid, shop_id, item_id, action, amount, price, timestamp FROM " + dataManager.getRecentTransactionsTableName() + " ORDER BY player_uuid ASC, entry_index ASC";

      try (java.sql.PreparedStatement statement = dataManager.getConnection().prepareStatement(sql);
           java.sql.ResultSet resultSet = statement.executeQuery()) {
         while(resultSet.next()) {
            UUID playerId = UUID.fromString(resultSet.getString("player_uuid"));
            RecentTransactionAction action = RecentTransactionAction.valueOf(resultSet.getString("action"));
            RecentTransactionEntry entry = new RecentTransactionEntry(
               resultSet.getString("shop_id"),
               resultSet.getString("item_id"),
               action,
               Math.max(1, resultSet.getInt("amount")),
               resultSet.getDouble("price"),
               resultSet.getLong("timestamp")
            );
            this.entriesByPlayer.computeIfAbsent(playerId, ignored -> new ArrayDeque<>()).addLast(entry);
         }
      } catch (Exception exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to load recent transactions from database", exception);
      }
   }

   private synchronized void queueReplaceEntries(UUID playerId) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      this.dirtyPlayers.add(playerId);
      if (this.flushScheduled) {
         return;
      }

      this.flushScheduled = true;
      dataManager.scheduleAsync(this::flushDirtyPlayers, 100L);
   }

   private void flushDirtyPlayers() {
      Map<UUID, List<RecentTransactionEntry>> snapshots = new HashMap<>();
      synchronized(this) {
         for(UUID playerId : this.dirtyPlayers) {
            Deque<RecentTransactionEntry> entries = this.entriesByPlayer.get(playerId);
            snapshots.put(playerId, entries == null ? new ArrayList<>() : new ArrayList<>(entries));
         }
         this.dirtyPlayers.clear();
         this.flushScheduled = false;
      }

      for(Map.Entry<UUID, List<RecentTransactionEntry>> snapshot : snapshots.entrySet()) {
         this.replaceEntries(snapshot.getKey(), snapshot.getValue());
      }

      synchronized(this) {
         if (!this.dirtyPlayers.isEmpty() && !this.flushScheduled) {
            this.flushScheduled = true;
            DataManager dataManager = this.main.getDataManager();
            if (dataManager != null) {
               dataManager.scheduleAsync(this::flushDirtyPlayers, 100L);
            } else {
               this.flushScheduled = false;
            }
         }
      }
   }

   private void replaceEntries(UUID playerId, List<RecentTransactionEntry> snapshot) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      try {
         dataManager.getConnection().setAutoCommit(false);
         try (java.sql.PreparedStatement delete = dataManager.getConnection().prepareStatement("DELETE FROM " + dataManager.getRecentTransactionsTableName() + " WHERE player_uuid=?")) {
            delete.setString(1, playerId.toString());
            delete.executeUpdate();
         }

         if (!snapshot.isEmpty()) {
            try (java.sql.PreparedStatement insert = dataManager.getConnection().prepareStatement("INSERT INTO " + dataManager.getRecentTransactionsTableName() + " (player_uuid, entry_index, shop_id, item_id, action, amount, price, timestamp) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
               int index = 0;
               for(RecentTransactionEntry transactionEntry : snapshot) {
                  insert.setString(1, playerId.toString());
                  insert.setInt(2, index++);
                  insert.setString(3, transactionEntry.getShopId());
                  insert.setString(4, transactionEntry.getItemId());
                  insert.setString(5, transactionEntry.getAction().name());
                  insert.setInt(6, transactionEntry.getAmount());
                  insert.setDouble(7, transactionEntry.getPrice());
                  insert.setLong(8, transactionEntry.getTimestamp());
                  insert.addBatch();
               }
               insert.executeBatch();
            }
         }
         dataManager.getConnection().commit();
      } catch (Exception exception) {
         try {
            dataManager.getConnection().rollback();
         } catch (Exception rollbackException) {
            this.main.getLogger().log(Level.SEVERE, "Failed to rollback recent transaction storage transaction", rollbackException);
         }
         this.main.getLogger().log(Level.SEVERE, "Failed to persist recent transactions", exception);
      } finally {
         try {
            dataManager.getConnection().setAutoCommit(true);
         } catch (Exception ignored) {
         }
      }
   }
}
