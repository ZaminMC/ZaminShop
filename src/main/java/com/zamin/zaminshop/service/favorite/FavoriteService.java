package com.zamin.zaminshop.service.favorite;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class FavoriteService {
   private final FavoriteStorage storage;

   public FavoriteService(ZaminShopPlugin main) {
      this.storage = new FavoriteStorage(main);
   }

   public void initialize() {
      this.storage.initialize();
   }

   public boolean toggle(Player player, ShopItem item) {
      return player != null && item != null && item.getShop() != null ? this.storage.toggle(player.getUniqueId(), this.toKey(item)) : false;
   }

   public boolean remove(Player player, ShopItem item) {
      return player != null && item != null && item.getShop() != null && this.storage.remove(player.getUniqueId(), this.toKey(item));
   }

   public boolean isFavorite(Player player, ShopItem item) {
      return player != null && item != null && item.getShop() != null && this.storage.contains(player.getUniqueId(), this.toKey(item));
   }

   public List<FavoriteEntry> getEntries(UUID playerId) {
      List<FavoriteEntry> entries = new ArrayList<>();

      for(String key : this.storage.get(playerId)) {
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

   public void clear(UUID playerId) {
      this.storage.clear(playerId);
   }

   public void shutdown() {
      this.storage.shutdown();
   }

   private String toKey(ShopItem item) {
      return item.getShop().getId().toLowerCase(java.util.Locale.ROOT) + ":" + item.getId().toLowerCase(java.util.Locale.ROOT);
   }
}
