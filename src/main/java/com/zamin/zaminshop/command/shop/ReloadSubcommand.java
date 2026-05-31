package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.common.support.BSubCommand;
import org.bukkit.command.CommandSender;

public class ReloadSubcommand extends BSubCommand {
   public ReloadSubcommand() {
      this.aliases.add("reload");
      this.correctUsage = "/zaminshop reload";
      this.permission = "zaminshop.admin.reload";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      int activeTransactions = this.main.getTransactionService().getLockService().getActiveLockCount();
      if (activeTransactions > 0) {
         this.sender.sendMessage(String.valueOf(Lang.PREFIX) + "Reload denied while " + activeTransactions + " transaction(s) are active.");
         return;
      }

      boolean reloaded = this.main.reloadPluginState();
      if (reloaded) {
         this.main.getShopManager().closeAllGuis();
      }

      CommandSender sender = this.sender;
      String prefix = String.valueOf(Lang.PREFIX);
      sender.sendMessage(prefix + (reloaded ? Lang.MSG_RELOADED.toString() : Lang.MSG_RELOADFAILED.toString()));
   }
}


