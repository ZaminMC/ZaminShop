package com.zamin.zaminshop.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.command.shop.AddPriceModifierSubcommand;
import com.zamin.zaminshop.command.shop.CheckPriceModifiersSubcommand;
import com.zamin.zaminshop.command.shop.CheckShopSubcommand;
import com.zamin.zaminshop.command.shop.FavoritesSubcommand;
import com.zamin.zaminshop.command.shop.HelpSubcommand;
import com.zamin.zaminshop.command.shop.LanguageSubcommand;
import com.zamin.zaminshop.command.shop.RecentTransactionsSubcommand;
import com.zamin.zaminshop.command.shop.ReloadSubcommand;
import com.zamin.zaminshop.command.shop.ResetPriceModifierSubcommand;
import com.zamin.zaminshop.command.shop.RiskSubcommand;
import com.zamin.zaminshop.command.shop.SearchSubcommand;
import com.zamin.zaminshop.command.shop.SellGuiSubcommand;
import com.zamin.zaminshop.command.shop.SanitizeSubcommand;
import com.zamin.zaminshop.command.shop.ValidateSubcommand;
import com.zamin.zaminshop.command.shop.WorthSubcommand;
import com.zamin.zaminshop.common.support.BCommand;
import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ZaminShopCommand extends BCommand implements CommandExecutor {
   private final List<BSubCommand> shopSubcommands = new ArrayList<>();
   private final List<BSubCommand> adminSubcommands = new ArrayList<>();

   public ZaminShopCommand(ZaminShopPlugin main) {
      super(main);
      this.shopSubcommands.add(new HelpSubcommand(false));
      this.shopSubcommands.add(new FavoritesSubcommand());
      this.shopSubcommands.add(new RecentTransactionsSubcommand());
      this.shopSubcommands.add(new SearchSubcommand());
      this.shopSubcommands.add(new SellGuiSubcommand());

      this.adminSubcommands.add(new HelpSubcommand(true));
      this.adminSubcommands.add(new AddPriceModifierSubcommand());
      this.adminSubcommands.add(new CheckShopSubcommand());
      this.adminSubcommands.add(new WorthSubcommand());
      this.adminSubcommands.add(new CheckPriceModifiersSubcommand());
      this.adminSubcommands.add(new ReloadSubcommand());
      this.adminSubcommands.add(new RecentTransactionsSubcommand());
      this.adminSubcommands.add(new RiskSubcommand());
      this.adminSubcommands.add(new SearchSubcommand());
      this.adminSubcommands.add(new ValidateSubcommand());
      this.adminSubcommands.add(new SanitizeSubcommand());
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
      String shopPackId = this.main.getShopManager().resolveShopPackIdByCommand(label);
      if (args.length > 0) {
         BSubCommand earlySubcommand = this.findSubcommand(this.shopSubcommands, args[0]);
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

      BSubCommand subcommand = this.findSubcommand(this.shopSubcommands, args[0]);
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

      if (Settings.searchEnabled && Settings.searchOnUnknownShopCommand) {
         this.main.getShopManager().openSearchResults(player, String.join(" ", args), null, 0, shopPackId, null);
      } else {
         player.sendMessage(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/shop <help|search|favorite|recent>"));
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
         if (PermissionManager.hasPermission(sender, "zaminshop.admin.help")) {
            new HelpSubcommand(true).sendHelp(sender, 1);
            return true;
         }

         this.sendAbout(sender);
         return true;
      }

      BSubCommand subcommand = this.findSubcommand(this.adminSubcommands, args[0]);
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

      sender.sendMessage(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/zaminshop <reload|risk|validate|language>"));
      return true;
   }

   private boolean openShopDirectory(CommandSender sender, String shopPackId) {
      if (!(sender instanceof Player)) {
         sender.sendMessage(Lang.MSG_INGAMEONLY.toMsg());
         return true;
      }

      Player player = (Player)sender;
      if (Settings.disableMainMenu) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_MAIN_MENU_DISABLED.toString());
         return true;
      }

      if (!this.canAccessShopCommand(player)) {
         return true;
      }

      if (PermissionManager.hasPermission(player, "zaminshop.player.shop")) {
         if (shopPackId == null || shopPackId.trim().isEmpty()) {
            this.main.getShopManager().openShopDirectory(player);
         } else {
            this.main.getShopManager().openShopPackMain(player, shopPackId, false, null);
         }
      } else {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_NOACCESS.toString());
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

      if (!Settings.searchEnabled) {
         player.sendMessage(Lang.MSG_SEARCH_DISABLED.toMsg());
         return true;
      }

      if (args.length < 2) {
         player.sendMessage(Lang.MSG_CMD_ZAMINSHOP_SEARCH_USAGE.toMsg());
         return true;
      }

      this.main.getShopManager().openSearchResults(player, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)), null, 0, shopPackId, null);
      return true;
   }

   private boolean openShopForOtherPlayer(CommandSender sender, String[] args) {
      Player target = Bukkit.getPlayer(args[0]);
      if (target == null) {
         sender.sendMessage(Lang.MSG_INVALIDPLAYER.toMsg());
         return true;
      }

      if (!PermissionManager.hasPermission(sender, "zaminshop.admin.open-others")) {
         sender.sendMessage(Lang.MSG_NOACCESS.toMsg());
         return true;
      }

      if (Settings.disableShopsInGamemodes.contains(target.getGameMode())) {
         sender.sendMessage(Lang.MSG_GAMEMODEBANNEDTARGET.toMsg().replace("%player%", target.getName()).replace("%gamemode%", target.getGameMode().toString().toLowerCase(Locale.ROOT)));
         return true;
      }

      if (!Settings.disableSudoWorldPermissionCheck && Settings.disableShopsInWorlds.contains(target.getLocation().getWorld().getName())) {
         sender.sendMessage(Lang.MSG_WORLDBANNEDTARGET.toMsg().replace("%player%", target.getName()).replace("%world%", target.getLocation().getWorld().getName()));
         return true;
      }

      if (args.length == 1) {
         if (Settings.disableMainMenu) {
            sender.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_MAIN_MENU_DISABLED.toString());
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
         player.sendMessage(Lang.MSG_GAMEMODEBANNED.toMsg().replace("%gamemode%", player.getGameMode().toString().toLowerCase(Locale.ROOT)));
         return false;
      }

      if (!PermissionManager.hasPermission(player, "zaminshop.player.bypass.world") && Settings.disableShopsInWorlds.contains(player.getLocation().getWorld().getName())) {
         player.sendMessage(Lang.MSG_WORLDBANNED.toMsg().replace("%world%", player.getLocation().getWorld().getName()));
         return false;
      }

      return true;
   }

   private void sendAbout(CommandSender sender) {
      sender.sendMessage(ChatUtils.fixColors("&aRunning ZaminShop &f" + this.main.getDescription().getVersion()));
      sender.sendMessage(ChatUtils.fixColors("&7created by Zamin"));
      sender.sendMessage(ChatUtils.fixColors("&7Use /shop for shop menus."));
   }

   private void sendNotLoaded(CommandSender sender) {
      sender.sendMessage(this.main.hasStartupFailed() ? Lang.MSG_STARTUPFAILED.toMsg() : Lang.MSG_NOTLOADED.toMsg());
      if (!Settings.hideShopLoadingSupportMessage) {
         sender.sendMessage(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&cIf this was unexpected, check startup errors in the console: &ehttps://github.com/ZaminMC/ZaminShop"));
      }
   }

   private BSubCommand findSubcommand(List<BSubCommand> commands, String alias) {
      String normalized = alias.toLowerCase(Locale.ROOT);
      for(BSubCommand subcommand : commands) {
         if (subcommand.aliases.contains(normalized)) {
            return subcommand;
         }
      }

      return null;
   }

   private boolean isShopLabel(String label) {
      return "shop".equalsIgnoreCase(label) || this.main.getShopManager().isShopPackCommand(label);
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
            this.main.getShopManager().openConfiguredMenu(player, menuId, null);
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
}
