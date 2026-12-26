package net.zaminmc.zaminshop.command;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.command.sell.SellAllSubcommand;
import net.zaminmc.zaminshop.command.sell.SellHandSubcommand;
import net.zaminmc.zaminshop.command.sell.SellHandAllSubcommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.common.support.ZaminCommand;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public class SellItemsCommand extends ZaminCommand implements CommandExecutor, TabCompleter {
   public SellItemsCommand(ZaminShopPlugin plugin) {
      super(plugin);
      this.subcommands.add(new SellAllSubcommand());
      this.subcommands.add(new SellHandSubcommand());
      this.subcommands.add(new SellHandAllSubcommand());
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (args.length > 0) {
         String requestedSubcommand = args[0] == null ? "" : args[0].toLowerCase(Locale.ROOT);
         for (ZaminSubCommand subcommand : this.subcommands) {
            for (String alias : subcommand.aliases) {
               if (alias != null && alias.toLowerCase(Locale.ROOT).equals(requestedSubcommand)) {
                  subcommand.execute(sender, args);
                  return true;
               }
            }
         }
      }

      this.main.getNotificationService().send(sender, NotificationKey.INVALID_COMMAND, Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/" + label + " <hand|all>"));
      return true;
   }

   @Override
   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      if (args.length != 1) {
         return Collections.emptyList();
      }

      List<String> values = new ArrayList<String>();
      if (!Settings.sellHandCommandAliases.isEmpty()) {
         values.add(Settings.sellHandCommandAliases.get(0));
      }
      if (!Settings.sellHandAllCommandAliases.isEmpty()) {
         values.add(Settings.sellHandAllCommandAliases.get(0));
      }
      if (!Settings.sellAllCommandAliases.isEmpty()) {
         values.add(Settings.sellAllCommandAliases.get(0));
      }

      String normalized = args[0] == null ? "" : args[0].toLowerCase(Locale.ROOT);
      List<String> matches = new ArrayList<String>();
      for (String value : values) {
         if (value != null && value.toLowerCase(Locale.ROOT).startsWith(normalized)) {
            matches.add(value);
         }
      }
      Collections.sort(matches);
      return matches;
   }
}

