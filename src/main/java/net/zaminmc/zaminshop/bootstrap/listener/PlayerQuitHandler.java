package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

final class PlayerQuitHandler {
   private final ZaminShopPlugin plugin;
   private final Consumer<Player> connectionQuit;

   PlayerQuitHandler(ZaminShopPlugin plugin, Consumer<Player> connectionQuit) {
      this.plugin = plugin;
      this.connectionQuit = connectionQuit;
   }

   void handle(Player player) {
      if (player == null) {
         return;
      }

      if (this.plugin.getBlockLinkService() != null) {
         this.plugin.getBlockLinkService().clearPlayer(player);
      }
      if (this.plugin.getCurrencySelectionService() != null) {
         this.plugin.getCurrencySelectionService().clear(player);
      }
      this.connectionQuit.accept(player);
   }
}
