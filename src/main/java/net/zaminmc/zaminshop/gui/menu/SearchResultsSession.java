package net.zaminmc.zaminshop.gui.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class SearchResultsSession extends PagedMenuSession {
   private final String query;
   private final Map<Integer, ShopItem> resultsBySlot = new HashMap<>();
   private String scopeShopId;

   public SearchResultsSession(Player player, PlayerData playerData, String query) {
      super(player, playerData, MenuSession.MenuType.SEARCH_RESULTS, (Shop)null);
      this.query = query;
      this.setQuery(query);
   }

   public String getQuery() {
      return this.query;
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

   public String getScopeShopId() {
      return this.scopeShopId;
   }

   public void setScopeShopId(String scopeShopId) {
      this.scopeShopId = scopeShopId;
   }

}
