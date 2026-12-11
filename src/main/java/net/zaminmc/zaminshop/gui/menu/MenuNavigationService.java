package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

public final class MenuNavigationService {
   private final ZaminShopPlugin plugin;
   private final Map<UUID, MenuBackTarget> pendingBackOnCloseTargets = new ConcurrentHashMap<UUID, MenuBackTarget>();
   private final Map<UUID, MenuBackTarget> pendingReopenParentTargets = new ConcurrentHashMap<UUID, MenuBackTarget>();

   public MenuNavigationService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public void beginActionChain(Player player, MenuSession currentSession) {
      if (player == null) {
         return;
      }

      this.pendingBackOnCloseTargets.remove(player.getUniqueId());
      this.debug(player, currentSession, "action chain started");
   }

   public void armBackOnClose(Player player, MenuSession currentSession) {
      if (!Settings.backOnCloseEnabled || player == null || currentSession == null) {
         return;
      }

      MenuBackTarget target = MenuBackTarget.capture(currentSession, Math.max(1, Settings.backOnCloseMaxDepth));
      if (target == null) {
         return;
      }

      this.pendingBackOnCloseTargets.put(player.getUniqueId(), target);
      this.debug(player, currentSession, "pending target captured");
   }

   public void endActionChain(Player player) {
      if (player == null) {
         return;
      }

      MenuBackTarget cleared = this.pendingBackOnCloseTargets.remove(player.getUniqueId());
      if (cleared != null) {
         this.debug(player, null, "pending target cleared unused");
      }
   }

   public void prepareTransition(Player player, PlayerData playerData, MenuSession nextSession) {
      if (playerData == null || nextSession == null) {
         return;
      }

      MenuSession currentSession = playerData.hasOpenMenu() ? playerData.getOpenMenu() : null;
      if (currentSession != null && currentSession != nextSession) {
         currentSession.suppressBackOnCloseForNextClose();
      }

      UUID playerId = player == null ? null : player.getUniqueId();
      if (playerId == null) {
         return;
      }

      MenuBackTarget attachedTarget = this.pendingReopenParentTargets.remove(playerId);
      if (attachedTarget == null) {
         attachedTarget = this.pendingBackOnCloseTargets.remove(playerId);
      }
      nextSession.setBackOnCloseTarget(attachedTarget);
      if (attachedTarget != null) {
         this.debug(player, nextSession, "pending target consumed");
      }
   }

   public void suppressCurrentClose(Player player) {
      if (player == null || this.plugin == null || !this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return;
      }

      try {
         PlayerData playerData = this.plugin.getPlayerManager().getPlayerData(player);
         if (playerData.hasOpenMenu() && playerData.getOpenMenu() != null) {
            playerData.getOpenMenu().suppressBackOnCloseForNextClose();
         }
      } catch (PlayerDataNotLoadedException ignored) {
      }
   }

   public void clearPlayer(Player player) {
      if (player == null) {
         return;
      }

      UUID playerId = player.getUniqueId();
      this.pendingBackOnCloseTargets.remove(playerId);
      this.pendingReopenParentTargets.remove(playerId);
   }

   public void clearAll() {
      this.pendingBackOnCloseTargets.clear();
      this.pendingReopenParentTargets.clear();
   }

   public void handleManualClose(Player player, PlayerData playerData, MenuSession closedSession, MenuBackTarget backTarget, boolean suppressed) {
      if (!Settings.backOnCloseEnabled || player == null || playerData == null || closedSession == null || backTarget == null) {
         return;
      }

      if (!player.isOnline() || !this.plugin.isEnabled()) {
         this.debug(player, closedSession, "close ignored reason=player-offline-or-plugin-disabled");
         return;
      }

      if (suppressed) {
         this.debug(player, closedSession, "close ignored reason=suppressed");
         return;
      }

      if (playerData.isSwitchingGui() || playerData.hasOpenMenu()) {
         this.debug(player, closedSession, "close ignored reason=internal-transition");
         return;
      }

      if (!closedSession.isMenuRuntimeValid(this.plugin.getMenuRuntimeGeneration()) || backTarget.getGeneration() != this.plugin.getMenuRuntimeGeneration()) {
         this.debug(player, closedSession, "close ignored reason=stale-generation");
         return;
      }

      if (backTarget.matches(closedSession)) {
         this.debug(player, closedSession, "close ignored reason=self-target");
         return;
      }

      if (backTarget.getParentBackTarget() == null) {
         this.pendingReopenParentTargets.remove(player.getUniqueId());
      } else {
         this.pendingReopenParentTargets.put(player.getUniqueId(), backTarget.getParentBackTarget());
      }
      this.debug(player, closedSession, "reopen scheduled");
      ZaminShopPlugin.scheduler().runAtEntityLater(player, () -> {
         if (!player.isOnline() || !this.plugin.isEnabled() || !this.plugin.getPlayerManager().isPlayerLoaded(player)) {
            this.pendingReopenParentTargets.remove(player.getUniqueId());
            this.debug(player, closedSession, "reopen failed reason=player-offline-or-plugin-disabled");
            return;
         }

         boolean reopened = backTarget.reopen(this.plugin, player);
         if (!reopened) {
            this.pendingReopenParentTargets.remove(player.getUniqueId());
            this.debug(player, closedSession, "reopen failed reason=target-invalid");
            return;
         }

         if (this.pendingReopenParentTargets.containsKey(player.getUniqueId())) {
            this.pendingReopenParentTargets.remove(player.getUniqueId());
            this.debug(player, closedSession, "reopen failed reason=target-not-opened");
            return;
         }

         this.debug(player, closedSession, "reopen success");
      }, 1L);
   }

   private void debug(Player player, MenuSession session, String message) {
      if (!Settings.debug && !Settings.backOnCloseDebug) {
         return;
      }

      String playerName = player == null ? "unknown" : player.getName();
      String menuId = session == null ? "none" : session.getMenuId();
      this.plugin.debug("[BackOnClose] player=" + playerName + " menu=" + menuId + " " + message);
   }
}
