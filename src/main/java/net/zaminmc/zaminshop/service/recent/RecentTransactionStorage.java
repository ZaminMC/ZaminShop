package net.zaminmc.zaminshop.service.recent;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.data.DataManager;

/**
 * Stores bounded recent transaction history and coalesces repeated writes.
 *
 * <p>A purchase burst may update the same player's history several times in a
 * few ticks. Persisting every intermediate state creates unnecessary database
 * pressure, so only the latest state in each short burst is written.</p>
 */
public class RecentTransactionStorage {
   private final ZaminShopPlugin main;
   private final Map<UUID, PlayerRecentState> entriesByPlayer = new HashMap<UUID, PlayerRecentState>();
   private boolean initialized;

   public RecentTransactionStorage(ZaminShopPlugin main) {
      this.main = main;
   }

   public synchronized CompletableFuture<Void> preload(UUID playerId) {
      this.ensureInitialized();
      return this.preloadState(playerId);
   }

   public synchronized boolean isLoaded(UUID playerId) {
      this.ensureInitialized();
      PlayerRecentState state = this.entriesByPlayer.get(playerId);
      return state != null && state.loaded;
   }

   public synchronized List<RecentTransactionEntry> get(UUID playerId) {
      this.ensureInitialized();
      PlayerRecentState state = this.state(playerId);
      if (!state.loaded) {
         this.preloadState(playerId);
      }

      return new ArrayList<RecentTransactionEntry>(state.entries);
   }

   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords) {
      this.add(playerId, entry, maxRecords, false, false);
   }

   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords, boolean mergeDuplicates) {
      this.add(playerId, entry, maxRecords, mergeDuplicates, false);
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
   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords, boolean mergeDuplicates, boolean clearOnLimit) {
      this.ensureInitialized();
      PlayerRecentState state = this.state(playerId);
      applyAdd(state.entries, entry, maxRecords, mergeDuplicates, clearOnLimit);
      state.pendingMutations.add(RecentMutation.add(entry, maxRecords, mergeDuplicates, clearOnLimit));
      if (state.loaded) {
         this.queueReplaceEntries(playerId);
      } else {
         this.preloadState(playerId);
      }
   }

   public synchronized void clear(UUID playerId) {
      this.ensureInitialized();
      PlayerRecentState state = this.state(playerId);
      state.entries.clear();
      state.pendingMutations.clear();
      state.pendingMutations.add(RecentMutation.clear());
      if (state.loaded) {
         this.queueReplaceEntries(playerId);
      } else {
         this.preloadState(playerId);
      }
   }

   public synchronized void unload(UUID playerId) {
      PlayerRecentState state = this.entriesByPlayer.get(playerId);
      if (state == null) {
         return;
      }

      if (!state.loaded && state.loadFuture != null) {
         state.evictWhenLoaded = true;
         return;
      }

      this.entriesByPlayer.remove(playerId);
      if (state.loaded && state.dirty) {
         this.replaceEntriesAsync(playerId, state.entries);
      }
   }

   public void shutdown() {
      List<CompletableFuture<Void>> loadFutures = new ArrayList<CompletableFuture<Void>>();
      synchronized(this) {
         for (PlayerRecentState state : this.entriesByPlayer.values()) {
            if (state.loadFuture != null) {
               loadFutures.add(state.loadFuture);
            }
         }
      }
      for (CompletableFuture<Void> loadFuture : loadFutures) {
         loadFuture.join();
      }

      synchronized(this) {
         for (Map.Entry<UUID, PlayerRecentState> entry : new ArrayList<Map.Entry<UUID, PlayerRecentState> >(this.entriesByPlayer.entrySet())) {
            UUID playerId = entry.getKey();
            PlayerRecentState state = entry.getValue();
            if (state.loaded && state.dirty) {
               this.replaceEntriesNow(playerId, state.entries);
            }
         }
         this.entriesByPlayer.clear();
      }
   }

   public synchronized void initialize() {
      this.initialized = true;
   }

   private void ensureInitialized() {
      if (!this.initialized) {
         this.initialize();
      }
   }

   private PlayerRecentState state(UUID playerId) {
      return (PlayerRecentState)this.entriesByPlayer.computeIfAbsent(playerId, (ignored) -> new PlayerRecentState());
   }

   private CompletableFuture<Void> preloadState(UUID playerId) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return CompletableFuture.completedFuture(null);
      }

      PlayerRecentState state = this.state(playerId);
      if (state.loaded) {
         return CompletableFuture.completedFuture(null);
      }

      if (state.loadFuture != null) {
         return state.loadFuture;
      }

      state.loadFuture = dataManager.submit(connection -> {
         List<RecentTransactionEntry> loadedEntries = new ArrayList<RecentTransactionEntry>();
         String sql = "SELECT shop_id, item_id, action, amount, price, timestamp FROM " + dataManager.getRecentTransactionsTableName() + " WHERE player_uuid=? ORDER BY entry_index ASC";
         try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerId.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
               while (resultSet.next()) {
                  loadedEntries.add(new RecentTransactionEntry(
                     resultSet.getString("shop_id"),
                     resultSet.getString("item_id"),
                     RecentTransactionAction.valueOf(resultSet.getString("action")),
                     Math.max(1, resultSet.getInt("amount")),
                     resultSet.getDouble("price"),
                     resultSet.getLong("timestamp")
                  ));
               }
            }
         }
         return loadedEntries;
      }).handle((loadedEntries, error) -> {
         synchronized(this) {
            PlayerRecentState current = this.entriesByPlayer.get(playerId);
            if (current == null) {
               return null;
            }

            if (error != null) {
               this.main.getLogger().log(Level.SEVERE, "Failed to load recent transactions for " + playerId, error);
               current.loaded = true;
               current.loadFuture = null;
               return null;
            }

            current.entries.clear();
            current.entries.addAll(loadedEntries);
            for (RecentMutation mutation : current.pendingMutations) {
               mutation.apply(current.entries);
            }
            current.loaded = true;
            current.loadFuture = null;
            if (!current.pendingMutations.isEmpty()) {
               current.dirty = true;
               current.pendingMutations.clear();
               this.queueReplaceEntries(playerId);
            } else if (current.evictWhenLoaded) {
               this.entriesByPlayer.remove(playerId);
            }
            return null;
         }
      });
      return state.loadFuture;
   }

   private void queueReplaceEntries(UUID playerId) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      PlayerRecentState state = this.state(playerId);
      state.dirty = true;
      if (state.flushScheduled) {
         return;
      }

      state.flushScheduled = true;
      dataManager.scheduleAsync(() -> this.flushPlayer(playerId), 100L);
   }

   private void flushPlayer(UUID playerId) {
      List<RecentTransactionEntry> snapshot;
      synchronized(this) {
         PlayerRecentState state = this.entriesByPlayer.get(playerId);
         if (state == null) {
            return;
         }
         snapshot = new ArrayList<RecentTransactionEntry>(state.entries);
         state.flushScheduled = false;
         state.dirty = false;
      }

      this.replaceEntriesNow(playerId, snapshot);

      synchronized(this) {
         PlayerRecentState state = this.entriesByPlayer.get(playerId);
         if (state != null && state.dirty && !state.flushScheduled) {
            state.flushScheduled = true;
            DataManager dataManager = this.main.getDataManager();
            if (dataManager != null) {
               dataManager.scheduleAsync(() -> this.flushPlayer(playerId), 100L);
            } else {
               state.flushScheduled = false;
            }
         } else if (state != null && state.evictWhenLoaded && !state.dirty && !state.flushScheduled) {
            this.entriesByPlayer.remove(playerId);
         }
      }
   }

   private static void applyAdd(Deque<RecentTransactionEntry> entries, RecentTransactionEntry entry, int maxRecords, boolean mergeDuplicates, boolean clearOnLimit) {
      if (mergeDuplicates) {
         entries.removeIf(existing -> hasSameIdentity(existing, entry));
      }

      if (clearOnLimit && maxRecords > 0 && entries.size() >= maxRecords) {
         entries.clear();
      }

      entries.addFirst(entry);
      while(entries.size() > maxRecords) {
         entries.removeLast();
      }
   }

   private static boolean hasSameIdentity(RecentTransactionEntry first, RecentTransactionEntry second) {
      return first != null
         && second != null
         && first.getAction() == second.getAction()
         && first.getShopId().equalsIgnoreCase(second.getShopId())
         && first.getItemId().equalsIgnoreCase(second.getItemId());
   }

   private void replaceEntriesAsync(UUID playerId, java.util.Collection<RecentTransactionEntry> entries) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      List<RecentTransactionEntry> snapshot = entries == null ? Collections.<RecentTransactionEntry>emptyList() : new ArrayList<RecentTransactionEntry>(entries);
      dataManager.executeAsync(() -> this.replaceEntriesNow(playerId, snapshot));
   }

   private void replaceEntriesNow(UUID playerId, java.util.Collection<RecentTransactionEntry> entries) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      List<RecentTransactionEntry> snapshot = entries == null ? Collections.<RecentTransactionEntry>emptyList() : new ArrayList<RecentTransactionEntry>(entries);
      try {
         dataManager.getConnection().setAutoCommit(false);
         try (PreparedStatement delete = dataManager.getConnection().prepareStatement("DELETE FROM " + dataManager.getRecentTransactionsTableName() + " WHERE player_uuid=?")) {
            delete.setString(1, playerId.toString());
            delete.executeUpdate();
         }

         if (!snapshot.isEmpty()) {
            try (PreparedStatement insert = dataManager.getConnection().prepareStatement("INSERT INTO " + dataManager.getRecentTransactionsTableName() + " (player_uuid, entry_index, shop_id, item_id, action, amount, price, timestamp) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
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

   private static final class PlayerRecentState {
      private final Deque<RecentTransactionEntry> entries = new ArrayDeque<RecentTransactionEntry>();
      private final List<RecentMutation> pendingMutations = new ArrayList<RecentMutation>();
      private boolean loaded;
      private boolean dirty;
      private boolean flushScheduled;
      private boolean evictWhenLoaded;
      private CompletableFuture<Void> loadFuture;
   }

   private static final class RecentMutation {
      private final MutationType type;
      private final RecentTransactionEntry entry;
      private final int maxRecords;
      private final boolean mergeDuplicates;
      private final boolean clearOnLimit;

      private RecentMutation(MutationType type, RecentTransactionEntry entry, int maxRecords, boolean mergeDuplicates, boolean clearOnLimit) {
         this.type = type;
         this.entry = entry;
         this.maxRecords = maxRecords;
         this.mergeDuplicates = mergeDuplicates;
         this.clearOnLimit = clearOnLimit;
      }

      private static RecentMutation add(RecentTransactionEntry entry, int maxRecords, boolean mergeDuplicates, boolean clearOnLimit) {
         return new RecentMutation(MutationType.ADD, entry, maxRecords, mergeDuplicates, clearOnLimit);
      }

      private static RecentMutation clear() {
         return new RecentMutation(MutationType.CLEAR, null, 0, false, false);
      }

      private void apply(Deque<RecentTransactionEntry> entries) {
         if (this.type == MutationType.CLEAR) {
            entries.clear();
            return;
         }

         applyAdd(entries, this.entry, this.maxRecords, this.mergeDuplicates, this.clearOnLimit);
      }
   }

   private static enum MutationType {
      ADD,
      CLEAR;
   }
}
