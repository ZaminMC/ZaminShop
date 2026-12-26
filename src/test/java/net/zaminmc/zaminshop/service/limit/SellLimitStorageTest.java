package net.zaminmc.zaminshop.service.limit;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SellLimitStorageTest {

   @Test
   @DisplayName("LimitBucket tracks money and item totals and resets cleanly")
   void limitBucketTracksTotalsAndResets() {
      SellLimitStorage.LimitBucket bucket = new SellLimitStorage.LimitBucket();
      bucket.setKey("2026-10-14");
      assertEquals("2026-10-14", bucket.getKey());

      bucket.addMoney(250.75D);
      bucket.addItems(12);
      assertEquals(250.75D, bucket.getMoney(), 0.001);
      assertEquals(12, bucket.getItems());

      SellLimitStorage.ItemBucket itemBucket = bucket.getOrCreateItem("blocks:diamond");
      assertNotNull(itemBucket);
      assertSame(itemBucket, bucket.getOrCreateItem("blocks:diamond"));
      itemBucket.addMoney(100.0D);
      itemBucket.addItems(5);
      assertEquals(100.0D, itemBucket.getMoney(), 0.001);
      assertEquals(5, itemBucket.getItems());

      bucket.resetFor("2026-10-15");
      assertEquals("2026-10-15", bucket.getKey());
      assertEquals(0.0D, bucket.getMoney(), 0.001);
      assertEquals(0, bucket.getItems());

      SellLimitStorage.ItemBucket newItemBucket = bucket.getOrCreateItem("blocks:diamond");
      assertEquals(0.0D, newItemBucket.getMoney(), 0.001);
      assertEquals(0, newItemBucket.getItems());
   }

   @Test
   @DisplayName("LimitBucket serializes and deserializes accurately")
   void limitBucketSerializationRoundTrip() {
      SellLimitStorage.LimitBucket original = new SellLimitStorage.LimitBucket();
      original.setKey("2026-W42");
      original.addMoney(1234.50D);
      original.addItems(55);

      SellLimitStorage.ItemBucket ironBucket = original.getOrCreateItem("shop:iron");
      ironBucket.addMoney(34.50D);
      ironBucket.addItems(10);

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection section = yaml.createSection("bucket");
      original.serialize(section);

      SellLimitStorage.LimitBucket deserialized = SellLimitStorage.LimitBucket.deserialize(section);
      assertEquals("2026-W42", deserialized.getKey());
      assertEquals(1234.50D, deserialized.getMoney(), 0.001);
      assertEquals(55, deserialized.getItems());

      SellLimitStorage.ItemBucket loadedItem = deserialized.getOrCreateItem("shop:iron");
      assertEquals(34.50D, loadedItem.getMoney(), 0.001);
      assertEquals(10, loadedItem.getItems());
   }

   @Test
   @DisplayName("PlayerSellLimitState serializes and deserializes daily and weekly buckets")
   void playerSellLimitStateSerializationRoundTrip() {
      SellLimitStorage.PlayerSellLimitState state = new SellLimitStorage.PlayerSellLimitState();
      state.getDaily().setKey("2026-10-14");
      state.getDaily().addMoney(50.0D);
      state.getDaily().addItems(2);

      state.getWeekly().setKey("2026-W42");
      state.getWeekly().addMoney(300.0D);
      state.getWeekly().addItems(15);

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection section = yaml.createSection("playerState");
      state.serialize(section);

      SellLimitStorage.PlayerSellLimitState loaded = SellLimitStorage.PlayerSellLimitState.deserialize(section);
      assertEquals("2026-10-14", loaded.getDaily().getKey());
      assertEquals(50.0D, loaded.getDaily().getMoney(), 0.001);
      assertEquals(2, loaded.getDaily().getItems());

      assertEquals("2026-W42", loaded.getWeekly().getKey());
      assertEquals(300.0D, loaded.getWeekly().getMoney(), 0.001);
      assertEquals(15, loaded.getWeekly().getItems());
   }

   @Test
   @DisplayName("SellLimitStorage loads existing file and flushes modifications to disk")
   void storageLoadsAndFlushesFile(@TempDir Path tempDir) {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("TestLogger"));

      SellLimitStorage storage = new SellLimitStorage(plugin);
      UUID playerId = UUID.randomUUID();

      SellLimitStorage.PlayerSellLimitState state = storage.getOrCreate(playerId);
      assertNotNull(state);
      assertSame(state, storage.getOrCreate(playerId));

      state.getDaily().setKey("2026-10-14");
      state.getDaily().addMoney(100.0D);
      state.getDaily().addItems(4);

      storage.markDirty();
      storage.flushNow();

      File storageFile = new File(tempDir.toFile(), "sell-limits.yml");
      assertTrue(storageFile.exists());

      // Reload into a new storage instance to verify persistence
      SellLimitStorage reloadedStorage = new SellLimitStorage(plugin);
      SellLimitStorage.PlayerSellLimitState reloadedState = reloadedStorage.getOrCreate(playerId);

      assertEquals("2026-10-14", reloadedState.getDaily().getKey());
      assertEquals(100.0D, reloadedState.getDaily().getMoney(), 0.001);
      assertEquals(4, reloadedState.getDaily().getItems());

      storage.shutdown();
      reloadedStorage.shutdown();
   }

   @Test
   @DisplayName("SellLimitStorage gracefully ignores invalid UUID player entries in file")
   void storageIgnoresInvalidPlayerUuidInConfig(@TempDir Path tempDir) throws IOException {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      when(plugin.getDataFolder()).thenReturn(tempDir.toFile());
      when(plugin.getLogger()).thenReturn(Logger.getLogger("TestLogger"));

      File storageFile = new File(tempDir.toFile(), "sell-limits.yml");
      YamlConfiguration initialConfig = new YamlConfiguration();
      ConfigurationSection players = initialConfig.createSection("players");
      players.createSection("not-a-valid-uuid");
      initialConfig.save(storageFile);

      SellLimitStorage storage = new SellLimitStorage(plugin);
      verify(plugin).warning(contains("ignored invalid sell limit entry for player key 'not-a-valid-uuid'"));

      storage.shutdown();
   }
}
