package net.zaminmc.zaminshop.service.recent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.player.PlayerIdentityService;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.entity.Player;

public class RecentTransactionService {
   private final ZaminShopPlugin main;
   private final RecentTransactionStorage storage;
   private final PlayerIdentityService identityService;
   private final PlatformScheduler scheduler;

   public RecentTransactionService(ZaminShopPlugin main) {
      this.main = main;
      this.storage = new RecentTransactionStorage(main);
      this.identityService = new PlayerIdentityService(main);
      this.scheduler = ZaminShopPlugin.scheduler();
   }

   public void initialize() {
      this.storage.initialize();
   }

   public void record(Player player, ShopItem item, RecentTransactionAction action, int amount, double price) {
      if (Settings.recentMenuEnabled && player != null && item != null && item.getShop() != null) {
         UUID primaryId = this.identityService.resolvePrimaryId(player);
         if (primaryId != null) {
            this.storage.add(primaryId, new RecentTransactionEntry(item.getShop().getId(), item.getId(), action, amount, price, System.currentTimeMillis()), Settings.resolveRecentMenuLimit(player), Settings.recentMenuMergeDuplicates, Settings.shouldClearRecentHistoryOnLimit());
         }
      }
   }

   public List<RecentTransactionEntry> getEntries(Player player) {
      if (player == null) {
         return new ArrayList<>();
      }

      Map<String, RecentTransactionEntry> mergedEntries = new LinkedHashMap<>();
      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         for(RecentTransactionEntry entry : this.storage.get(lookupId)) {
            String entryKey = entry.getTimestamp() + "|" + entry.getShopId() + "|" + entry.getItemId() + "|" + entry.getAction().name() + "|" + entry.getAmount() + "|" + entry.getPrice();
            mergedEntries.putIfAbsent(entryKey, entry);
         }
      }

      return this.prepareEntries(new ArrayList<>(mergedEntries.values()), Settings.resolveRecentMenuLimit(player));
   }

   public List<RecentTransactionEntry> getEntries(UUID playerId) {
      return this.prepareEntries(this.storage.get(playerId), Settings.recentMenuMaxRecordsPerPlayer);
   }

   public int getBoughtCount(Player player) {
      return (int)this.getEntries(player).stream().filter((entry) -> entry.getAction() == RecentTransactionAction.BUY).count();
   }

   public int getBoughtCount(UUID playerId) {
      return (int)this.getEntries(playerId).stream().filter((entry) -> entry.getAction() == RecentTransactionAction.BUY).count();
   }

   public int getSoldCount(Player player) {
      return (int)this.getEntries(player).stream().filter((entry) -> entry.getAction() == RecentTransactionAction.SELL).count();
   }

   public int getSoldCount(UUID playerId) {
      return (int)this.getEntries(playerId).stream().filter((entry) -> entry.getAction() == RecentTransactionAction.SELL).count();
   }

   public void preload(Player player) {
      if (player == null) {
         return;
      }

      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         this.storage.preload(lookupId);
      }
   }

   public void ensureLoaded(Player player, Runnable callback) {
      if (player == null) {
         if (callback != null) {
            callback.run();
         }
         return;
      }

      List<CompletableFuture<Void>> futures = new ArrayList<CompletableFuture<Void>>();
      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         futures.add(this.storage.preload(lookupId));
      }

      CompletableFuture<Void> combined = futures.isEmpty()
         ? CompletableFuture.completedFuture(null)
         : CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
      combined.whenComplete((ignored, error) -> this.scheduler.runNextTick(task -> {
         if (callback != null) {
            callback.run();
         }
      }));
   }

   public RecentTransactionEntry getLatest(Player player) {
      List<RecentTransactionEntry> entries = this.getEntries(player);
      return entries.isEmpty() ? null : (RecentTransactionEntry)entries.get(0);
   }

   public RecentTransactionEntry getLatest(UUID playerId) {
      List<RecentTransactionEntry> entries = this.getEntries(playerId);
      return entries.isEmpty() ? null : (RecentTransactionEntry)entries.get(0);
   }

   private List<RecentTransactionEntry> prepareEntries(List<RecentTransactionEntry> entries, int limit) {
      List<RecentTransactionEntry> sortedEntries = new ArrayList<>(entries);
      sortedEntries.sort(Comparator.comparingLong(RecentTransactionEntry::getTimestamp).reversed());
      if (Settings.recentMenuMergeDuplicates) {
         Map<String, RecentTransactionEntry> uniqueEntries = new LinkedHashMap<>();
         for(RecentTransactionEntry entry : sortedEntries) {
            uniqueEntries.putIfAbsent(this.identityKey(entry), entry);
         }
         sortedEntries = new ArrayList<>(uniqueEntries.values());
      }

      return sortedEntries.stream()
         .filter((entry) -> entry.getAction() != RecentTransactionAction.BUY || Settings.recentMenuShowBought)
         .filter((entry) -> entry.getAction() != RecentTransactionAction.SELL || Settings.recentMenuShowSold)
         .limit((long)Math.max(1, limit))
         .collect(Collectors.toList());
   }

   private String identityKey(RecentTransactionEntry entry) {
      return entry.getShopId().toLowerCase(java.util.Locale.ROOT)
         + "|" + entry.getItemId().toLowerCase(java.util.Locale.ROOT)
         + "|" + entry.getAction().name();
   }

   public void clear(UUID playerId) {
      this.storage.clear(playerId);
   }

   public void clear(Player player) {
      if (player == null) {
         return;
      }

      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         this.storage.clear(lookupId);
      }
   }

   public void shutdown() {
      this.storage.shutdown();
   }

   public void unload(Player player) {
      if (player == null) {
         return;
      }

      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         this.storage.unload(lookupId);
      }
   }
}
