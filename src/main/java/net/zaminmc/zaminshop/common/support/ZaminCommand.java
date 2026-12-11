package net.zaminmc.zaminshop.common.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;

public class ZaminCommand {
   public ZaminShopPlugin main;
   public List<ZaminSubCommand> subcommands;

   public ZaminCommand(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.subcommands = new ArrayList<>();
   }

   public Optional<ZaminSubCommand> findSubcommand(String alias) {
      Optional<ZaminSubCommand> matchingCommand = Optional.empty();

      for(ZaminSubCommand subcommand : this.subcommands) {
         if (subcommand.aliases.contains(alias)) {
            matchingCommand = Optional.of(subcommand);
         }
      }

      return matchingCommand;
   }
}


