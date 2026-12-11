package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.ZaminSubCommand;

public class SellGuiSubcommand extends ZaminSubCommand {
   public SellGuiSubcommand() {
      this.aliases.add("sell");
      this.senderMustBePlayer = true;
      this.correctUsage = "/shop sell";
   }

   @Override
   public void execute() {
      this.main.getSellGuiManager().open(this.player);
   }
}
