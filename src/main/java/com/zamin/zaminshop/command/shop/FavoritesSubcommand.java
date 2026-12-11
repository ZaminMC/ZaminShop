package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.ZaminSubCommand;
import com.zamin.zaminshop.config.Lang;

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
