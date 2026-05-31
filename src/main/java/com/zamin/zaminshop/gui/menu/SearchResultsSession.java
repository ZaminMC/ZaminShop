package com.zamin.zaminshop.gui.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class SearchResultsSession extends MenuSession {
   private final String query;
   private final Map<Integer, ShopItem> resultsBySlot = new HashMap<>();
   private String previousMenuId;
   private String sortMode;
   private int page;

   public SearchResultsSession(Player player, PlayerData playerData, String query) {
      super(player, playerData, MenuSession.MenuType.SEARCH_RESULTS, (Shop)null);
      this.query = query;
   }

   public String getQuery() {
      return this.query;
   }

   public String getPreviousMenuId() {
      return this.previousMenuId;
   }

   public void setPreviousMenuId(String previousMenuId) {
      this.previousMenuId = previousMenuId;
   }

   public void setResults(List<ShopItem> results) {
      this.resultsBySlot.clear();
      this.resetActions();
      int slot = 0;

      for(ShopItem result : results) {
         this.resultsBySlot.put(slot, result);
         this.registerAction(slot, "search-item:" + result.getShop().getId() + ":" + result.getId());
         ++slot;
      }
   }

   public void clearResults() {
      this.resultsBySlot.clear();
   }

   public void registerResult(int slot, ShopItem result) {
      if (slot >= 0 && result != null) {
         this.resultsBySlot.put(slot, result);
         this.registerAction(slot, "search-item:" + result.getShop().getId() + ":" + result.getId());
      }
   }

   public ShopItem getResult(int slot) {
      return (ShopItem)this.resultsBySlot.get(slot);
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
}
