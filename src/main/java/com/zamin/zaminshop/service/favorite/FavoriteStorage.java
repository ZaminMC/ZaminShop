package com.zamin.zaminshop.service.favorite;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.util.BackgroundExecutors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class FavoriteStorage {
   private final ZaminShopPlugin main;
   private final File file;
   private final ScheduledExecutorService executor;
   private final Map<UUID, Set<String>> favoritesByPlayer = new LinkedHashMap<>();
   private boolean dirty;
   private boolean saveScheduled;

   public FavoriteStorage(ZaminShopPlugin main) {
      this.main = main;
      this.file = new File(main.getDataFolder(), "favorites.yml");
      this.executor = BackgroundExecutors.newSingleThreadScheduler("ZaminShop-Favorites");
      this.load();
   }

   public synchronized boolean toggle(UUID playerId, String favoriteKey) {
      Set<String> entries = (Set)this.favoritesByPlayer.computeIfAbsent(playerId, (ignored) -> new LinkedHashSet<>());
      boolean added;
      if (entries.contains(favoriteKey)) {
         entries.remove(favoriteKey);
         added = false;
      } else {
         entries.add(favoriteKey);
         added = true;
      }

      this.markDirty();
      return added;
   }

   public synchronized boolean remove(UUID playerId, String favoriteKey) {
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      if (entries == null) {
         return false;
      } else {
         boolean removed = entries.remove(favoriteKey);
         if (removed) {
            this.markDirty();
         }

         return removed;
      }
   }

   public synchronized boolean contains(UUID playerId, String favoriteKey) {
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      return entries != null && entries.contains(favoriteKey);
   }

   public synchronized List<String> get(UUID playerId) {
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      return entries == null ? new ArrayList<>() : new ArrayList<>(entries);
   }

   public synchronized int size(UUID playerId) {
      Set<String> entries = (Set)this.favoritesByPlayer.get(playerId);
      return entries == null ? 0 : entries.size();
   }

   public synchronized void clear(UUID playerId) {
      if (this.favoritesByPlayer.remove(playerId) != null) {
         this.markDirty();
      }
   }

   public synchronized void shutdown() {
      this.flushNow();
      this.executor.shutdown();
   }

   private synchronized void markDirty() {
      this.dirty = true;
      if (!this.saveScheduled) {
         this.saveScheduled = true;
         this.executor.schedule(this::saveSafely, 1L, TimeUnit.SECONDS);
      }
   }

   private synchronized void flushNow() {
      this.saveScheduled = false;
      if (this.dirty) {
         this.saveNow();
      }
   }

   private synchronized void load() {
      this.favoritesByPlayer.clear();
      if (!this.file.exists()) {
         return;
      }

      YamlConfiguration config = YamlConfiguration.loadConfiguration(this.file);
      ConfigurationSection players = config.getConfigurationSection("players");
      if (players == null) {
         return;
      }

      for(String uuidText : players.getKeys(false)) {
         try {
            UUID playerId = UUID.fromString(uuidText);
            List<String> values = players.getStringList(uuidText + ".entries");
            this.favoritesByPlayer.put(playerId, new LinkedHashSet<>(values));
         } catch (IllegalArgumentException exception) {
            this.main.warning("Warning: ignored invalid favorites entry for player key '" + uuidText + "'.");
         }
      }
   }

   private void saveSafely() {
      synchronized(this) {
         this.saveScheduled = false;
         if (!this.dirty) {
            return;
         }

         this.saveNow();
      }
   }

   private void saveNow() {
      YamlConfiguration config = new YamlConfiguration();
      ConfigurationSection players = config.createSection("players");

      for(Map.Entry<UUID, Set<String>> entry : this.favoritesByPlayer.entrySet()) {
         players.set(entry.getKey().toString() + ".entries", new ArrayList<>(entry.getValue()));
      }

      File tempFile = new File(this.file.getParentFile(), this.file.getName() + ".tmp");

      try {
         config.save(tempFile);
         Files.move(tempFile.toPath(), this.file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         this.dirty = false;
      } catch (IOException exception) {
         try {
            Files.move(tempFile.toPath(), this.file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            this.dirty = false;
         } catch (IOException fallbackException) {
            this.main.getLogger().log(Level.SEVERE, "Failed to save favorites", fallbackException);
         }
      }
   }
}
