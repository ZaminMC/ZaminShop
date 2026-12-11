package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.ZaminSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.notification.NotificationKey;

public class RecentTransactionsSubcommand extends ZaminSubCommand {
   public RecentTransactionsSubcommand() {
      this.aliases.add("recent");
      this.correctUsage = Lang.MSG_CMD_ZAMINSHOP_RECENT_USAGE.toString();
      this.permission = "zaminshop.player.recent";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      if (!Settings.recentMenuEnabled) {
         this.notice(NotificationKey.RECENT_DISABLED, Lang.MSG_RECENT_DISABLED.toMsg());
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.gamemode") && Settings.disableShopsInGamemodes.contains(this.player.getGameMode())) {
         this.notice(NotificationKey.SHOP_GAMEMODE_BLOCKED, Lang.MSG_GAMEMODEBANNED.toMsg().replace("%gamemode%", this.player.getGameMode().toString().toLowerCase()));
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.world") && Settings.disableShopsInWorlds.contains(this.player.getLocation().getWorld().getName())) {
         this.notice(NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBANNED.toMsg().replace("%world%", this.player.getLocation().getWorld().getName()));
      } else {
         this.main.getShopManager().openRecentTransactions(this.player);
      }
   }
}
