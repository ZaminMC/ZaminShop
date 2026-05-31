package com.zamin.zaminshop.gui.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class FavoritesSession extends MenuSession {
   private final Map<Integer, ShopItem> itemBySlot = new HashMap<>();
   private String sortMode;
   private int page;
   private boolean compactMode;

   public FavoritesSession(Player player, PlayerData playerData) {
      super(player, playerData, MenuSession.MenuType.FAVORITES, (Shop)null);
   }

   public void setResults(List<ShopItem> items) {
      this.itemBySlot.clear();
      this.resetActions();
      int slot = 0;

      for(ShopItem item : items) {
         this.itemBySlot.put(slot, item);
         this.registerAction(slot, "favorite-item:" + item.getShop().getId() + ":" + item.getId());
         ++slot;
      }
   }

   public ShopItem getItem(int slot) {
      return (ShopItem)this.itemBySlot.get(slot);
   }

   public void clearDynamicItems() {
      this.itemBySlot.clear();
   }

   public void registerItem(int slot, ShopItem item) {
      if (slot >= 0 && item != null) {
         this.itemBySlot.put(slot, item);
         this.registerAction(slot, "favorite-item:" + item.getShop().getId() + ":" + item.getId());
      }
   }

   public String getSortMode() {
      return this.sortMode;
   }

   public void setSortMode(String sortMode) {
      this.sortMode = sortMode;
   }

   public int getPage() {
      return this.page;
   }

   public void setPage(int page) {
      this.page = Math.max(0, page);
   }

   public boolean isCompactMode() {
      return this.compactMode;
   }

   public void toggleCompactMode() {
      this.compactMode = !this.compactMode;
   }
}
