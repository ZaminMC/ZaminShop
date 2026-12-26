package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

final class PlayerConnectionHandler {
   private final ZaminShopPlugin plugin;
   private final PlatformScheduler scheduler;
   private final Consumer<Player> escapedGuiItemCleaner;

   PlayerConnectionHandler(ZaminShopPlugin plugin, PlatformScheduler scheduler, Consumer<Player> escapedGuiItemCleaner) {
      this.plugin = plugin;
      this.scheduler = scheduler;
      this.escapedGuiItemCleaner = escapedGuiItemCleaner;
   }

   void handleJoin(Player player) {
      this.plugin.getPlayerManager().loadData(player, new Callback<PlayerData>() {
         @Override
         public void onSuccess(PlayerData ignored) {
            if (PlayerConnectionHandler.this.plugin.getFavoriteService() != null) {
               PlayerConnectionHandler.this.plugin.getFavoriteService().preload(player);
            }
            if (PlayerConnectionHandler.this.plugin.getRecentTransactionService() != null) {
               PlayerConnectionHandler.this.plugin.getRecentTransactionService().preload(player);
            }
         }

         @Override
         public void onFailure(PlayerData ignored) {
         }
      });
      this.scheduler.runAtEntityLater(player, () -> this.escapedGuiItemCleaner.accept(player), 2L);
   }

   void handleQuit(Player player) {
      if (this.plugin.getSellGuiManager() != null) {
         this.plugin.getSellGuiManager().handleQuit(player);
      }

      this.plugin.getTransactionService().getLockService().unlock(player);
      if (this.plugin.getPlaceholderContextService() != null) {
         this.plugin.getPlaceholderContextService().clearPlayer(player.getUniqueId());
      }

      if (this.plugin.getNotificationService() != null) {
         this.plugin.getNotificationService().clear(player.getUniqueId());
      }

      if (this.plugin.getSuspiciousTransactionService() != null) {
         this.plugin.getSuspiciousTransactionService().clear(player.getUniqueId());
      }
      if (this.plugin.getFavoriteService() != null) {
         this.plugin.getFavoriteService().unload(player);
      }
      if (this.plugin.getRecentTransactionService() != null) {
         this.plugin.getRecentTransactionService().unload(player);
      }

      this.closeTrackedMenu(player);
      this.escapedGuiItemCleaner.accept(player);
      this.plugin.getPlayerManager().unloadData(player);
   }

   private void closeTrackedMenu(Player player) {
      if (!this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return;
      }

      try {
         PlayerData playerData = this.plugin.getPlayerManager().getPlayerData(player);
         if (playerData.hasOpenMenu()) {
            playerData.resetOpenMenu();
         }
         if (this.plugin.getEngineMenuDataService() != null) {
            this.plugin.getEngineMenuDataService().clearPendingTrade(player);
         }
      } catch (PlayerDataNotLoadedException exception) {
         this.plugin.debug("Skipping quit menu cleanup for unloaded player " + player.getName());
      }
   }
}
