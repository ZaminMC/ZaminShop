package net.zaminmc.zaminshop.service.favorite;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.player.PlayerIdentityService;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.entity.Player;

public class FavoriteService {
   private final ZaminShopPlugin main;
   private final FavoriteStorage storage;
   private final PlayerIdentityService identityService;
   private final PlatformScheduler scheduler;

   public FavoriteService(ZaminShopPlugin main) {
      this.main = main;
      this.storage = new FavoriteStorage(main);
      this.identityService = new PlayerIdentityService(main);
      this.scheduler = ZaminShopPlugin.scheduler();
   }

   public void initialize() {
      this.storage.initialize();
   }

   public boolean toggle(Player player, ShopItem item) {
      if (player == null || item == null || item.getShop() == null) {
         return false;
      }

      String favoriteKey = this.toKey(item);
      Set<UUID> lookupIds = this.identityService.resolveLookupIds(player);
      for(UUID lookupId : lookupIds) {
         if (this.storage.contains(lookupId, favoriteKey)) {
            for(UUID aliasId : lookupIds) {
               this.storage.remove(aliasId, favoriteKey);
            }
            return false;
         }
      }

      UUID primaryId = this.identityService.resolvePrimaryId(player);
      if (primaryId == null) {
         return false;
      }

      int limit = Settings.resolveFavoriteMenuLimit(player);
      if (limit != Integer.MAX_VALUE && this.getEntries(player).size() >= limit) {
         return false;
      }

      return this.storage.toggle(primaryId, favoriteKey);
   }

   public boolean remove(Player player, ShopItem item) {
      if (player == null || item == null || item.getShop() == null) {
         return false;
      }

      boolean removed = false;
      String favoriteKey = this.toKey(item);
      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         removed |= this.storage.remove(lookupId, favoriteKey);
      }

      return removed;
   }

   public boolean isFavorite(Player player, ShopItem item) {
      if (player == null || item == null || item.getShop() == null) {
         return false;
      }

      String favoriteKey = this.toKey(item);
      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         if (this.storage.contains(lookupId, favoriteKey)) {
            return true;
         }
      }

      return false;
   }

   public List<FavoriteEntry> getEntries(Player player) {
      LinkedHashSet<String> mergedKeys = new LinkedHashSet<>();
      if (player == null) {
         return new ArrayList<>();
      }

      for(UUID lookupId : this.identityService.resolveLookupIds(player)) {
         mergedKeys.addAll(this.storage.get(lookupId));
      }

      List<FavoriteEntry> entries = this.toEntries(new ArrayList<>(mergedKeys));
      int limit = Settings.resolveFavoriteMenuLimit(player);
      if (limit != Integer.MAX_VALUE && entries.size() > limit) {
         return new ArrayList<FavoriteEntry>(entries.subList(0, limit));
      }

      return entries;
   }

   public List<FavoriteEntry> getEntries(UUID playerId) {
      return this.toEntries(this.storage.get(playerId));
   }

   private List<FavoriteEntry> toEntries(List<String> keys) {
      List<FavoriteEntry> entries = new ArrayList<>();
      for(String key : keys) {
         int separator = key.lastIndexOf(':');
         if (separator > 0 && separator < key.length() - 1) {
            entries.add(new FavoriteEntry(key.substring(0, separator), key.substring(separator + 1)));
         }
      }

      return entries;
   }

   public int getCount(UUID playerId) {
      return this.storage.size(playerId);
   }

   public int getCount(Player player) {
      return this.getEntries(player).size();
   }

   public boolean hasReachedLimit(Player player) {
      if (player == null) {
         return false;
      }

      int limit = Settings.resolveFavoriteMenuLimit(player);
      return limit != Integer.MAX_VALUE && this.getEntries(player).size() >= limit;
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

   private String toKey(ShopItem item) {
      return item.getShop().getId().toLowerCase(java.util.Locale.ROOT) + ":" + item.getId().toLowerCase(java.util.Locale.ROOT);
   }
}
