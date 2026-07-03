package com.zamin.zaminshop.gui.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.recent.RecentTransactionEntry;
import org.bukkit.entity.Player;

public class RecentTransactionsSession extends PagedMenuSession {
   private final Map<Integer, RecentTransactionEntry> entryBySlot = new HashMap<>();
   private final Map<Integer, ShopItem> itemBySlot = new HashMap<>();

   public RecentTransactionsSession(Player player, PlayerData playerData) {
      super(player, playerData, MenuSession.MenuType.RECENT_TRANSACTIONS, (Shop)null);
   }

   public void setResults(List<RecentTransactionEntry> entries, Map<Integer, ShopItem> itemsBySlot) {
      this.entryBySlot.clear();
      this.itemBySlot.clear();
      this.resetActions();
      int slot = 0;

      for(RecentTransactionEntry entry : entries) {
         ShopItem item = (ShopItem)itemsBySlot.get(slot);
         if (item != null) {
            this.entryBySlot.put(slot, entry);
            this.itemBySlot.put(slot, item);
            this.registerAction(slot, "recent-item:" + entry.getShopId() + ":" + entry.getItemId() + ":" + entry.getAction().name());
         }

         ++slot;
      }
   }

   public RecentTransactionEntry getEntry(int slot) {
      return (RecentTransactionEntry)this.entryBySlot.get(slot);
   }

   public ShopItem getItem(int slot) {
      return (ShopItem)this.itemBySlot.get(slot);
   }

   public RecentTransactionAction getAction(int slot) {
      RecentTransactionEntry entry = this.getEntry(slot);
      return entry == null ? null : entry.getAction();
   }

   public void clearDynamicItems() {
      this.entryBySlot.clear();
      this.itemBySlot.clear();
   }

   public void registerItem(int slot, RecentTransactionEntry entry, ShopItem item) {
      if (slot >= 0 && entry != null && item != null) {
         this.entryBySlot.put(slot, entry);
         this.itemBySlot.put(slot, item);
         this.registerAction(slot, "recent-item:" + entry.getShopId() + ":" + entry.getItemId() + ":" + entry.getAction().name());
      }
   }

}
