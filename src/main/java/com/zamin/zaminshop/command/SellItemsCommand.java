package com.zamin.zaminshop.command;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.command.sell.SellAllSubcommand;
import com.zamin.zaminshop.command.sell.SellHandSubcommand;
import com.zamin.zaminshop.command.sell.SellHandAllSubcommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.common.support.BCommand;
import com.zamin.zaminshop.common.support.BSubCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class SellItemsCommand extends BCommand implements CommandExecutor {
   public SellItemsCommand(ZaminShopPlugin plugin) {
      super(plugin);
      this.subcommands.add(new SellAllSubcommand());
      this.subcommands.add(new SellHandSubcommand());
      this.subcommands.add(new SellHandAllSubcommand());
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (args.length > 0) {
         for (BSubCommand subcommand : this.subcommands) {
            if (subcommand.aliases.contains(args[0])) {
               subcommand.execute(sender, args);
               return true;
            }
         }
      }

      sender.sendMessage(Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/sell <hand|all>"));
      return true;
   }
}


