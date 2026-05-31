package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.security.permission.PermissionManager;

public class SearchSubcommand extends BSubCommand {
   public SearchSubcommand() {
      this.aliases.add("search");
      this.aliases.add("find");
      this.correctUsage = Lang.MSG_CMD_ZAMINSHOP_SEARCH_USAGE.toString();
      this.permission = "zaminshop.player.search";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      if (!Settings.searchEnabled) {
         this.msg(Lang.MSG_SEARCH_DISABLED.toMsg());
      } else if (this.args.length < 1) {
         this.sendCorrectUsage();
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.gamemode") && Settings.disableShopsInGamemodes.contains(this.player.getGameMode())) {
         this.msg(String.valueOf(Lang.PREFIX) + Lang.MSG_GAMEMODEBANNED.toString().replace("%gamemode%", this.player.getGameMode().toString().toLowerCase()));
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.world") && Settings.disableShopsInWorlds.contains(this.player.getLocation().getWorld().getName())) {
         this.msg(String.valueOf(Lang.PREFIX) + Lang.MSG_WORLDBANNED.toString().replace("%world%", this.player.getLocation().getWorld().getName()));
      } else {
         this.main.getShopManager().openSearchResults(this.player, this.buildStringFromArgs(0, this.args.length - 1));
      }
   }
}
