package net.zaminmc.zaminshop.service.favorite;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.data.DataManager;

public class FavoriteStorage {
   private final ZaminShopPlugin main;
   private final Map<UUID, PlayerFavoriteState> favoritesByPlayer = new LinkedHashMap<UUID, PlayerFavoriteState>();
   private boolean initialized;

   public FavoriteStorage(ZaminShopPlugin main) {
      this.main = main;
   }

   public synchronized CompletableFuture<Void> preload(UUID playerId) {
      this.ensureInitialized();
      return this.preloadState(playerId);
   }

   public synchronized boolean isLoaded(UUID playerId) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.favoritesByPlayer.get(playerId);
      return state != null && state.loaded;
   }

   public synchronized boolean toggle(UUID playerId, String favoriteKey) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.state(playerId);
      boolean added;
      if (state.entries.contains(favoriteKey)) {
         state.entries.remove(favoriteKey);
         state.pendingMutations.add(FavoriteMutation.remove(favoriteKey));
         added = false;
      } else {
         state.entries.add(favoriteKey);
         state.pendingMutations.add(FavoriteMutation.add(favoriteKey));
         added = true;
      }

      if (state.loaded) {
         this.persistFavorite(playerId, favoriteKey, added);
      } else {
         this.preloadState(playerId);
      }

      return added;
   }

   public synchronized boolean remove(UUID playerId, String favoriteKey) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.state(playerId);
      boolean removed = state.entries.remove(favoriteKey);
      state.pendingMutations.add(FavoriteMutation.remove(favoriteKey));
      if (state.loaded) {
         this.persistFavorite(playerId, favoriteKey, false);
      } else {
         this.preloadState(playerId);
      }

      return removed;
   }

   public synchronized boolean contains(UUID playerId, String favoriteKey) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.state(playerId);
      if (!state.loaded) {
         this.preloadState(playerId);
      }

      return state.entries.contains(favoriteKey);
   }

   public synchronized List<String> get(UUID playerId) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.state(playerId);
      if (!state.loaded) {
         this.preloadState(playerId);
      }

      return new ArrayList<String>(state.entries);
   }

   public synchronized int size(UUID playerId) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.state(playerId);
      if (!state.loaded) {
         this.preloadState(playerId);
      }

      return state.entries.size();
   }

   public synchronized void clear(UUID playerId) {
      this.ensureInitialized();
      PlayerFavoriteState state = this.state(playerId);
      state.entries.clear();
      state.pendingMutations.clear();
      state.pendingMutations.add(FavoriteMutation.clear());
      if (state.loaded) {
         this.replaceFavorites(playerId, Collections.<String>emptySet());
      } else {
         this.preloadState(playerId);
      }
   }

   public synchronized void unload(UUID playerId) {
      PlayerFavoriteState state = this.favoritesByPlayer.get(playerId);
      if (state == null) {
         return;
      }

      if (!state.loaded && state.loadFuture != null) {
         state.evictWhenLoaded = true;
         return;
      }

      this.favoritesByPlayer.remove(playerId);
      if (state.loaded && !state.pendingMutations.isEmpty()) {
         this.replaceFavorites(playerId, state.entries);
      }
   }

   public void shutdown() {
      List<CompletableFuture<Void>> loadFutures = new ArrayList<CompletableFuture<Void>>();
      synchronized(this) {
         for (PlayerFavoriteState state : this.favoritesByPlayer.values()) {
            if (state.loadFuture != null) {
               loadFutures.add(state.loadFuture);
            }
         }
      }
      for (CompletableFuture<Void> loadFuture : loadFutures) {
         loadFuture.join();
      }

      synchronized(this) {
         for (Map.Entry<UUID, PlayerFavoriteState> entry : new ArrayList<Map.Entry<UUID, PlayerFavoriteState> >(this.favoritesByPlayer.entrySet())) {
            UUID playerId = entry.getKey();
            PlayerFavoriteState state = entry.getValue();
            if (state.loaded && !state.pendingMutations.isEmpty()) {
               this.replaceFavorites(playerId, state.entries);
            }
         }
         this.favoritesByPlayer.clear();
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

   private PlayerFavoriteState state(UUID playerId) {
      return (PlayerFavoriteState)this.favoritesByPlayer.computeIfAbsent(playerId, (ignored) -> new PlayerFavoriteState());
   }

   private CompletableFuture<Void> preloadState(UUID playerId) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return CompletableFuture.completedFuture(null);
      }

      PlayerFavoriteState state = this.state(playerId);
      if (state.loaded) {
         return CompletableFuture.completedFuture(null);
      }

      if (state.loadFuture != null) {
         return state.loadFuture;
      }

      state.loadFuture = dataManager.submit(connection -> {
         List<String> loadedEntries = new ArrayList<String>();
         String sql = "SELECT favorite_key FROM " + dataManager.getFavoritesTableName() + " WHERE player_uuid=? ORDER BY created_at ASC, favorite_key ASC";
         try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerId.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
               while (resultSet.next()) {
                  String favoriteKey = resultSet.getString("favorite_key");
                  if (favoriteKey != null && !favoriteKey.trim().isEmpty()) {
                     loadedEntries.add(favoriteKey);
                  }
               }
            }
         }
         return loadedEntries;
      }).handle((loadedEntries, error) -> {
         synchronized(this) {
            PlayerFavoriteState current = this.favoritesByPlayer.get(playerId);
            if (current == null) {
               return null;
            }

            if (error != null) {
               this.main.getLogger().log(Level.SEVERE, "Failed to load favorites for " + playerId, error);
               current.loaded = true;
               current.loadFuture = null;
               return null;
            }

            LinkedHashSet<String> restored = new LinkedHashSet<String>(loadedEntries);
            for (FavoriteMutation mutation : current.pendingMutations) {
               mutation.apply(restored);
            }

            current.entries.clear();
            current.entries.addAll(restored);
            current.loaded = true;
            boolean hasPendingMutations = !current.pendingMutations.isEmpty();
            current.loadFuture = null;
            if (hasPendingMutations) {
               this.replaceFavorites(playerId, current.entries);
               current.pendingMutations.clear();
            }
            if (current.evictWhenLoaded) {
               this.favoritesByPlayer.remove(playerId);
            }
            return null;
         }
      });
      return state.loadFuture;
   }

   private void persistFavorite(UUID playerId, String favoriteKey, boolean present) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null || favoriteKey == null) {
         return;
      }

      dataManager.executeAsync(() -> {
         try {
            if (present) {
               try (PreparedStatement statement = dataManager.getConnection().prepareStatement("REPLACE INTO " + dataManager.getFavoritesTableName() + " (player_uuid, favorite_key, created_at) VALUES (?, ?, ?)")) {
                  statement.setString(1, playerId.toString());
                  statement.setString(2, favoriteKey);
                  statement.setLong(3, System.currentTimeMillis());
                  statement.executeUpdate();
               }
            } else {
               try (PreparedStatement statement = dataManager.getConnection().prepareStatement("DELETE FROM " + dataManager.getFavoritesTableName() + " WHERE player_uuid=? AND favorite_key=?")) {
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

   private void replaceFavorites(UUID playerId, java.util.Collection<String> entries) {
      DataManager dataManager = this.main.getDataManager();
      if (dataManager == null || playerId == null) {
         return;
      }

      List<String> snapshot = entries == null ? Collections.<String>emptyList() : new ArrayList<String>(entries);
      dataManager.executeAsync(() -> {
         try {
            dataManager.getConnection().setAutoCommit(false);
            try (PreparedStatement delete = dataManager.getConnection().prepareStatement("DELETE FROM " + dataManager.getFavoritesTableName() + " WHERE player_uuid=?")) {
               delete.setString(1, playerId.toString());
               delete.executeUpdate();
            }

            if (!snapshot.isEmpty()) {
               try (PreparedStatement insert = dataManager.getConnection().prepareStatement("INSERT INTO " + dataManager.getFavoritesTableName() + " (player_uuid, favorite_key, created_at) VALUES (?, ?, ?)")) {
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

   private static final class PlayerFavoriteState {
      private final LinkedHashSet<String> entries = new LinkedHashSet<String>();
      private final List<FavoriteMutation> pendingMutations = new ArrayList<FavoriteMutation>();
      private boolean loaded;
      private boolean evictWhenLoaded;
      private CompletableFuture<Void> loadFuture;
   }

   private static final class FavoriteMutation {
      private final MutationType type;
      private final String favoriteKey;

      private FavoriteMutation(MutationType type, String favoriteKey) {
         this.type = type;
         this.favoriteKey = favoriteKey;
      }

      private static FavoriteMutation add(String favoriteKey) {
         return new FavoriteMutation(MutationType.ADD, favoriteKey);
      }

      private static FavoriteMutation remove(String favoriteKey) {
         return new FavoriteMutation(MutationType.REMOVE, favoriteKey);
      }

      private static FavoriteMutation clear() {
         return new FavoriteMutation(MutationType.CLEAR, null);
      }

      private void apply(LinkedHashSet<String> target) {
         if (this.type == MutationType.CLEAR) {
            target.clear();
         } else if (this.type == MutationType.ADD) {
            target.add(this.favoriteKey);
         } else if (this.type == MutationType.REMOVE) {
            target.remove(this.favoriteKey);
         }
      }
   }

   private static enum MutationType {
      ADD,
      REMOVE,
      CLEAR;
   }
}
