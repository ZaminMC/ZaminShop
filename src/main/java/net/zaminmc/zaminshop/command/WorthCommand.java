package net.zaminmc.zaminshop.command;

import net.zaminmc.zaminshop.command.shop.WorthSubcommand;
import java.util.Collections;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public final class WorthCommand implements CommandExecutor, TabCompleter {
   private final WorthSubcommand subcommand = new WorthSubcommand();

   public WorthCommand() {
   }

   @Override
   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (args.length > 0) {
         sender.sendMessage(net.zaminmc.zaminshop.config.Lang.MSG_USAGE_SUBCOMMAND.toMsg().replace("%usage%", "/" + label).replace("%help%", "/zaminshop help"));
         return true;
      }
      this.subcommand.execute(sender, args, false);
      return true;
   }

   @Override
   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      return Collections.emptyList();
   }
}
