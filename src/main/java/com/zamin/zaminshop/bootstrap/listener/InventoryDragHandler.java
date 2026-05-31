package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.common.support.BInventoryHolder;
import com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.zamin.zaminshop.service.player.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryDragEvent;

final class InventoryDragHandler {
   private final ZaminShopPlugin plugin;

   InventoryDragHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void handle(InventoryDragEvent event) {
      if (this.sanitizeCursor(event)) {
         return;
      }

      if (this.plugin.getSellGuiManager() != null && this.plugin.getSellGuiManager().isSellGui(event.getView().getTopInventory())) {
         this.plugin.getSellGuiManager().handleDrag(event);
      } else if (event.getInventory().getHolder() instanceof BInventoryHolder) {
         event.setCancelled(true);
      } else {
         this.cancelDragIntoTrackedMenu(event);
      }
   }

   private boolean sanitizeCursor(InventoryDragEvent event) {
      if (!(event.getWhoClicked() instanceof Player) || this.plugin.getGuiOwnedItemService() == null) {
         return false;
      }

      Player player = (Player)event.getWhoClicked();
      if (!this.plugin.getGuiOwnedItemService().sanitizeCursor(player)) {
         return false;
      }

      event.setCancelled(true);
      player.updateInventory();
      return true;
   }

   private void cancelDragIntoTrackedMenu(InventoryDragEvent event) {
      if (!(event.getWhoClicked() instanceof Player)) {
         return;
      }

      Player player = (Player)event.getWhoClicked();
      if (!this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return;
      }

      try {
         PlayerData playerData = this.plugin.getPlayerManager().getPlayerData(player);
         if (!playerData.hasOpenMenu()) {
            return;
         }

         int topInventorySize = event.getView().getTopInventory().getSize();
         for(int rawSlot : event.getRawSlots()) {
            if (rawSlot < topInventorySize) {
               event.setCancelled(true);
               return;
            }
         }
      } catch (PlayerDataNotLoadedException exception) {
         this.plugin.debug("Skipping drag handling for unloaded player " + player.getName());
      }
   }
}
