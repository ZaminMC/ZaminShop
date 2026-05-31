package com.zamin.zaminshop.service.recent;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecentTransactionStorageTest {
   @TempDir
   Path tempDir;

   @Test
   void addCapsHistoryAndKeepsNewestFirst() {
      ZaminShopPlugin plugin = this.mockPlugin();
      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      UUID playerId = UUID.randomUUID();

      storage.add(playerId, new RecentTransactionEntry("blocks", "stone", RecentTransactionAction.BUY, 1, 5.0D, 100L), 2);
      storage.add(playerId, new RecentTransactionEntry("blocks", "dirt", RecentTransactionAction.SELL, 2, 6.0D, 200L), 2);
      storage.add(playerId, new RecentTransactionEntry("food", "bread", RecentTransactionAction.BUY, 3, 7.0D, 300L), 2);

      List<RecentTransactionEntry> entries = storage.get(playerId);
      assertEquals(2, entries.size());
      assertEquals("bread", entries.get(0).getItemId());
      assertEquals("dirt", entries.get(1).getItemId());
      storage.shutdown();
   }

   @Test
   void shutdownPersistsEntriesForReload() {
      ZaminShopPlugin plugin = this.mockPlugin();
      UUID playerId = UUID.randomUUID();

      RecentTransactionStorage storage = new RecentTransactionStorage(plugin);
      storage.add(playerId, new RecentTransactionEntry("blocks", "stone", RecentTransactionAction.BUY, 4, 9.5D, 400L), 5);
      storage.shutdown();

      RecentTransactionStorage reloaded = new RecentTransactionStorage(plugin);
      List<RecentTransactionEntry> entries = reloaded.get(playerId);
      assertEquals(1, entries.size());
      assertEquals("stone", entries.get(0).getItemId());
      assertEquals(4, entries.get(0).getAmount());
      reloaded.shutdown();
   }

   private ZaminShopPlugin mockPlugin() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("RecentTransactionStorageTest"));
      return plugin;
   }
}
