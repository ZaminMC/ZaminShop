package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.ItemStack;

final class GuiOwnedItemEventHandler {
   private final ZaminShopPlugin plugin;

   GuiOwnedItemEventHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void handleDrop(PlayerDropItemEvent event) {
      if (this.plugin.getGuiOwnedItemService() != null && this.plugin.getGuiOwnedItemService().sanitizeDrop(event)) {
         this.plugin.getGuiOwnedItemService().sanitizePlayerInventory(event.getPlayer());
      }
   }

   void handlePickup(PlayerPickupItemEvent event) {
      if (this.plugin.getGuiOwnedItemService() != null && this.plugin.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(event.getItem().getItemStack())) {
         event.setCancelled(true);
         event.getItem().remove();
      }
   }

   void handleInteract(PlayerInteractEvent event) {
      if (this.plugin.getGuiOwnedItemService() == null) {
         return;
      }

      ItemStack item = event.getItem();
      if (!this.plugin.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(item)) {
         return;
      }

      event.setCancelled(true);
      Player player = event.getPlayer();
      if (player.getItemInHand() != null && this.plugin.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(player.getItemInHand())) {
         player.setItemInHand(new ItemStack(Material.AIR, 1));
      }

      this.plugin.getGuiOwnedItemService().sanitizePlayerInventory(player);
   }
}
