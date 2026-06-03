package com.zamin.zaminshop.service.limit;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.util.BackgroundExecutors;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class SellLimitStorage {
   private final ZaminShopPlugin main;
   private final File file;
   private final ScheduledExecutorService executor;
   private final Map<UUID, PlayerSellLimitState> stateByPlayer = new HashMap<>();
   private boolean dirty;
   private boolean saveScheduled;

   public SellLimitStorage(ZaminShopPlugin main) {
      this.main = main;
      this.file = new File(main.getDataFolder(), "sell-limits.yml");
      this.executor = BackgroundExecutors.newSingleThreadScheduler("ZaminShop-SellLimits");
      this.load();
   }

   public synchronized PlayerSellLimitState getOrCreate(UUID playerId) {
      return this.stateByPlayer.computeIfAbsent(playerId, (ignored) -> new PlayerSellLimitState());
   }

   public synchronized void markDirty() {
      this.dirty = true;
      if (!this.saveScheduled) {
         this.saveScheduled = true;
         this.executor.schedule(this::saveSafely, 1L, TimeUnit.SECONDS);
      }
   }

   public synchronized void flushNow() {
      this.saveScheduled = false;
      if (!this.dirty) {
         return;
      }

      this.saveNow();
   }

   public synchronized void shutdown() {
      this.flushNow();
      this.executor.shutdown();
   }

   private synchronized void load() {
      this.stateByPlayer.clear();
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
            if (playerSection != null) {
               this.stateByPlayer.put(playerId, PlayerSellLimitState.deserialize(playerSection));
            }
         } catch (IllegalArgumentException exception) {
            this.main.warning("Warning: ignored invalid sell limit entry for player key '" + uuidText + "'.");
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

      for(Map.Entry<UUID, PlayerSellLimitState> entry : this.stateByPlayer.entrySet()) {
         ConfigurationSection playerSection = players.createSection(entry.getKey().toString());
         entry.getValue().serialize(playerSection);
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
            this.main.getLogger().log(Level.SEVERE, "Failed to save sell limits", fallbackException);
         }
      }
   }

   public static class PlayerSellLimitState {
      private LimitBucket daily = new LimitBucket();
      private LimitBucket weekly = new LimitBucket();

      public LimitBucket getDaily() {
         return this.daily;
      }

      public LimitBucket getWeekly() {
         return this.weekly;
      }

      public void serialize(ConfigurationSection section) {
         this.daily.serialize(section.createSection("daily"));
         this.weekly.serialize(section.createSection("weekly"));
      }

      public static PlayerSellLimitState deserialize(ConfigurationSection section) {
         PlayerSellLimitState state = new PlayerSellLimitState();
         ConfigurationSection dailySection = section.getConfigurationSection("daily");
         if (dailySection != null) {
            state.daily = LimitBucket.deserialize(dailySection);
         }

         ConfigurationSection weeklySection = section.getConfigurationSection("weekly");
         if (weeklySection != null) {
            state.weekly = LimitBucket.deserialize(weeklySection);
         }

         return state;
      }
   }

   public static class LimitBucket {
      private String key = "";
      private double money;
      private int items;
      private final Map<String, ItemBucket> perItem = new LinkedHashMap<>();

      public String getKey() {
         return this.key;
      }

      public void setKey(String key) {
         this.key = key;
      }

      public double getMoney() {
         return this.money;
      }

      public void addMoney(double money) {
         this.money += money;
      }

      public int getItems() {
         return this.items;
      }

      public void addItems(int items) {
         this.items += items;
      }

      public ItemBucket getOrCreateItem(String itemKey) {
         return this.perItem.computeIfAbsent(itemKey, (ignored) -> new ItemBucket());
      }

      public void resetFor(String key) {
         this.key = key;
         this.money = 0.0D;
         this.items = 0;
         this.perItem.clear();
      }

      public void serialize(ConfigurationSection section) {
         section.set("key", this.key);
         section.set("money", this.money);
         section.set("items", this.items);
         ConfigurationSection perItemSection = section.createSection("perItem");
         for(Map.Entry<String, ItemBucket> entry : this.perItem.entrySet()) {
            ConfigurationSection itemSection = perItemSection.createSection(entry.getKey());
            itemSection.set("money", entry.getValue().money);
            itemSection.set("items", entry.getValue().items);
         }
      }

      public static LimitBucket deserialize(ConfigurationSection section) {
         LimitBucket bucket = new LimitBucket();
         bucket.key = section.getString("key", "");
         bucket.money = section.getDouble("money", 0.0D);
         bucket.items = section.getInt("items", 0);
         ConfigurationSection perItemSection = section.getConfigurationSection("perItem");
         if (perItemSection != null) {
            for(String itemKey : perItemSection.getKeys(false)) {
               ConfigurationSection itemSection = perItemSection.getConfigurationSection(itemKey);
               if (itemSection != null) {
                  ItemBucket itemBucket = new ItemBucket();
                  itemBucket.money = itemSection.getDouble("money", 0.0D);
                  itemBucket.items = itemSection.getInt("items", 0);
                  bucket.perItem.put(itemKey, itemBucket);
               }
            }
         }

         return bucket;
      }
   }

   public static class ItemBucket {
      private double money;
      private int items;

      public double getMoney() {
         return this.money;
      }

      public void addMoney(double money) {
         this.money += money;
      }

      public int getItems() {
         return this.items;
      }

      public void addItems(int items) {
         this.items += items;
      }
   }
}
