package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionHolder;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

/**
 * Cancels drags into tracked menus: engine menus, the currency selection GUI
 * and any other ZaminShop holder-backed inventory.
 */
final class InventoryDragHandler {
   private final ZaminShopPlugin plugin;

   InventoryDragHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void handle(InventoryDragEvent event) {
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      if (topInventory == null) {
         event.setCancelled(true);
         return;
      }

      if (this.sanitizeCursor(event)) {
         return;
      }

      if (this.plugin.getSellGuiManager() != null && this.plugin.getSellGuiManager().isSellGui(topInventory)) {
         this.plugin.getSellGuiManager().handleDrag(event);
         return;
      }

      if (topInventory.getHolder() instanceof ZaminInventoryHolder) {
         event.setCancelled(true);
         return;
      }

      this.cancelDragIntoTrackedMenu(event);
   }

   private boolean sanitizeCursor(InventoryDragEvent event) {
      if (!(event.getWhoClicked() instanceof Player) || this.plugin.getGuiOwnedItemService() == null) {
         return false;
      }

      Player player = (Player) event.getWhoClicked();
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

      Player player = (Player) event.getWhoClicked();
      if (!this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return;
      }

      // Engine menus have no drag handling of their own: block drags into the
      // top inventory so items can never be planted into a menu.
      if (Menu.isInMenu(player)) {
         Inventory top = InventoryViewAccess.getTopInventory(event);
         int topInventorySize = top == null ? 0 : top.getSize();
         for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topInventorySize) {
               event.setCancelled(true);
               return;
            }
         }
      }
   }
}
