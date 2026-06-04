package com.zamin.zaminshop.service.recent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.data.DataManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class RecentTransactionStorage {
   private final ZaminShopPlugin main;
   private final File legacyFile;
   private final Map<UUID, Deque<RecentTransactionEntry>> entriesByPlayer = new HashMap<>();
   private boolean initialized;

   public RecentTransactionStorage(ZaminShopPlugin main) {
      this.main = main;
      this.legacyFile = new File(main.getDataFolder(), "recent-transactions.yml");
   }

   public synchronized List<RecentTransactionEntry> get(UUID playerId) {
      this.ensureInitialized();
      Deque<RecentTransactionEntry> entries = this.entriesByPlayer.get(playerId);
      return entries == null ? new ArrayList<>() : new ArrayList<>(entries);
   }

   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords) {
      this.ensureInitialized();
      Deque<RecentTransactionEntry> entries = (Deque)this.entriesByPlayer.computeIfAbsent(playerId, (ignored) -> new ArrayDeque<>());
      entries.addFirst(entry);

      while(entries.size() > maxRecords) {
         entries.removeLast();
      }

      this.replaceEntries(playerId, entries);
   }

   public synchronized void clear(UUID playerId) {
      this.ensureInitialized();
      if (this.entriesByPlayer.remove(playerId) != null) {
         this.replaceEntries(playerId, new ArrayDeque<>());
      }
   }

   public synchronized void shutdown() {
   }

   public synchronized void initialize() {
      if (this.initialized) {
         return;
      }

      this.loadFromDatabase();
      this.migrateLegacyFile();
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

   private void migrateLegacyFile() {
      if (!this.legacyFile.exists()) {
         return;
      }

      YamlConfiguration config = YamlConfiguration.loadConfiguration(this.legacyFile);
      ConfigurationSection players = config.getConfigurationSection("players");
      if (players == null) {
         this.archiveLegacyFile();
         return;
      }

      boolean migrated = false;
      for(String uuidText : players.getKeys(false)) {
         try {
            UUID playerId = UUID.fromString(uuidText);
            ConfigurationSection playerSection = players.getConfigurationSection(uuidText);
            if (playerSection == null) {
               continue;
            }

            Deque<RecentTransactionEntry> entries = new ArrayDeque<>();
            for(String key : playerSection.getKeys(false)) {
               ConfigurationSection entrySection = playerSection.getConfigurationSection(key);
               if (entrySection != null) {
                  try {
                     entries.addLast(new RecentTransactionEntry(entrySection.getString("shopId", ""), entrySection.getString("itemId", ""), RecentTransactionAction.valueOf(entrySection.getString("action", "BUY")), Math.max(1, entrySection.getInt("amount", 1)), entrySection.getDouble("price", 0.0D), entrySection.getLong("timestamp", 0L)));
                  } catch (IllegalArgumentException ignored) {
                  }
               }
            }

            if (!entries.isEmpty()) {
               Deque<RecentTransactionEntry> cachedEntries = this.entriesByPlayer.computeIfAbsent(playerId, ignored -> new ArrayDeque<>());
               if (cachedEntries.isEmpty()) {
                  cachedEntries.addAll(entries);
                  this.replaceEntries(playerId, cachedEntries);
                  migrated = true;
               }
            }
         } catch (IllegalArgumentException exception) {
            this.main.warning(Lang.WARN_RECENT_INVALID_PLAYER_KEY.format("%playerKey%", uuidText));
         }
      }

      if (migrated) {
         this.main.info("Migrated legacy recent-transactions.yml data into the configured database backend.");
      }

      this.archiveLegacyFile();
   }

   private void archiveLegacyFile() {
      File archivedFile = new File(this.legacyFile.getParentFile(), this.legacyFile.getName() + ".migrated");
      try {
         Files.move(this.legacyFile.toPath(), archivedFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException exception) {
         this.main.getLogger().log(Level.WARNING, "Failed to archive migrated recent-transactions.yml file", exception);
      }
   }

   private void replaceEntries(UUID playerId, Deque<RecentTransactionEntry> entries) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      List<RecentTransactionEntry> snapshot = entries == null ? new ArrayList<>() : new ArrayList<>(entries);
      dataManager.executeAsync(() -> {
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
      });
   }
}
