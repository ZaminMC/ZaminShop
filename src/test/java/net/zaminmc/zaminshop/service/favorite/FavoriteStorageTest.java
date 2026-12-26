package net.zaminmc.zaminshop.service.favorite;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.DataManager;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FavoriteStorageTest {
   @TempDir
   Path tempDir;

   @Test
   void togglePersistsAndReloadsFavorites() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      FavoriteStorage storage = new FavoriteStorage(plugin);
      UUID playerId = UUID.randomUUID();

      assertTrue(storage.toggle(playerId, "blocks:stone"));
      assertTrue(storage.toggle(playerId, "food:bread"));
      assertEquals(2, storage.size(playerId));
      this.awaitFavoriteCount(dataManager, playerId, 2);
      storage.shutdown();

      FavoriteStorage reloaded = new FavoriteStorage(plugin);
      reloaded.initialize();
      reloaded.preload(playerId).join();
      List<String> values = reloaded.get(playerId);
      assertEquals(2, values.size());
      assertTrue(values.contains("blocks:stone"));
      assertTrue(values.contains("food:bread"));
      reloaded.shutdown();
      dataManager.shutdown();
   }

   @Test
   void secondToggleRemovesExistingFavorite() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      FavoriteStorage storage = new FavoriteStorage(plugin);
      UUID playerId = UUID.randomUUID();

      assertTrue(storage.toggle(playerId, "blocks:stone"));
      assertFalse(storage.toggle(playerId, "blocks:stone"));
      assertEquals(0, storage.size(playerId));
      this.awaitFavoriteCount(dataManager, playerId, 0);
      storage.shutdown();
      dataManager.shutdown();
   }

   @Test
   void initializeDoesNotScanWholeFavoritesTableAndPreloadLoadsOnlyOnePlayer() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      UUID firstPlayer = UUID.randomUUID();
      UUID secondPlayer = UUID.randomUUID();
      dataManager.insertFavorite(firstPlayer, "blocks:stone", 1L);
      dataManager.insertFavorite(secondPlayer, "food:bread", 2L);

      FavoriteStorage storage = new FavoriteStorage(plugin);
      storage.initialize();
      assertEquals(0, dataManager.favoriteLoadQueries);

      storage.preload(firstPlayer).join();

      assertEquals(1, dataManager.favoriteLoadQueries);
      assertEquals(1, storage.get(firstPlayer).size());
      assertTrue(storage.get(firstPlayer).contains("blocks:stone"));
      // get() intentionally starts an async preload for unloaded players and
      // returns the current entries, so reading it here would race the load.
      // Assert the load state instead: preload(firstPlayer) must not touch
      // the second player's favorites.
      assertFalse(storage.isLoaded(secondPlayer));

      storage.shutdown();
      dataManager.shutdown();
   }

   private ZaminShopPlugin mockPlugin(DataManager dataManager) {
      Settings.databaseTableNamePlayers = "players";
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("FavoriteStorageTest"));
      when(plugin.getDataManager()).thenReturn(dataManager);
      return plugin;
   }

   private void awaitFavoriteCount(TestDataManager dataManager, UUID playerId, int expectedCount) throws Exception {
      long deadline = System.currentTimeMillis() + 2000L;

      while(System.currentTimeMillis() < deadline) {
         if (dataManager.countFavorites(playerId) == expectedCount) {
            return;
         }

         Thread.sleep(25L);
      }

      assertEquals(expectedCount, dataManager.countFavorites(playerId));
   }

   private static class TestDataManager extends DataManager {
      private final String databaseUrl;

      private TestDataManager(ZaminShopPlugin plugin) {
         super(plugin);
         this.databaseUrl = "jdbc:sqlite::memory:";
      }

      @Override
      public void setup() {
         try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.playersTableName + " (`id` INTEGER PRIMARY KEY, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `priceModifiers` TEXT NOT NULL);")) {
            statement.executeUpdate();
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }

         try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.favoritesTableName + " (`player_uuid` TEXT NOT NULL, `favorite_key` TEXT NOT NULL, `created_at` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (`player_uuid`, `favorite_key`));")) {
            statement.executeUpdate();
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }

         try (PreparedStatement statement = this.getConnection().prepareStatement("CREATE TABLE IF NOT EXISTS " + this.recentTransactionsTableName + " (`player_uuid` TEXT NOT NULL, `entry_index` INTEGER NOT NULL, `shop_id` TEXT NOT NULL, `item_id` TEXT NOT NULL, `action` TEXT NOT NULL, `amount` INTEGER NOT NULL, `price` REAL NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY (`player_uuid`, `entry_index`));")) {
            statement.executeUpdate();
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }
      }

      @Override
      public void open() {
         try {
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection(this.databaseUrl);
         } catch (Exception exception) {
            throw new RuntimeException(exception);
         }
      }

      private int countFavorites(UUID playerId) {
         try (PreparedStatement statement = this.getConnection().prepareStatement("SELECT COUNT(*) FROM " + this.favoritesTableName + " WHERE player_uuid=?")) {
            statement.setString(1, playerId.toString());
            try (java.sql.ResultSet resultSet = statement.executeQuery()) {
               return resultSet.next() ? resultSet.getInt(1) : 0;
            }
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }
      }

      private int favoriteLoadQueries;

      private void insertFavorite(UUID playerId, String favoriteKey, long createdAt) {
         try (PreparedStatement statement = this.getConnection().prepareStatement("INSERT INTO " + this.favoritesTableName + " (player_uuid, favorite_key, created_at) VALUES (?, ?, ?)")) {
            statement.setString(1, playerId.toString());
            statement.setString(2, favoriteKey);
            statement.setLong(3, createdAt);
            statement.executeUpdate();
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }
      }

      @Override
      public <T> java.util.concurrent.CompletableFuture<T> submit(DatabaseTask<T> task) {
         favoriteLoadQueries++;
         return super.submit(task);
      }
   }
}
