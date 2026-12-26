package net.zaminmc.zaminshop.service.recent;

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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecentTransactionStorageTest {
   @TempDir
   Path tempDir;

   @Test
   void addCapsHistoryAndKeepsNewestFirst() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      UUID playerId = UUID.randomUUID();

      storage.add(playerId, new RecentTransactionEntry("blocks", "stone", RecentTransactionAction.BUY, 1, 5.0D, 100L), 2);
      storage.add(playerId, new RecentTransactionEntry("blocks", "dirt", RecentTransactionAction.SELL, 2, 6.0D, 200L), 2);
      storage.add(playerId, new RecentTransactionEntry("food", "bread", RecentTransactionAction.BUY, 3, 7.0D, 300L), 2);
      this.awaitRecentCount(dataManager, playerId, 2);

      List<RecentTransactionEntry> entries = storage.get(playerId);
      assertEquals(2, entries.size());
      assertEquals("bread", entries.get(0).getItemId());
      assertEquals("dirt", entries.get(1).getItemId());
      storage.shutdown();
      dataManager.shutdown();
   }

   @Test
   void shutdownPersistsEntriesForReload() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      UUID playerId = UUID.randomUUID();

      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      storage.add(playerId, new RecentTransactionEntry("blocks", "stone", RecentTransactionAction.BUY, 4, 9.5D, 400L), 5);
      this.awaitRecentCount(dataManager, playerId, 1);
      storage.shutdown();

      RecentTransactionStorage reloaded = new RecentTransactionStorage(plugin);
      reloaded.initialize();
      reloaded.preload(playerId).join();
      List<RecentTransactionEntry> entries = reloaded.get(playerId);
      assertEquals(1, entries.size());
      assertEquals("stone", entries.get(0).getItemId());
      assertEquals(4, entries.get(0).getAmount());
      reloaded.shutdown();
      dataManager.shutdown();
   }

   @Test
   void mergeDuplicatesKeepsOnlyNewestMatchingEntry() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      UUID playerId = UUID.randomUUID();
      storage.add(playerId, new RecentTransactionEntry("blocks", "diamond_block", RecentTransactionAction.BUY, 1, 50.0D, 100L), 20, true);
      storage.add(playerId, new RecentTransactionEntry("blocks", "diamond_block", RecentTransactionAction.BUY, 9, 450.0D, 200L), 20, true);
      storage.add(playerId, new RecentTransactionEntry("blocks", "diamond_block", RecentTransactionAction.SELL, 1, 25.0D, 300L), 20, true);
      this.awaitRecentCount(dataManager, playerId, 2);

      List<RecentTransactionEntry> entries = storage.get(playerId);
      assertEquals(2, entries.size());
      assertEquals(RecentTransactionAction.SELL, entries.get(0).getAction());
      assertEquals(RecentTransactionAction.BUY, entries.get(1).getAction());
      assertEquals(9, entries.get(1).getAmount());
      storage.shutdown();
      dataManager.shutdown();
   }

   @Test
   void shutdownFlushesLatestStateFromLargeBurst() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      UUID playerId = UUID.randomUUID();
      for (int index = 0; index < 1000; index++) {
         storage.add(
            playerId,
            new RecentTransactionEntry("blocks", "item-" + index, RecentTransactionAction.BUY, 1, index, index),
            20
         );
      }

      storage.shutdown();
      assertEquals(20, dataManager.countRecentEntries(playerId));

      RecentTransactionStorage reloaded = new RecentTransactionStorage(plugin);
      reloaded.initialize();
      reloaded.preload(playerId).join();
      List<RecentTransactionEntry> entries = reloaded.get(playerId);
      assertEquals(20, entries.size());
      assertEquals("item-999", entries.get(0).getItemId());
      assertEquals("item-980", entries.get(19).getItemId());
      reloaded.shutdown();
      dataManager.shutdown();
   }

   @Test
   void initializeDoesNotScanWholeRecentTableAndPreloadLoadsOnlyOnePlayer() throws Exception {
      TestDataManager dataManager = null;
      ZaminShopPlugin plugin = this.mockPlugin(dataManager);
      dataManager = new TestDataManager(plugin);
      when(plugin.getDataManager()).thenReturn(dataManager);
      dataManager.open();
      dataManager.setup();

      UUID firstPlayer = UUID.randomUUID();
      UUID secondPlayer = UUID.randomUUID();
      dataManager.insertRecent(firstPlayer, 0, "blocks", "stone", RecentTransactionAction.BUY, 1, 5.0D, 100L);
      dataManager.insertRecent(secondPlayer, 0, "food", "bread", RecentTransactionAction.SELL, 2, 6.0D, 200L);

      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      storage.initialize();
      assertEquals(0, dataManager.recentLoadQueries);

      storage.preload(firstPlayer).join();

      assertEquals(1, dataManager.recentLoadQueries);
      List<RecentTransactionEntry> firstEntries = storage.get(firstPlayer);
      assertEquals(1, firstEntries.size());
      assertEquals("stone", firstEntries.get(0).getItemId());
      assertEquals(0, storage.get(secondPlayer).size());

      storage.shutdown();
      dataManager.shutdown();
   }

   private ZaminShopPlugin mockPlugin(DataManager dataManager) {
      Settings.databaseTableNamePlayers = "players";
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("RecentTransactionStorageTest"));
      when(plugin.getDataManager()).thenReturn(dataManager);
      return plugin;
   }

   private void awaitRecentCount(TestDataManager dataManager, UUID playerId, int expectedCount) throws Exception {
      long deadline = System.currentTimeMillis() + 2000L;

      while(System.currentTimeMillis() < deadline) {
         if (dataManager.countRecentEntries(playerId) == expectedCount) {
            return;
         }

         Thread.sleep(25L);
      }

      assertEquals(expectedCount, dataManager.countRecentEntries(playerId));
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

      private int countRecentEntries(UUID playerId) {
         try (PreparedStatement statement = this.getConnection().prepareStatement("SELECT COUNT(*) FROM " + this.recentTransactionsTableName + " WHERE player_uuid=?")) {
            statement.setString(1, playerId.toString());
            try (java.sql.ResultSet resultSet = statement.executeQuery()) {
               return resultSet.next() ? resultSet.getInt(1) : 0;
            }
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }
      }

      private int recentLoadQueries;

      private void insertRecent(UUID playerId, int entryIndex, String shopId, String itemId, RecentTransactionAction action, int amount, double price, long timestamp) {
         try (PreparedStatement statement = this.getConnection().prepareStatement("INSERT INTO " + this.recentTransactionsTableName + " (player_uuid, entry_index, shop_id, item_id, action, amount, price, timestamp) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, playerId.toString());
            statement.setInt(2, entryIndex);
            statement.setString(3, shopId);
            statement.setString(4, itemId);
            statement.setString(5, action.name());
            statement.setInt(6, amount);
            statement.setDouble(7, price);
            statement.setLong(8, timestamp);
            statement.executeUpdate();
         } catch (SQLException exception) {
            throw new RuntimeException(exception);
         }
      }

      @Override
      public <T> java.util.concurrent.CompletableFuture<T> submit(DatabaseTask<T> task) {
         recentLoadQueries++;
         return super.submit(task);
      }
   }
}
