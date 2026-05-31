package com.zamin.zaminshop.gui.menu;

import java.util.Map;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.feature.shop.Shop;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class ShopMenuSession extends MenuSession {
   private Map<Integer, Inventory> shopInventory;
   private int currentPage;

   public ShopMenuSession(Player player, PlayerData playerData, MenuSession.MenuType type, Shop shop, Map<Integer, Inventory> shopInventory, int currentPage) {
      super(player, playerData, type, shop);
      this.shopInventory = shopInventory;
      this.currentPage = currentPage;
   }

   public Map<Integer, Inventory> getShopInventory() {
      return this.shopInventory;
   }

   public void setShopInventory(Map<Integer, Inventory> shopInventory) {
      this.shopInventory = shopInventory;
   }

   public int getCurrentPage() {
      return this.currentPage;
   }

   public void setCurrentPage(int currentPage) {
      this.currentPage = currentPage;
   }

   public void refreshSlotActions() {
      this.resetActions();
      if (this.shop == null) {
         return;
      }

      for(int slot : this.shop.getButtonGoBack().getSlots()) {
         this.registerAction(slot, "back");
      }

      if (this.shopInventory != null && this.shopInventory.containsKey(this.currentPage - 1)) {
         for(int slot : this.shop.getButtonPreviousPage().getSlots()) {
            this.registerAction(slot, "previous-page");
         }
      }

      if (this.shopInventory != null && this.shopInventory.containsKey(this.currentPage + 1)) {
         for(int slot : this.shop.getButtonNextPage().getSlots()) {
            this.registerAction(slot, "next-page");
         }
      }

      for(com.zamin.zaminshop.feature.shop.item.ShopItem item : this.shop.getShopItems()) {
         if (item.getPage() == this.currentPage) {
            this.registerAction(item.getSlot(), "shop-item:" + item.getId());
         }
      }
   }
}


