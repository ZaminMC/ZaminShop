package net.zaminmc.zaminshop.gui.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.entity.Player;

public class FavoritesSession extends PagedMenuSession {
   private final Map<Integer, ShopItem> itemBySlot = new HashMap<>();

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

}
