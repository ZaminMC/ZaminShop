package com.zamin.zaminshop.service.favorite;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.service.player.PlayerIdentityService;
import org.bukkit.entity.Player;

public class FavoriteService {
   private final FavoriteStorage storage;
   private final PlayerIdentityService identityService;

   public FavoriteService(ZaminShopPlugin main) {
      this.storage = new FavoriteStorage(main);
      this.identityService = new PlayerIdentityService(main);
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
      return primaryId != null && this.storage.toggle(primaryId, favoriteKey);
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

      return this.toEntries(new ArrayList<>(mergedKeys));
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

   private String toKey(ShopItem item) {
      return item.getShop().getId().toLowerCase(java.util.Locale.ROOT) + ":" + item.getId().toLowerCase(java.util.Locale.ROOT);
   }
}
