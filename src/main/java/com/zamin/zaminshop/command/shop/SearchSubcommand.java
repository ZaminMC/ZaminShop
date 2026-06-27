package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.settings.SettingsSnapshot;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.notification.NotificationKey;

public class SearchSubcommand extends BSubCommand {
   public SearchSubcommand() {
      this.aliases.add("search");
      this.aliases.add("find");
      this.correctUsage = Lang.MSG_CMD_ZAMINSHOP_SEARCH_USAGE.toString();
      this.permission = "zaminshop.player.search";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      SettingsSnapshot snapshot = Settings.getSnapshot();
      boolean searchEnabled = snapshot == null ? Settings.searchEnabled : snapshot.getMenuSettings().isSearchEnabled();
      if (!searchEnabled) {
         this.notice(NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
      } else if (this.args.length < 1) {
         this.main.getShopManager().requestSearchInput(this.player, null, null, null);
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.gamemode") && Settings.disableShopsInGamemodes.contains(this.player.getGameMode())) {
         this.notice(NotificationKey.SHOP_GAMEMODE_BLOCKED, String.valueOf(Lang.PREFIX) + Lang.MSG_GAMEMODEBANNED.toString().replace("%gamemode%", this.player.getGameMode().toString().toLowerCase()));
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.world") && Settings.disableShopsInWorlds.contains(this.player.getLocation().getWorld().getName())) {
         this.notice(NotificationKey.SHOP_WORLD_BLOCKED, String.valueOf(Lang.PREFIX) + Lang.MSG_WORLDBANNED.toString().replace("%world%", this.player.getLocation().getWorld().getName()));
      } else {
         this.main.getShopManager().openSearchResults(this.player, this.buildStringFromArgs(0, this.args.length - 1));
      }
   }
}
