package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/**
 * Back-chain navigation for the engine menus. ZaminShop records one serialized
 * back target per player ({@code PlayerData#previousMenuTarget}); this service
 * feeds it during menu transitions and reopens the previous menu when a player
 * closes the current one by hand (the {@code back-on-close} feature).
 */
public final class MenuNavigationService {
   private final ZaminShopPlugin plugin;
   private final Map<UUID, Integer> reopenDepth = new ConcurrentHashMap<UUID, Integer>();

   public MenuNavigationService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   /**
    * Records the back-chain target for the menu about to open.
    */
   public void prepareTransition(PlayerData playerData, String nextTarget) {
      if (playerData == null) {
         return;
      }

      playerData.advanceBackTarget(nextTarget);
   }

   /**
    * Marks the upcoming close as an internal transition or deliberate close so
    * the close handling neither clears the chain nor triggers back-on-close.
    * The flag self-clears shortly after.
    */
   public void suppressCurrentClose(Player player, PlayerData playerData) {
      if (player == null || playerData == null) {
         return;
      }

      playerData.setSwitchingGui(true);
      ZaminShopPlugin.scheduler().runAtEntityLater(player, ignored -> {
         if (player.isOnline()) {
            playerData.setSwitchingGui(false);
         }
      }, 2L);
   }

   /**
    * Handles a manual close of an engine menu: reopens the recorded back target
    * when the back-on-close feature is enabled and a previous menu exists. The
    * reopen consumes the chain, so closing the reopened menu does not bounce
    * back and forth.
    */
   public void handleManualClose(Player player, PlayerData playerData, String closedTarget) {
      if (!Settings.backOnCloseEnabled || player == null || playerData == null || closedTarget == null) {
         return;
      }

      if (!player.isOnline() || this.plugin == null || !this.plugin.isEnabled()) {
         return;
      }

      String previousTarget = playerData.getPreviousMenuTarget();
      if (previousTarget == null || previousTarget.trim().isEmpty()) {
         return;
      }

      if (previousTarget.equalsIgnoreCase(closedTarget)) {
         return;
      }

      int depth = this.reopenDepth.getOrDefault(player.getUniqueId(), 0);
      if (depth >= Math.max(1, Settings.backOnCloseMaxDepth)) {
         return;
      }

      this.reopenDepth.put(player.getUniqueId(), depth + 1);
      ZaminShopPlugin.scheduler().runAtEntityLater(player, () -> {
         try {
            if (!player.isOnline() || !this.plugin.isEnabled() || !this.plugin.getPlayerManager().isPlayerLoaded(player)) {
               return;
            }

            PlayerData current = this.plugin.getPlayerManager().getPlayerData(player);
            if (current.hasOpenMenu() && current.getOpenMenuId() != null) {
               return;
            }

            this.plugin.getShopManager().reopenMenuById(player, previousTarget);
         } finally {
            this.reopenDepth.remove(player.getUniqueId());
         }
      }, 1L);
   }

   public void clearPlayer(Player player) {
      if (player == null) {
         return;
      }

      this.reopenDepth.remove(player.getUniqueId());
   }

   public void clearAll() {
      this.reopenDepth.clear();
   }
}
