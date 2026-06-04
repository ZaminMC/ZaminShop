package com.zamin.zaminshop.service.recent;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class RecentTransactionService {
   private final ZaminShopPlugin main;
   private final RecentTransactionStorage storage;

   public RecentTransactionService(ZaminShopPlugin main) {
      this.main = main;
      this.storage = new RecentTransactionStorage(main);
   }

   public void initialize() {
      this.storage.initialize();
   }

   public void record(Player player, ShopItem item, RecentTransactionAction action, int amount, double price) {
      if (Settings.recentMenuEnabled && player != null && item != null && item.getShop() != null) {
         this.storage.add(player.getUniqueId(), new RecentTransactionEntry(item.getShop().getId(), item.getId(), action, amount, price, System.currentTimeMillis()), Settings.recentMenuMaxRecordsPerPlayer);
      }
   }

   public List<RecentTransactionEntry> getEntries(UUID playerId) {
      return this.storage.get(playerId).stream().filter((entry) -> entry.getAction() != RecentTransactionAction.BUY || Settings.recentMenuShowBought).filter((entry) -> entry.getAction() != RecentTransactionAction.SELL || Settings.recentMenuShowSold).limit((long)Settings.recentMenuMaxRecordsPerPlayer).collect(Collectors.toList());
   }

   public int getBoughtCount(UUID playerId) {
      return (int)this.storage.get(playerId).stream().filter((entry) -> entry.getAction() == RecentTransactionAction.BUY).count();
   }

   public int getSoldCount(UUID playerId) {
      return (int)this.storage.get(playerId).stream().filter((entry) -> entry.getAction() == RecentTransactionAction.SELL).count();
   }

   public RecentTransactionEntry getLatest(UUID playerId) {
      List<RecentTransactionEntry> entries = this.storage.get(playerId);
      return entries.isEmpty() ? null : (RecentTransactionEntry)entries.get(0);
   }

   public void clear(UUID playerId) {
      this.storage.clear(playerId);
   }

   public void shutdown() {
      this.storage.shutdown();
   }
}
