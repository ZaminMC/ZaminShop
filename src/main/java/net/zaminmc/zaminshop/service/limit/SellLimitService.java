package net.zaminmc.zaminshop.service.limit;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.Locale;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class SellLimitService {
   private final ZaminShopPlugin main;
   private final SellLimitStorage storage;

   public SellLimitService(ZaminShopPlugin main) {
      this.main = main;
      this.storage = new SellLimitStorage(main);
   }

   public SellLimitCheckResult checkSell(Player player, ShopItem item, int amount, double money) {
      if (!Settings.sellLimitsEnabled || player == null || item == null) {
         return SellLimitCheckResult.allowed();
      }

      synchronized(this.storage) {
         SellLimitStorage.PlayerSellLimitState state = this.storage.getOrCreate(player.getUniqueId());
         this.prepareCurrentBuckets(state);
         String itemKey = this.toItemKey(item);
         SellLimitCheckResult dailyResult = this.checkBucket("daily", state.getDaily(), itemKey, amount, money, Settings.sellLimitsDailyEnabled, Settings.sellLimitsDailyMaxMoney, Settings.sellLimitsDailyMaxItems, item.getSellLimitMoney(), item.getSellLimitItems());
         if (!dailyResult.isAllowed()) {
            return dailyResult;
         }

         return this.checkBucket("weekly", state.getWeekly(), itemKey, amount, money, Settings.sellLimitsWeeklyEnabled, Settings.sellLimitsWeeklyMaxMoney, Settings.sellLimitsWeeklyMaxItems, item.getSellLimitMoney(), item.getSellLimitItems());
      }
   }

   public void recordSell(Player player, ShopItem item, int amount, double money) {
      if (!Settings.sellLimitsEnabled || player == null || item == null) {
         return;
      }

      synchronized(this.storage) {
         SellLimitStorage.PlayerSellLimitState state = this.storage.getOrCreate(player.getUniqueId());
         this.prepareCurrentBuckets(state);
         String itemKey = this.toItemKey(item);
         this.recordInBucket(state.getDaily(), itemKey, amount, money, Settings.sellLimitsDailyEnabled);
         this.recordInBucket(state.getWeekly(), itemKey, amount, money, Settings.sellLimitsWeeklyEnabled);
         this.storage.markDirty();
      }
   }

   public void shutdown() {
      this.storage.shutdown();
   }

   public PlayerSellLimitSnapshot getPlayerSnapshot(UUID playerId) {
      if (playerId == null) {
         return PlayerSellLimitSnapshot.empty();
      } else {
         synchronized(this.storage) {
            SellLimitStorage.PlayerSellLimitState state = this.storage.getOrCreate(playerId);
            this.prepareCurrentBuckets(state);
            return new PlayerSellLimitSnapshot(state.getDaily().getMoney(), state.getDaily().getItems(), state.getWeekly().getMoney(), state.getWeekly().getItems(), Settings.sellLimitsDailyEnabled ? Settings.sellLimitsDailyMaxMoney : -1.0D, Settings.sellLimitsDailyEnabled ? Settings.sellLimitsDailyMaxItems : -1, Settings.sellLimitsWeeklyEnabled ? Settings.sellLimitsWeeklyMaxMoney : -1.0D, Settings.sellLimitsWeeklyEnabled ? Settings.sellLimitsWeeklyMaxItems : -1);
         }
      }
   }

   private void prepareCurrentBuckets(SellLimitStorage.PlayerSellLimitState state) {
      String dailyKey = this.currentDailyKey();
      if (!dailyKey.equals(state.getDaily().getKey())) {
         state.getDaily().resetFor(dailyKey);
      }

      String weeklyKey = this.currentWeeklyKey();
      if (!weeklyKey.equals(state.getWeekly().getKey())) {
         state.getWeekly().resetFor(weeklyKey);
      }
   }

   private SellLimitCheckResult checkBucket(String period, SellLimitStorage.LimitBucket bucket, String itemKey, int amount, double money, boolean enabled, double maxMoney, int maxItems, double itemMaxMoney, int itemMaxItems) {
      if (!enabled) {
         return SellLimitCheckResult.allowed();
      }

      if (maxMoney >= 0.0D && bucket.getMoney() + money > maxMoney) {
         return SellLimitCheckResult.blocked(period, Math.max(0.0D, maxMoney - bucket.getMoney()), Integer.MAX_VALUE, "global money limit reached");
      }

      if (maxItems >= 0 && bucket.getItems() + amount > maxItems) {
         return SellLimitCheckResult.blocked(period, Double.MAX_VALUE, Math.max(0, maxItems - bucket.getItems()), "global item limit reached");
      }

      SellLimitStorage.ItemBucket itemBucket = bucket.getOrCreateItem(itemKey);
      if (itemMaxMoney >= 0.0D && itemBucket.getMoney() + money > itemMaxMoney) {
         return SellLimitCheckResult.blocked(period, Math.max(0.0D, itemMaxMoney - itemBucket.getMoney()), Integer.MAX_VALUE, "item money limit reached");
      }

      if (itemMaxItems >= 0 && itemBucket.getItems() + amount > itemMaxItems) {
         return SellLimitCheckResult.blocked(period, Double.MAX_VALUE, Math.max(0, itemMaxItems - itemBucket.getItems()), "item quantity limit reached");
      }

      return SellLimitCheckResult.allowed();
   }

   private void recordInBucket(SellLimitStorage.LimitBucket bucket, String itemKey, int amount, double money, boolean enabled) {
      if (!enabled) {
         return;
      }

      bucket.addMoney(money);
      bucket.addItems(amount);
      SellLimitStorage.ItemBucket itemBucket = bucket.getOrCreateItem(itemKey);
      itemBucket.addMoney(money);
      itemBucket.addItems(amount);
   }

   private String toItemKey(ShopItem item) {
      return item.getShop().getId().toLowerCase(Locale.ROOT) + ":" + item.getId().toLowerCase(Locale.ROOT);
   }

   private String currentDailyKey() {
      LocalDate today = LocalDate.now(this.resolveZoneId());
      return today.toString();
   }

   private String currentWeeklyKey() {
      LocalDate today = LocalDate.now(this.resolveZoneId());
      WeekFields weekFields = WeekFields.of(DayOfWeek.MONDAY, 4);
      return today.getYear() + "-W" + today.get(weekFields.weekOfWeekBasedYear());
   }

   private ZoneId resolveZoneId() {
      if ("server".equalsIgnoreCase(Settings.sellLimitsResetTimezone)) {
         return ZoneId.systemDefault();
      }

      try {
         return ZoneId.of(Settings.sellLimitsResetTimezone);
      } catch (Exception ignored) {
         return ZoneId.systemDefault();
      }
   }

   public static class PlayerSellLimitSnapshot {
      private final double dailyMoney;
      private final int dailyItemsSold;
      private final double weeklyMoney;
      private final int weeklyItemsSold;
      private final double dailyMoneyLimit;
      private final int dailyItemsLimit;
      private final double weeklyMoneyLimit;
      private final int weeklyItemsLimit;

      public PlayerSellLimitSnapshot(double dailyMoney, int dailyItemsSold, double weeklyMoney, int weeklyItemsSold, double dailyMoneyLimit, int dailyItemsLimit, double weeklyMoneyLimit, int weeklyItemsLimit) {
         this.dailyMoney = dailyMoney;
         this.dailyItemsSold = dailyItemsSold;
         this.weeklyMoney = weeklyMoney;
         this.weeklyItemsSold = weeklyItemsSold;
         this.dailyMoneyLimit = dailyMoneyLimit;
         this.dailyItemsLimit = dailyItemsLimit;
         this.weeklyMoneyLimit = weeklyMoneyLimit;
         this.weeklyItemsLimit = weeklyItemsLimit;
      }

      public static PlayerSellLimitSnapshot empty() {
         return new PlayerSellLimitSnapshot(0.0D, 0, 0.0D, 0, -1.0D, -1, -1.0D, -1);
      }

      public double getDailyMoney() {
         return this.dailyMoney;
      }

      public int getDailyItemsSold() {
         return this.dailyItemsSold;
      }

      public double getWeeklyMoney() {
         return this.weeklyMoney;
      }

      public int getWeeklyItemsSold() {
         return this.weeklyItemsSold;
      }

      public double getDailyMoneyLimit() {
         return this.dailyMoneyLimit;
      }

      public int getDailyItemsLimit() {
         return this.dailyItemsLimit;
      }

      public double getWeeklyMoneyLimit() {
         return this.weeklyMoneyLimit;
      }

      public int getWeeklyItemsLimit() {
         return this.weeklyItemsLimit;
      }

      public double getDailyMoneyRemaining() {
         return this.dailyMoneyLimit < 0.0D ? -1.0D : Math.max(0.0D, this.dailyMoneyLimit - this.dailyMoney);
      }

      public int getDailyItemsRemaining() {
         return this.dailyItemsLimit < 0 ? -1 : Math.max(0, this.dailyItemsLimit - this.dailyItemsSold);
      }

      public double getWeeklyMoneyRemaining() {
         return this.weeklyMoneyLimit < 0.0D ? -1.0D : Math.max(0.0D, this.weeklyMoneyLimit - this.weeklyMoney);
      }

      public int getWeeklyItemsRemaining() {
         return this.weeklyItemsLimit < 0 ? -1 : Math.max(0, this.weeklyItemsLimit - this.weeklyItemsSold);
      }
   }
}
