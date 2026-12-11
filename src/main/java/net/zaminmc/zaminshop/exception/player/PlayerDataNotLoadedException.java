package net.zaminmc.zaminshop.exception.player;

import org.bukkit.OfflinePlayer;

public class PlayerDataNotLoadedException extends RuntimeException {
   private static final long serialVersionUID = 1L;

   public PlayerDataNotLoadedException(OfflinePlayer player) {
      super("ZaminShop player data is not loaded for " + player.getName() + ".");
   }
}


