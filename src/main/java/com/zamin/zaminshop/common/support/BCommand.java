package com.zamin.zaminshop.common.support;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;

public class BCommand {
   public ZaminShopPlugin main;
   public List<BSubCommand> subcommands;

   public BCommand(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.subcommands = new ArrayList<>();
   }

   public Optional<BSubCommand> findSubcommand(String alias) {
      Optional<BSubCommand> matchingCommand = Optional.empty();

      for(BSubCommand subcommand : this.subcommands) {
         if (subcommand.aliases.contains(alias)) {
            matchingCommand = Optional.of(subcommand);
         }
      }

      return matchingCommand;
   }
}


