package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminInventoryHolder;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionHolder;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Routes inventory clicks. Engine menus (every shop menu) are handled by the
 * embedded DeluxeMenus engine's own listener; ZaminShop only handles its
 * remaining built-in inventories (sell GUI, currency selection), the input
 * backends and gui-owned item sanitation.
 */
final class InventoryClickHandler {
   private final ZaminShopPlugin plugin;
   private final CurrencySelectionClickHandler currencyClickHandler;

   InventoryClickHandler(ZaminShopPlugin plugin, CurrencySelectionClickHandler currencyClickHandler) {
      this.plugin = plugin;
      this.currencyClickHandler = currencyClickHandler;
   }

   void handle(InventoryClickEvent event) {
      if (this.plugin.getMenuInputService() != null && this.plugin.getMenuInputService().handleInventoryClick(event)) {
         return;
      }

      if (!(event.getWhoClicked() instanceof Player)) {
         return;
      }

      Player player = (Player) event.getWhoClicked();
      org.bukkit.inventory.Inventory topInventory = InventoryViewAccess.getTopInventory(event);
      if (topInventory == null) {
         event.setCancelled(true);
         return;
      }

      int topInventorySize = topInventory.getSize();
      if (this.plugin.getGuiOwnedItemService() != null) {
         if (this.plugin.getGuiOwnedItemService().sanitizeCursor(player)) {
            event.setCancelled(true);
            player.updateInventory();
            return;
         }

         if (event.getRawSlot() >= topInventorySize && this.plugin.getGuiOwnedItemService().shouldRemoveAsLeakedGuiItem(event.getCurrentItem())) {
            event.setCurrentItem(null);
            event.setCancelled(true);
            player.updateInventory();
            return;
         }
      }

      if (this.plugin.getSellGuiManager() != null && this.plugin.getSellGuiManager().isSellGui(topInventory)) {
         this.plugin.getSellGuiManager().handleClick(event);
         return;
      }

      if (topInventory.getHolder() instanceof CurrencySelectionHolder) {
         event.setCancelled(true);
         this.currencyClickHandler.handle(event, (CurrencySelectionHolder) topInventory.getHolder());
         return;
      }

      if (topInventory.getHolder() instanceof ZaminInventoryHolder) {
         event.setCancelled(true);
         return;
      }

      // Engine menus run their own listener (cancels clicks and dispatches the
      // configured actions); never double-handle them here.
      if (Menu.isInMenu(player)) {
         return;
      }
   }
}
