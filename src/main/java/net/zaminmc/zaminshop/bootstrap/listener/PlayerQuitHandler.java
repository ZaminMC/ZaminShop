package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

final class PlayerQuitHandler {
   private final ZaminShopPlugin plugin;
   private final GuiTransactionFailureFeedback transactionFailureFeedback;
   private final Consumer<Player> connectionQuit;

   PlayerQuitHandler(ZaminShopPlugin plugin, GuiTransactionFailureFeedback transactionFailureFeedback, Consumer<Player> connectionQuit) {
      this.plugin = plugin;
      this.transactionFailureFeedback = transactionFailureFeedback;
      this.connectionQuit = connectionQuit;
   }

   void handle(Player player) {
      if (player == null) {
         return;
      }

      this.transactionFailureFeedback.clear(player.getUniqueId());
      if (this.plugin.getBlockLinkService() != null) {
         this.plugin.getBlockLinkService().clearPlayer(player);
      }
      if (this.plugin.getCurrencySelectionService() != null) {
         this.plugin.getCurrencySelectionService().clear(player);
      }
      this.connectionQuit.accept(player);
   }
}
