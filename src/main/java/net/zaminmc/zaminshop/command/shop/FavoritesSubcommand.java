package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;

public class FavoritesSubcommand extends ZaminSubCommand {
   public FavoritesSubcommand() {
      this.aliases.add("favorites");
      this.correctUsage = Lang.MSG_CMD_ZAMINSHOP_FAVORITES_USAGE.toString();
      this.permission = "zaminshop.player.favorite";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      this.main.getShopManager().openFavorites(this.player);
   }
}
