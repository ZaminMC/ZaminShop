package com.zamin.zaminshop.service.favorite;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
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
   void togglePersistsAndReloadsFavorites() {
      ZaminShopPlugin plugin = this.mockPlugin();
      FavoriteStorage storage = new FavoriteStorage(plugin);
      UUID playerId = UUID.randomUUID();

      assertTrue(storage.toggle(playerId, "blocks:stone"));
      assertTrue(storage.toggle(playerId, "food:bread"));
      assertEquals(2, storage.size(playerId));
      storage.shutdown();

      FavoriteStorage reloaded = new FavoriteStorage(plugin);
      List<String> values = reloaded.get(playerId);
      assertEquals(2, values.size());
      assertTrue(values.contains("blocks:stone"));
      assertTrue(values.contains("food:bread"));
      reloaded.shutdown();
   }

   @Test
   void secondToggleRemovesExistingFavorite() {
      ZaminShopPlugin plugin = this.mockPlugin();
      FavoriteStorage storage = new FavoriteStorage(plugin);
      UUID playerId = UUID.randomUUID();

      assertTrue(storage.toggle(playerId, "blocks:stone"));
      assertFalse(storage.toggle(playerId, "blocks:stone"));
      assertEquals(0, storage.size(playerId));
      storage.shutdown();
   }

   private ZaminShopPlugin mockPlugin() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(this.tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("FavoriteStorageTest"));
      return plugin;
   }
}
