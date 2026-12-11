package com.zamin.zaminshop.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.command.shop.AddPriceModifierSubcommand;
import com.zamin.zaminshop.command.shop.CheckPriceModifiersSubcommand;
import com.zamin.zaminshop.command.shop.CheckShopSubcommand;
import com.zamin.zaminshop.command.shop.BlockLinkSubcommand;
import com.zamin.zaminshop.command.shop.DumpSubcommand;
import com.zamin.zaminshop.command.shop.FavoritesSubcommand;
import com.zamin.zaminshop.command.shop.HelpSubcommand;
import com.zamin.zaminshop.command.shop.HooksSubcommand;
import com.zamin.zaminshop.command.shop.LanguageSubcommand;
import com.zamin.zaminshop.command.shop.LookupSubcommand;
import com.zamin.zaminshop.command.shop.MigrateSubcommand;
import com.zamin.zaminshop.command.shop.SetPriceSubcommand;
import com.zamin.zaminshop.command.shop.PlaceholdersSubcommand;
import com.zamin.zaminshop.command.shop.RecentTransactionsSubcommand;
import com.zamin.zaminshop.command.shop.ReloadSubcommand;
import com.zamin.zaminshop.command.shop.RenderSubcommand;
import com.zamin.zaminshop.command.shop.ResetPriceModifierSubcommand;
import com.zamin.zaminshop.command.shop.SearchSubcommand;
import com.zamin.zaminshop.command.shop.SellGuiSubcommand;
import com.zamin.zaminshop.common.support.ZaminCommand;
import com.zamin.zaminshop.common.support.ZaminSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.settings.SettingsSnapshot;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ZaminShopCommand extends ZaminCommand implements CommandExecutor {
   private final List<ZaminSubCommand> shopSubcommands = new ArrayList<>();
   private final List<ZaminSubCommand> adminSubcommands = new ArrayList<>();

   public ZaminShopCommand(ZaminShopPlugin main) {
      super(main);
      this.shopSubcommands.add(new HelpSubcommand(false));
      this.shopSubcommands.add(new FavoritesSubcommand());
      this.shopSubcommands.add(new RecentTransactionsSubcommand());
      this.shopSubcommands.add(new SearchSubcommand());
      this.shopSubcommands.add(new PlaceholdersSubcommand());
      this.shopSubcommands.add(new SellGuiSubcommand());

      this.adminSubcommands.add(new HelpSubcommand(true));
      this.adminSubcommands.add(new DumpSubcommand());
      this.adminSubcommands.add(new HooksSubcommand());
      this.adminSubcommands.add(new LookupSubcommand());
      this.adminSubcommands.add(new RenderSubcommand());
      this.adminSubcommands.add(new AddPriceModifierSubcommand());
      this.adminSubcommands.add(new CheckShopSubcommand());
      this.adminSubcommands.add(new CheckPriceModifiersSubcommand());
      this.adminSubcommands.add(new ReloadSubcommand());
      this.adminSubcommands.add(new MigrateSubcommand());
      this.adminSubcommands.add(new SetPriceSubcommand());
      this.adminSubcommands.add(new RecentTransactionsSubcommand());
      this.adminSubcommands.add(new BlockLinkSubcommand());
      this.adminSubcommands.add(new SearchSubcommand());
      this.adminSubcommands.add(new ResetPriceModifierSubcommand());
      this.adminSubcommands.add(new LanguageSubcommand());

      this.subcommands.addAll(this.shopSubcommands);
      this.subcommands.addAll(this.adminSubcommands);
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (this.tryOpenMenuCommand(sender, label, args)) {
         return true;
      }

      if (this.tryHandleMenuRootCommand(sender, label, args)) {
         return true;
      }

      if (this.tryOpenShopCommand(sender, label, args)) {
         return true;
      }

      if (this.isShopLabel(label)) {
         return this.handleShopCommand(sender, label, args);
      }

      return this.handleAdminCommand(sender, label, args);
   }

   private boolean handleShopCommand(CommandSender sender, String label, String[] args) {
      SettingsSnapshot snapshot = Settings.getSnapshot();
      String shopPackId = this.main.getShopManager().resolveShopPackIdByCommand(label);
      if (args.length > 0) {
         ZaminSubCommand earlySubcommand = this.findSubcommand(this.shopSubcommands, args[0]);
         if (earlySubcommand instanceof HelpSubcommand) {
            earlySubcommand.execute(sender, args);
            return true;
         }
      }

      if (!this.main.getShopManager().areShopsLoaded()) {
         this.sendNotLoaded(sender);
         return true;
      }

      if (args.length < 1) {
         return this.openShopDirectory(sender, shopPackId);
      }

      if (sender instanceof Player && this.main.getMenuRegistry() != null) {
         String menuId = this.main.getMenuRegistry().findMenuByCommand(label, args);
         if (menuId != null && !menuId.isEmpty()) {
            return this.openMenuTarget((Player)sender, menuId);
         }
      }

      Shop commandShop = this.main.getShopManager().resolveShopByCommand(label, args);
      if (commandShop != null) {
         return this.openShopTarget(sender, commandShop);
      }

      if ("search".equalsIgnoreCase(args[0]) || "find".equalsIgnoreCase(args[0])) {
         return this.handleScopedSearch(sender, args, shopPackId);
      }

      ZaminSubCommand subcommand = this.findSubcommand(this.shopSubcommands, args[0]);
      if (subcommand != null) {
         subcommand.execute(sender, args);
         return true;
      }

      if (!(sender instanceof Player)) {
         sender.sendMessage(Lang.MSG_INGAMEONLY.toMsg());
         return true;
      }

      Player player = (Player)sender;
      if (!this.canAccessShopCommand(player)) {
         return true;
      }

      boolean searchEnabled = snapshot == null ? Settings.searchEnabled : snapshot.getMenuSettings().isSearchEnabled();
      boolean searchOnUnknown = snapshot == null ? Settings.searchOnUnknownShopCommand : snapshot.getMenuSettings().isSearchOnUnknownShopCommand();
      if (searchEnabled && searchOnUnknown) {
         this.main.getShopManager().openSearchResults(player, String.join(" ", args), null, 0, shopPackId, null);
      } else {
         this.notice(player, NotificationKey.INVALID_COMMAND, Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/shop <help|search|favorite|recent>").replace("%help%", "/shop help"));
      }

      return true;
   }

   private boolean handleAdminCommand(CommandSender sender, String label, String[] args) {
      if (sender instanceof Player && this.main.getMenuRegistry() != null) {
         String menuId = this.main.getMenuRegistry().findMenuByCommand(label, args);
         if (menuId != null && !menuId.isEmpty()) {
            return this.openMenuTarget((Player)sender, menuId);
         }
      }

      Shop commandShop = this.main.getShopManager().resolveShopByCommand(label, args);
      if (commandShop != null) {
         return this.openShopTarget(sender, commandShop);
      }

      if (args.length < 1) {
         if (!Settings.isHardcodedCommandDisabled("help") && !Settings.isHardcodedCommandDisabled("?") && PermissionManager.hasPermission(sender, "zaminshop.admin.help")) {
            new HelpSubcommand(true).sendHelp(sender, 1);
            return true;
         }

         this.sendAbout(sender);
         return true;
      }

      // "hooks" routes through the subcommand like everything else; the
      // diagnostics permission gates it for console and players alike.
      ZaminSubCommand subcommand = this.findSubcommand(this.adminSubcommands, args[0]);
      if (subcommand != null) {
         subcommand.execute(sender, args);
         return true;
      }

      if (!this.main.getShopManager().areShopsLoaded()) {
         this.sendNotLoaded(sender);
         return true;
      }

      if (Bukkit.getPlayer(args[0]) != null) {
         return this.openShopForOtherPlayer(sender, args);
      }

      this.notice(sender, NotificationKey.INVALID_COMMAND, Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/zaminshop help").replace("%help%", "/zaminshop help"));
      return true;
   }

   private boolean openShopDirectory(CommandSender sender, String shopPackId) {
      if (!(sender instanceof Player)) {
         sender.sendMessage(Lang.MSG_INGAMEONLY.toMsg());
         return true;
      }

      Player player = (Player)sender;
      SettingsSnapshot snapshot = Settings.getSnapshot();
      boolean disableMainMenu = snapshot == null ? Settings.disableMainMenu : snapshot.getMenuSettings().isDisableMainMenu();
      if (disableMainMenu) {
         this.notice(player, NotificationKey.SHOP_UNAVAILABLE, Lang.MSG_MAIN_MENU_DISABLED.toMsg());
         return true;
      }

      if (!this.canAccessShopCommand(player)) {
         return true;
      }

      if (shopPackId == null || shopPackId.trim().isEmpty()) {
         this.main.getShopManager().openShopDirectory(player);
      } else {
         this.main.getShopManager().openShopPackMain(player, shopPackId, false, null);
      }

      return true;
   }

   private boolean handleScopedSearch(CommandSender sender, String[] args, String shopPackId) {
      if (!(sender instanceof Player)) {
         sender.sendMessage(Lang.MSG_INGAMEONLY.toMsg());
         return true;
      }

      Player player = (Player)sender;
      if (!this.canAccessShopCommand(player)) {
         return true;
      }

      SettingsSnapshot snapshot = Settings.getSnapshot();
      boolean searchEnabled = snapshot == null ? Settings.searchEnabled : snapshot.getMenuSettings().isSearchEnabled();
      if (!searchEnabled) {
         this.notice(player, NotificationKey.SEARCH_DISABLED, Lang.MSG_SEARCH_DISABLED.toMsg());
         return true;
      }

      if (args.length < 2) {
         this.main.getShopManager().requestSearchInput(player, shopPackId, null, null);
         return true;
      }

      this.main.getShopManager().openSearchResults(player, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)), null, 0, shopPackId, null);
      return true;
   }

   private boolean openShopForOtherPlayer(CommandSender sender, String[] args) {
      Player target = Bukkit.getPlayer(args[0]);
      if (target == null) {
         this.notice(sender, NotificationKey.INVALID_COMMAND, Lang.MSG_INVALIDPLAYER.toMsg());
         return true;
      }

      if (!PermissionManager.hasPermission(sender, "zaminshop.admin.open-others")) {
         this.notice(sender, NotificationKey.NO_PERMISSION, Lang.MSG_NOACCESS.toMsg());
         return true;
      }

      if (Settings.disableShopsInGamemodes.contains(target.getGameMode())) {
         this.notice(sender, NotificationKey.SHOP_GAMEMODE_BLOCKED, Lang.MSG_GAMEMODEBANNEDTARGET.toMsg().replace("%player%", target.getName()).replace("%gamemode%", target.getGameMode().toString().toLowerCase(Locale.ROOT)));
         return true;
      }

      if (!Settings.disableSudoWorldPermissionCheck && Settings.disableShopsInWorlds.contains(target.getLocation().getWorld().getName())) {
         this.notice(sender, NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBANNEDTARGET.toMsg().replace("%player%", target.getName()).replace("%world%", target.getLocation().getWorld().getName()));
         return true;
      }

      if (args.length == 1) {
         SettingsSnapshot snapshot = Settings.getSnapshot();
         boolean disableMainMenu = snapshot == null ? Settings.disableMainMenu : snapshot.getMenuSettings().isDisableMainMenu();
         if (disableMainMenu) {
            this.notice(sender, NotificationKey.SHOP_UNAVAILABLE, Lang.MSG_MAIN_MENU_DISABLED.toMsg());
         } else {
            this.main.getShopManager().openShopDirectory(target, Settings.sudoAllowAllShopsAccess);
         }

         return true;
      }

      String shopId = args[1];
      int page = 1;
      if (args.length > 2 && NumberUtils.isPositiveInteger(args[2])) {
         page = Integer.parseInt(args[2]);
      }

      this.main.getShopManager().openShopMenu(target, shopId, page, false);
      return true;
   }

   private boolean canAccessShopCommand(Player player) {
      if (!PermissionManager.hasPermission(player, "zaminshop.player.bypass.gamemode") && Settings.disableShopsInGamemodes.contains(player.getGameMode())) {
         this.notice(player, NotificationKey.SHOP_GAMEMODE_BLOCKED, Lang.MSG_GAMEMODEBANNED.toMsg().replace("%gamemode%", player.getGameMode().toString().toLowerCase(Locale.ROOT)));
         return false;
      }

      if (!PermissionManager.hasPermission(player, "zaminshop.player.bypass.world") && Settings.disableShopsInWorlds.contains(player.getLocation().getWorld().getName())) {
         this.notice(player, NotificationKey.SHOP_WORLD_BLOCKED, Lang.MSG_WORLDBANNED.toMsg().replace("%world%", player.getLocation().getWorld().getName()));
         return false;
      }

      return true;
   }

   private void sendAbout(CommandSender sender) {
      sender.sendMessage(ChatUtils.fixColors("&aRunning ZaminShop &f" + this.main.getDescription().getVersion()));
      sender.sendMessage(ChatUtils.fixColors("&7created by Zamin"));
      sender.sendMessage(ChatUtils.fixColors("&7Use /zaminshop help for available commands."));
   }

   private void sendNotLoaded(CommandSender sender) {
      boolean delivered = this.main.getNotificationService().send(
         sender,
         NotificationKey.SHOP_UNAVAILABLE,
         this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg()
      );
      if (delivered && !Settings.hideShopLoadingSupportMessage) {
         sender.sendMessage(ChatUtils.fixColors(this.main.getLanguageManager().get("messages.startup.support-hint")));
      }
   }

   private ZaminSubCommand findSubcommand(List<ZaminSubCommand> commands, String alias) {
      String normalized = alias.toLowerCase(Locale.ROOT);
      for(ZaminSubCommand subcommand : commands) {
         if (this.isSubcommandDisabled(subcommand)) {
            continue;
         }
         if (subcommand.aliases.contains(normalized)) {
            return subcommand;
         }
      }

      return null;
   }

   private boolean isShopLabel(String label) {
      return this.main.getShopManager().isShopPackCommand(label);
   }

   private boolean tryOpenMenuCommand(CommandSender sender, String label, String[] args) {
      if (!(sender instanceof Player) || this.main.getMenuRegistry() == null) {
         return false;
      }

      String menuId = this.main.getMenuRegistry().findMenuByCommand(label, args);
      return menuId != null && !menuId.isEmpty() && this.openMenuTarget((Player)sender, menuId);
   }

   private boolean tryHandleMenuRootCommand(CommandSender sender, String label, String[] args) {
      if (!(sender instanceof Player) || this.main.getMenuRegistry() == null) {
         return false;
      }

      String menuId = this.main.getMenuRegistry().findMenuByRootCommand(label);
      if (menuId == null || menuId.isEmpty()) {
         return false;
      }

      Player player = (Player)sender;
      if ("search".equalsIgnoreCase(menuId)) {
         if (args.length == 0) {
            this.main.getShopManager().requestSearchInput(player, null, null, null);
         } else {
            this.main.getShopManager().openSearchResults(player, String.join(" ", args), null, 0, null, null);
         }
         return true;
      }

      return args.length == 0 && this.openMenuTarget(player, menuId);
   }

   private boolean tryOpenShopCommand(CommandSender sender, String label, String[] args) {
      Shop shop = this.main.getShopManager().resolveShopByCommand(label, args);
      return shop != null && this.openShopTarget(sender, shop);
   }

   private boolean openMenuTarget(Player player, String menuId) {
      if ("favorites".equalsIgnoreCase(menuId)) {
         this.main.getShopManager().openFavorites(player);
         return true;
      }

      if ("recent".equalsIgnoreCase(menuId)) {
         this.main.getShopManager().openRecentTransactions(player);
         return true;
      }

      if ("sell".equalsIgnoreCase(menuId)) {
         this.main.getSellGuiManager().open(player);
         return true;
      }

      if (menuId.startsWith("shop-pack:")) {
         this.main.getShopManager().openShopPackMain(player, menuId.substring("shop-pack:".length()), false, null);
         return true;
      }

      this.main.getShopManager().openConfiguredMenu(player, menuId, null);
      return true;
   }

   private boolean openShopTarget(CommandSender sender, Shop shop) {
      if (!(sender instanceof Player)) {
         sender.sendMessage(Lang.MSG_INGAMEONLY.toMsg());
         return true;
      }

      Player player = (Player)sender;
      if (!this.main.getShopManager().areShopsLoaded()) {
         this.sendNotLoaded(sender);
         return true;
      }

      if (!this.canAccessShopCommand(player)) {
         return true;
      }

      this.main.getShopManager().openShopMenu(player, shop, false);
      return true;
   }

   private void notice(CommandSender sender, NotificationKey key, String message) {
      this.main.getNotificationService().send(sender, key, message);
   }

   private boolean isSubcommandDisabled(ZaminSubCommand subcommand) {
      for (String alias : subcommand.aliases) {
         if (Settings.isHardcodedCommandDisabled(alias)) {
            return true;
         }
      }
      return false;
   }
}
