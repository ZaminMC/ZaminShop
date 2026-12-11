package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.gui.menu.MenuBackTarget;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryUtils;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;

final class InventoryCloseHandler {
   private final ZaminShopPlugin plugin;
   private final Consumer<Player> escapedGuiItemCleaner;
   private final BiConsumer<Player, MenuSession> closeActionExecutor;
   private final BiConsumer<Player, MenuSession> menuClosedHandler;

   InventoryCloseHandler(ZaminShopPlugin plugin, Consumer<Player> escapedGuiItemCleaner, BiConsumer<Player, MenuSession> closeActionExecutor, BiConsumer<Player, MenuSession> menuClosedHandler) {
      this.plugin = plugin;
      this.escapedGuiItemCleaner = escapedGuiItemCleaner;
      this.closeActionExecutor = closeActionExecutor;
      this.menuClosedHandler = menuClosedHandler;
   }

   void handle(InventoryCloseEvent event) {
      Player player = (Player)event.getPlayer();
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

      if (playerData.hasOpenMenu() && !playerData.isSwitchingGui()) {
         MenuSession session = playerData.getOpenMenu();
         MenuBackTarget backOnCloseTarget = session.getBackOnCloseTarget();
         boolean suppressed = session.consumeBackOnCloseSuppression();
         session.markClosed();
         InventoryUtils.updateInventory(player, playerData);
         playerData.resetOpenMenu();
         this.menuClosedHandler.accept(player, session);
         this.closeActionExecutor.accept(player, session);
         if (this.plugin.getMenuNavigationService() != null) {
            this.plugin.getMenuNavigationService().handleManualClose(player, playerData, session, backOnCloseTarget, suppressed);
         }
      }
   }
}
