package com.zamin.zaminshop.service.favorite;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.data.DataManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class FavoriteStorage {
   private final ZaminShopPlugin main;
   private final File legacyFile;
   private final Map<UUID, Set<String>> favoritesByPlayer = new LinkedHashMap<>();
   private boolean initialized;

   public FavoriteStorage(ZaminShopPlugin main) {
      this.main = main;
      this.legacyFile = new File(main.getDataFolder(), "favorites.yml");
   }

   public synchronized boolean toggle(UUID playerId, String favoriteKey) {
      this.ensureInitialized();
      Set<String> entries = (Set)this.favoritesByPlayer.computeIfAbsent(playerId, (ignored) -> new LinkedHashSet<>());
      boolean added;
      if (entries.contains(favoriteKey)) {
         entries.remove(favoriteKey);
         added = false;
      } else {
         entries.add(favoriteKey);
         added = true;
      }

      this.persistFavorite(playerId, favoriteKey, added);
      return added;
   }

   public synchronized boolean remove(UUID playerId, String favoriteKey) {
      this.ensureInitialized();
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      if (entries == null) {
         return false;
      } else {
         boolean removed = entries.remove(favoriteKey);
         if (removed) {
            this.persistFavorite(playerId, favoriteKey, false);
         }

         return removed;
      }
   }

   public synchronized boolean contains(UUID playerId, String favoriteKey) {
      this.ensureInitialized();
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      return entries != null && entries.contains(favoriteKey);
   }

   public synchronized List<String> get(UUID playerId) {
      this.ensureInitialized();
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      return entries == null ? new ArrayList<>() : new ArrayList<>(entries);
   }

   public synchronized int size(UUID playerId) {
      this.ensureInitialized();
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      return entries == null ? 0 : entries.size();
   }

   public synchronized void clear(UUID playerId) {
      this.ensureInitialized();
      if (this.favoritesByPlayer.remove(playerId) != null) {
         this.replaceFavorites(playerId, Collections.emptySet());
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

      this.favoritesByPlayer.clear();
      String sql = "SELECT player_uuid, favorite_key FROM " + dataManager.getFavoritesTableName() + " ORDER BY player_uuid ASC, created_at ASC, favorite_key ASC";

      try (java.sql.PreparedStatement statement = dataManager.getConnection().prepareStatement(sql);
           java.sql.ResultSet resultSet = statement.executeQuery()) {
         while(resultSet.next()) {
            UUID playerId = UUID.fromString(resultSet.getString("player_uuid"));
            String favoriteKey = resultSet.getString("favorite_key");
            if (favoriteKey == null || favoriteKey.trim().isEmpty()) {
               continue;
            }

            this.favoritesByPlayer.computeIfAbsent(playerId, ignored -> new LinkedHashSet<>()).add(favoriteKey);
         }
      } catch (Exception exception) {
         this.main.getLogger().log(Level.SEVERE, "Failed to load favorites from database", exception);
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
            List<String> values = players.getStringList(uuidText + ".entries");
            Set<String> merged = this.favoritesByPlayer.computeIfAbsent(playerId, ignored -> new LinkedHashSet<>());
            if (merged.addAll(values)) {
               this.replaceFavorites(playerId, merged);
               migrated = true;
            }
         } catch (IllegalArgumentException exception) {
            this.main.warning("Warning: ignored invalid favorites entry for player key '" + uuidText + "'.");
         }
      }

      if (migrated) {
         this.main.info("Migrated legacy favorites.yml data into the configured database backend.");
      }

      this.archiveLegacyFile();
   }

   private void archiveLegacyFile() {
      File archivedFile = new File(this.legacyFile.getParentFile(), this.legacyFile.getName() + ".migrated");
      try {
         Files.move(this.legacyFile.toPath(), archivedFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException exception) {
         this.main.getLogger().log(Level.WARNING, "Failed to archive migrated favorites.yml file", exception);
      }
   }

   private void persistFavorite(UUID playerId, String favoriteKey, boolean present) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null || favoriteKey == null) {
         return;
      }

      dataManager.executeAsync(() -> {
         try {
            if (present) {
               try (java.sql.PreparedStatement statement = dataManager.getConnection().prepareStatement("REPLACE INTO " + dataManager.getFavoritesTableName() + " (player_uuid, favorite_key, created_at) VALUES (?, ?, ?)")) {
                  statement.setString(1, playerId.toString());
                  statement.setString(2, favoriteKey);
                  statement.setLong(3, System.currentTimeMillis());
                  statement.executeUpdate();
               }
            } else {
               try (java.sql.PreparedStatement statement = dataManager.getConnection().prepareStatement("DELETE FROM " + dataManager.getFavoritesTableName() + " WHERE player_uuid=? AND favorite_key=?")) {
                  statement.setString(1, playerId.toString());
                  statement.setString(2, favoriteKey);
                  statement.executeUpdate();
               }
            }
         } catch (Exception exception) {
            this.main.getLogger().log(Level.SEVERE, "Failed to persist favorite entry", exception);
         }
      });
   }

   private void replaceFavorites(UUID playerId, Set<String> entries) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      List<String> snapshot = entries == null ? Collections.emptyList() : new ArrayList<>(entries);
      dataManager.executeAsync(() -> {
         try {
            dataManager.getConnection().setAutoCommit(false);
            try (java.sql.PreparedStatement delete = dataManager.getConnection().prepareStatement("DELETE FROM " + dataManager.getFavoritesTableName() + " WHERE player_uuid=?")) {
               delete.setString(1, playerId.toString());
               delete.executeUpdate();
            }

            if (!snapshot.isEmpty()) {
               try (java.sql.PreparedStatement insert = dataManager.getConnection().prepareStatement("INSERT INTO " + dataManager.getFavoritesTableName() + " (player_uuid, favorite_key, created_at) VALUES (?, ?, ?)")) {
                  long createdAt = System.currentTimeMillis();
                  for(String favoriteKey : snapshot) {
                     insert.setString(1, playerId.toString());
                     insert.setString(2, favoriteKey);
                     insert.setLong(3, createdAt++);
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
               this.main.getLogger().log(Level.SEVERE, "Failed to rollback favorite storage transaction", rollbackException);
            }
            this.main.getLogger().log(Level.SEVERE, "Failed to rewrite favorite entries", exception);
         } finally {
            try {
               dataManager.getConnection().setAutoCommit(true);
            } catch (Exception ignored) {
            }
         }
      });
   }
}
