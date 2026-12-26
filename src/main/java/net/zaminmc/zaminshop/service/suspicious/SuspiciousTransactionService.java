package net.zaminmc.zaminshop.service.suspicious;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class SuspiciousTransactionService {
   private final ZaminShopPlugin main;
   private final Map<UUID, SellActivityWindow> windows = new HashMap<>();

   public SuspiciousTransactionService(ZaminShopPlugin main) {
      this.main = main;
   }

   public SuspiciousCheckResult checkSell(Player player) {
      if (!Settings.suspiciousTransactionsEnabled || player == null) {
         return SuspiciousCheckResult.allowed();
      }

      synchronized(this.windows) {
         SellActivityWindow window = this.windows.computeIfAbsent(player.getUniqueId(), (ignored) -> new SellActivityWindow());
         long now = System.currentTimeMillis();
         window.prune(now);
         if (window.blockedUntil > now) {
            return SuspiciousCheckResult.blocked("temporary sell block active for " + ((window.blockedUntil - now) / 1000L) + " more second(s)");
         }

         return SuspiciousCheckResult.allowed();
      }
   }

   public void clear(UUID playerId) {
      if (playerId == null) {
         return;
      }

      synchronized(this.windows) {
         this.windows.remove(playerId);
      }
   }

   public void clearAll() {
      synchronized(this.windows) {
         this.windows.clear();
      }
   }

   public void recordSell(Player player, ShopItem item, int amount, double money, boolean sellAll) {
      if (!Settings.suspiciousTransactionsEnabled || player == null) {
         return;
      }

      synchronized(this.windows) {
         SellActivityWindow window = this.windows.computeIfAbsent(player.getUniqueId(), (ignored) -> new SellActivityWindow());
         long now = System.currentTimeMillis();
         window.prune(now);
         window.transactions.addLast(now);
         window.moneyEvents.addLast(new NumericEvent(now, money));
         window.itemEvents.addLast(new IntEvent(now, amount));
         String itemKey = item == null ? "unknown" : item.getShop().getId() + ":" + item.getId();
         window.itemSales.computeIfAbsent(itemKey, (ignored) -> new ArrayDeque<>()).addLast(now);
         if (sellAll) {
            window.sellAllEvents.addLast(now);
         }

         int transactionCount = window.transactions.size();
         double moneyEarned = window.sumMoney();
         int itemsSold = window.sumItems();
         int sameItemCount = window.countSameItem(itemKey, now);
         if (transactionCount >= Settings.suspiciousTransactionsThresholdTransactionsPer10Seconds || moneyEarned >= Settings.suspiciousTransactionsThresholdMoneyEarnedPerMinute || itemsSold >= Settings.suspiciousTransactionsThresholdItemsSoldPerMinute || sameItemCount >= Settings.suspiciousTransactionsThresholdSameItemSalesPer10Seconds) {
            if (now - window.lastAlertAt >= Settings.suspiciousTransactionsCooldownBetweenAlertsSeconds * 1000L) {
               window.lastAlertAt = now;
               this.alert(player, transactionCount, moneyEarned, itemsSold, sameItemCount);
            }

            if (Settings.suspiciousTransactionsTemporarilyBlockSelling) {
               window.blockedUntil = now + Settings.suspiciousTransactionsBlockDurationSeconds * 1000L;
            }
         }
      }
   }

   private void alert(Player player, int transactionCount, double moneyEarned, int itemsSold, int sameItemCount) {
      String message = Lang.WARN_SUSPICIOUS_ACTIVITY.format(
         "%player%", player.getName(),
         "%transactions%", String.valueOf(transactionCount),
         "%money%", String.valueOf(moneyEarned),
         "%items%", String.valueOf(itemsSold),
         "%sameItem%", String.valueOf(sameItemCount)
      );
      if (Settings.suspiciousTransactionsLogConsole) {
         this.main.warning(message);
      }

      if (Settings.suspiciousTransactionsNotifyAdmins && Settings.suspiciousTransactionsWarnAdmins) {
         for(Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (PermissionManager.hasPermission(onlinePlayer, "zaminshop.admin.*")) {
               onlinePlayer.sendMessage(message);
            }
         }
      }
   }

   private static class SellActivityWindow {
      private final Deque<Long> transactions = new ArrayDeque<>();
      private final Deque<Long> sellAllEvents = new ArrayDeque<>();
      private final Deque<NumericEvent> moneyEvents = new ArrayDeque<>();
      private final Deque<IntEvent> itemEvents = new ArrayDeque<>();
      private final Map<String, Deque<Long>> itemSales = new HashMap<>();
      private long lastAlertAt;
      private long blockedUntil;

      private void prune(long now) {
         pruneTimes(this.transactions, now, 10000L);
         pruneTimes(this.sellAllEvents, now, 10000L);
         pruneMoney(this.moneyEvents, now, 60000L);
         pruneItems(this.itemEvents, now, 60000L);
         for(Deque<Long> values : this.itemSales.values()) {
            pruneTimes(values, now, 10000L);
         }
      }

      private double sumMoney() {
         double total = 0.0D;
         for(NumericEvent event : this.moneyEvents) {
            total += event.value;
         }

         return total;
      }

      private int sumItems() {
         int total = 0;
         for(IntEvent event : this.itemEvents) {
            total += event.value;
         }

         return total;
      }

      private int countSameItem(String itemKey, long now) {
         Deque<Long> values = this.itemSales.get(itemKey);
         if (values == null) {
            return 0;
         }

         pruneTimes(values, now, 10000L);
         return values.size();
      }

      private static void pruneTimes(Deque<Long> deque, long now, long windowMs) {
         while(!deque.isEmpty() && now - deque.peekFirst() > windowMs) {
            deque.removeFirst();
         }
      }

      private static void pruneMoney(Deque<NumericEvent> deque, long now, long windowMs) {
         while(!deque.isEmpty() && now - deque.peekFirst().timestamp > windowMs) {
            deque.removeFirst();
         }
      }

      private static void pruneItems(Deque<IntEvent> deque, long now, long windowMs) {
         while(!deque.isEmpty() && now - deque.peekFirst().timestamp > windowMs) {
            deque.removeFirst();
         }
      }
   }

   private static class NumericEvent {
      private final long timestamp;
      private final double value;

      private NumericEvent(long timestamp, double value) {
         this.timestamp = timestamp;
         this.value = value;
      }
   }

   private static class IntEvent {
      private final long timestamp;
      private final int value;

      private IntEvent(long timestamp, int value) {
         this.timestamp = timestamp;
         this.value = value;
      }
   }
}
