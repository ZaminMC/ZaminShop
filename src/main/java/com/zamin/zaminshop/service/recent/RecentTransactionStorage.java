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
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.util.BackgroundExecutors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class RecentTransactionStorage {
   private final ZaminShopPlugin main;
   private final File file;
   private final ScheduledExecutorService executor;
   private final Map<UUID, Deque<RecentTransactionEntry>> entriesByPlayer = new HashMap<>();
   private boolean dirty;
   private boolean saveScheduled;

   public RecentTransactionStorage(ZaminShopPlugin main) {
      this.main = main;
      this.file = new File(main.getDataFolder(), "recent-transactions.yml");
      this.executor = BackgroundExecutors.newSingleThreadScheduler("ZaminShop-RecentTransactions");
      this.load();
   }

   public synchronized List<RecentTransactionEntry> get(UUID playerId) {
      Deque<RecentTransactionEntry> entries = this.entriesByPlayer.get(playerId);
      return entries == null ? new ArrayList<>() : new ArrayList<>(entries);
   }

   public synchronized void add(UUID playerId, RecentTransactionEntry entry, int maxRecords) {
      Deque<RecentTransactionEntry> entries = (Deque)this.entriesByPlayer.computeIfAbsent(playerId, (ignored) -> new ArrayDeque<>());
      entries.addFirst(entry);

      while(entries.size() > maxRecords) {
         entries.removeLast();
      }

      this.markDirty();
   }

   public synchronized void clear(UUID playerId) {
      if (this.entriesByPlayer.remove(playerId) != null) {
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
      this.entriesByPlayer.clear();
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
               this.entriesByPlayer.put(playerId, entries);
            }
         } catch (IllegalArgumentException exception) {
            this.main.warning(Lang.WARN_RECENT_INVALID_PLAYER_KEY.format("%playerKey%", uuidText));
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

      for(Map.Entry<UUID, Deque<RecentTransactionEntry>> entry : this.entriesByPlayer.entrySet()) {
         ConfigurationSection playerSection = players.createSection(entry.getKey().toString());
         int index = 0;

         for(RecentTransactionEntry transactionEntry : entry.getValue()) {
            ConfigurationSection entrySection = playerSection.createSection(String.valueOf(index++));
            entrySection.set("shopId", transactionEntry.getShopId());
            entrySection.set("itemId", transactionEntry.getItemId());
            entrySection.set("action", transactionEntry.getAction().name());
            entrySection.set("amount", transactionEntry.getAmount());
            entrySection.set("price", transactionEntry.getPrice());
            entrySection.set("timestamp", transactionEntry.getTimestamp());
         }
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
            this.main.getLogger().log(Level.SEVERE, "Failed to save recent transactions", fallbackException);
         }
      }
   }
}
