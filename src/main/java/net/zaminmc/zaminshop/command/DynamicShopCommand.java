package net.zaminmc.zaminshop.command;

import java.util.Collections;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

public class DynamicShopCommand extends Command {
   private final ZaminShopCommand executor;
   private final ZaminShopTabCompleterService tabCompleter;

   public DynamicShopCommand(String name, ZaminShopCommand executor, ZaminShopTabCompleterService tabCompleter) {
      super(name);
      this.executor = executor;
      this.tabCompleter = tabCompleter;
      this.setDescription("Open a configured ZaminShop shop pack");
      this.setUsage("/" + name);
      this.setAliases(Collections.emptyList());
   }

   public boolean execute(CommandSender sender, String commandLabel, String[] args) {
      return this.executor.onCommand(sender, this, commandLabel, args);
   }

   public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
      List<String> completions = this.tabCompleter.onTabComplete(sender, this, alias, args);
      return completions == null ? Collections.emptyList() : completions;
   }
}
