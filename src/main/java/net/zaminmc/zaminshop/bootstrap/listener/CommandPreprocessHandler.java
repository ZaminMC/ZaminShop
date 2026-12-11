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
      if (event == null || event.getMessage() == null || this.plugin.getMenuRegistry() == null || !this.plugin.getShopManager().areShopsLoaded()) {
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

      String[] args = parts.length > 1 ? java.util.Arrays.copyOfRange(parts, 1, parts.length) : new String[0];
      org.bukkit.entity.Player player = event.getPlayer();
      String menuId = this.plugin.getMenuRegistry().findMenuByCommand(rootLabel, args);
      if (menuId != null && !menuId.isEmpty()) {
         event.setCancelled(true);
         this.openPreprocessedMenu(player, menuId, args);
         return;
      }

      Shop shop = this.plugin.getShopManager().resolveShopByCommand(rootLabel, args);
      if (shop != null) {
         event.setCancelled(true);
         this.plugin.getShopManager().openShopMenu(player, shop, false);
         return;
      }

      String packId = this.plugin.getShopManager().resolveShopPackIdByCommand(rootLabel);
      if (packId != null && args.length == 0) {
         event.setCancelled(true);
         this.plugin.getShopManager().openShopPackMain(player, packId, false, null);
         return;
      }

      menuId = this.plugin.getMenuRegistry().findMenuByRootCommand(rootLabel);
      if (menuId != null && !menuId.isEmpty()) {
         event.setCancelled(true);
         this.openPreprocessedMenu(player, menuId, args);
      }
   }

   private void openPreprocessedMenu(org.bukkit.entity.Player player, String menuId, String[] args) {
      if (player == null || menuId == null || menuId.trim().isEmpty()) {
         return;
      }

      if ("favorites".equalsIgnoreCase(menuId)) {
         this.plugin.getShopManager().openFavorites(player);
         return;
      }

      if ("recent".equalsIgnoreCase(menuId)) {
         this.plugin.getShopManager().openRecentTransactions(player);
         return;
      }

      if ("sell".equalsIgnoreCase(menuId)) {
         this.plugin.getSellGuiManager().open(player);
         return;
      }

      if ("search".equalsIgnoreCase(menuId)) {
         if (args != null && args.length > 0) {
            this.plugin.getShopManager().openSearchResults(player, String.join(" ", args), null, 0, null, null);
         } else {
            this.plugin.getShopManager().requestSearchInput(player, null, null, null);
         }
         return;
      }

      if (menuId.startsWith("shop-pack:")) {
         this.plugin.getShopManager().openShopPackMain(player, menuId.substring("shop-pack:".length()), false, null);
         return;
      }

      this.plugin.getShopManager().openConfiguredMenu(player, menuId, null);
   }
}
