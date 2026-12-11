package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.settings.SettingsSnapshot;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.notification.NotificationKey;

public class SearchSubcommand extends ZaminSubCommand {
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
         this.notice(NotificationKey.SHOP_GAMEMODE_BLOCKED, Lang.MSG_GAMEMODEBANNED.toMsg().replace("%gamemode%", this.player.getGameMode().toString().toLowerCase()));
      } else if (!PermissionManager.hasPermission(this.player, "zaminshop.player.bypass.world") && Settings.disableShopsInWorlds.contains(this.player.getLocation().getWorld().getName())) {
         this.notice(NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBANNED.toMsg().replace("%world%", this.player.getLocation().getWorld().getName()));
      } else {
         this.main.getShopManager().openSearchResults(this.player, this.buildStringFromArgs(0, this.args.length - 1));
      }
   }
}
