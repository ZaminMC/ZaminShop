package com.zamin.zaminshop.gui.menu;

import java.util.Map;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.gui.pagination.MenuPageState;
import com.zamin.zaminshop.gui.pagination.MenuPaginationService;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class ShopMenuSession extends MenuSession {
   private Map<Integer, Inventory> shopInventory;
   private int currentPage;
   private MenuSession.MenuType previousMenuType;
   private String previousMenuId;
   private String previousShopId;
   private String previousShopPackId;
   private int previousShopPage;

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

   public MenuSession.MenuType getPreviousMenuType() {
      return this.previousMenuType;
   }

   public void setPreviousMenuType(MenuSession.MenuType previousMenuType) {
      this.previousMenuType = previousMenuType;
   }

   public String getPreviousMenuId() {
      return this.previousMenuId;
   }

   public void setPreviousMenuId(String previousMenuId) {
      this.previousMenuId = previousMenuId;
   }

   public String getPreviousShopId() {
      return this.previousShopId;
   }

   public void setPreviousShopId(String previousShopId) {
      this.previousShopId = previousShopId;
   }

   public String getPreviousShopPackId() {
      return this.previousShopPackId;
   }

   public void setPreviousShopPackId(String previousShopPackId) {
      this.previousShopPackId = previousShopPackId;
   }

   public int getPreviousShopPage() {
      return this.previousShopPage;
   }

   public void setPreviousShopPage(int previousShopPage) {
      this.previousShopPage = previousShopPage;
   }

   public void refreshSlotActions() {
      this.resetActions();
      if (this.shop == null) {
         return;
      }

      MenuPaginationService paginationService = new MenuPaginationService();
      MenuPageState pageState = paginationService.resolveShopPage(this.currentPage, this.shop.getPages());
      for(int slot : this.shop.getButtonGoBack().getSlots()) {
         this.registerAction(slot, "back");
      }

      if (pageState.hasPrevious()) {
         for(int slot : this.shop.getButtonPreviousPage().getSlots()) {
            this.registerAction(slot, "previous-page");
         }
      }

      if (pageState.hasNext()) {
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


