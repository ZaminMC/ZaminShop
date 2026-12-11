package net.zaminmc.zaminshop.command.shop;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;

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
