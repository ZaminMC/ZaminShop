package net.zaminmc.zaminshop.command;

import java.util.Collections;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

final class ConfigurableRootCommand extends Command {
   private final CommandExecutor executor;
   private final TabCompleter tabCompleter;

   ConfigurableRootCommand(String name, String description, String usage, CommandExecutor executor, TabCompleter tabCompleter) {
      super(name);
      this.executor = executor;
      this.tabCompleter = tabCompleter;
      this.setDescription(description == null ? "" : description);
      this.setUsage(usage == null ? "/" + name : usage);
      this.setAliases(Collections.<String>emptyList());
   }

   @Override
   public boolean execute(CommandSender sender, String commandLabel, String[] args) {
      return this.executor != null && this.executor.onCommand(sender, this, commandLabel, args);
   }

   @Override
   public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
      if (this.tabCompleter == null) {
         return Collections.emptyList();
      }
      List<String> completions = this.tabCompleter.onTabComplete(sender, this, alias, args);
      return completions == null ? Collections.<String>emptyList() : completions;
   }
}
