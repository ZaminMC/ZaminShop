package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.service.player.PlayerData;
import org.bukkit.entity.Player;

public abstract class PagedMenuSession extends MenuSession {
   private String previousMenuId;
   private String sortMode;
   private int page;
   private boolean compactMode;
   private String query;

   protected PagedMenuSession(Player player, PlayerData playerData, MenuType type, Shop shop) {
      super(player, playerData, type, shop);
   }

   public String getPreviousMenuId() {
      return this.previousMenuId;
   }

   public void setPreviousMenuId(String previousMenuId) {
      this.previousMenuId = previousMenuId;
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

   public String getQuery() {
      return this.query;
   }

   public void setQuery(String query) {
      this.query = query;
   }
}
