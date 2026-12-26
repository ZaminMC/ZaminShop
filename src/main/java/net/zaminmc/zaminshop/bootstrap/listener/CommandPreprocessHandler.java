package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import java.util.Locale;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

final class CommandPreprocessHandler {
   private final ZaminShopPlugin plugin;

   CommandPreprocessHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void handle(PlayerCommandPreprocessEvent event) {
      if (event == null || event.getMessage() == null || !this.plugin.getShopManager().areShopsLoaded()) {
         return;
      }

      String message = event.getMessage().trim();
      if (message.isEmpty() || !message.startsWith("/")) {
         return;
      }

      String[] parts = message.substring(1).split("\\s+");
      if (parts.length == 0 || parts[0].trim().isEmpty()) {
         return;
      }

      String rootLabel = parts[0].toLowerCase(Locale.ROOT);
      if (net.zaminmc.zaminshop.util.PluginUtils.isCommandRegistered(rootLabel)) {
         return;
      }

      // Engine menu commands are handled by the embedded engine itself; only
      // the shop-category command shortcuts still need interception here.
      String[] args = parts.length > 1 ? java.util.Arrays.copyOfRange(parts, 1, parts.length) : new String[0];
      org.bukkit.entity.Player player = event.getPlayer();

      Shop shop = this.plugin.getShopManager().resolveShopByCommand(rootLabel, args);
      if (shop != null) {
         event.setCancelled(true);
         this.plugin.getShopManager().openShopMenu(player, shop, false);
      }
   }
}
