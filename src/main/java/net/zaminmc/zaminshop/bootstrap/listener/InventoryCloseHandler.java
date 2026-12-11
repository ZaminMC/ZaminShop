package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionHolder;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService.PendingTrade;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryViewAccess;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

/**
 * Handles inventory closes. Engine menus carry their own close handling; the
 * tracking cleanup (openMenuId, pending trade, back-on-close) runs here.
 */
final class InventoryCloseHandler {
   private final ZaminShopPlugin plugin;
   private final Consumer<Player> escapedGuiItemCleaner;

   InventoryCloseHandler(ZaminShopPlugin plugin, Consumer<Player> escapedGuiItemCleaner) {
      this.plugin = plugin;
      this.escapedGuiItemCleaner = escapedGuiItemCleaner;
   }

   void handle(InventoryCloseEvent event) {
      Player player = (Player) event.getPlayer();
      if (this.plugin.getSellGuiManager() != null && this.plugin.getSellGuiManager().isSellGui(event.getInventory())) {
         this.plugin.getSellGuiManager().handleClose(event);
         this.escapedGuiItemCleaner.accept(player);
         return;
      }
      this.closeTrackedMenu(player);
      this.escapedGuiItemCleaner.accept(player);
   }

   private void closeTrackedMenu(Player player) {
      if (!this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return;
      }

      PlayerData playerData;
      try {
         playerData = this.plugin.getPlayerManager().getPlayerData(player);
      } catch (PlayerDataNotLoadedException exception) {
         return;
      }

      if (!playerData.hasOpenMenu()) {
         return;
      }

      if (playerData.isSwitchingGui()) {
         // Internal transition or deliberate close: decide one tick later
         // whether the replacement menu really opened.
         net.zaminmc.zaminshop.util.InventoryUtils.updateInventory(player, playerData);
         net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> this.resolveSuppressedClose(player), 1L);
         return;
      }

      String closedTarget = playerData.getOpenMenuId();
      this.cleanupClosedMenu(player, playerData, closedTarget);

      if (this.plugin.getMenuNavigationService() != null) {
         this.plugin.getMenuNavigationService().handleManualClose(player, playerData, closedTarget);
      }
   }

   /**
    * A close that was flagged as a transition: when nothing reopened within a
    * tick the tracking is stale and is cleared without a back-on-close reopen.
    */
   private void resolveSuppressedClose(Player player) {
      if (!player.isOnline() || !this.plugin.isEnabled()) {
         return;
      }

      PlayerData playerData;
      try {
         playerData = this.plugin.getPlayerManager().getPlayerData(player);
      } catch (PlayerDataNotLoadedException exception) {
         return;
      }

      if (!playerData.hasOpenMenu()) {
         return;
      }

      Inventory topInventory = InventoryViewAccess.getTopInventory(player);
      boolean replaced = Menu.isInMenu(player)
         || (topInventory != null && topInventory.getHolder() instanceof CurrencySelectionHolder)
         || (this.plugin.getSellGuiManager() != null && this.plugin.getSellGuiManager().isSellGui(topInventory));
      if (replaced) {
         return;
      }

      this.cleanupClosedMenu(player, playerData, playerData.getOpenMenuId());
   }

   private void cleanupClosedMenu(Player player, PlayerData playerData, String closedTarget) {
      playerData.resetOpenMenu();

      EngineMenuDataService menuData = this.plugin.getEngineMenuDataService();
      if (menuData != null && menuData.getPendingTrade(player) != null) {
         // Closing any engine menu drops the pending trade context; the
         // transactional menus reopen with a fresh one when needed.
         menuData.clearPendingContext(player);
      }

      if (this.plugin.getMenuInputService() != null) {
         this.plugin.getMenuInputService().handleEngineMenuClosed(player);
      }

      // %storage-buyable% must report 0 once the amount selector is gone instead
      // of a capacity captured during the last render.
      if (this.plugin.getPlaceholderContextService() != null) {
         this.plugin.getPlaceholderContextService().clearSelectedItemAt(player);
      }
   }
}
