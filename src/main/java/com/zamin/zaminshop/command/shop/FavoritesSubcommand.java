package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;

public class FavoritesSubcommand extends BSubCommand {
   public FavoritesSubcommand() {
      this.aliases.add("fav");
      this.aliases.add("favorite");
      this.aliases.add("favorites");
      this.correctUsage = Lang.MSG_CMD_ZAMINSHOP_FAVORITES_USAGE.toString();
      this.permission = "zaminshop.player.favorite";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      this.main.getShopManager().openFavorites(this.player);
   }
}
