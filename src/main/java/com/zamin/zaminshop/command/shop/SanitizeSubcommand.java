package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.util.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class SanitizeSubcommand extends BSubCommand {
   public SanitizeSubcommand() {
      this.aliases.add("sanitize");
      this.correctUsage = "/zaminshop sanitize <player>";
      this.permission = "zaminshop.admin.sanitize";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      if (this.args.length < 1) {
         this.sendCorrectUsage();
         return;
      }

      Player target = Bukkit.getPlayerExact(this.args[0]);
      if (target == null) {
         this.msg(Lang.MSG_INVALIDPLAYER.toMsg());
         return;
      }

      int removed = this.main.getGuiOwnedItemService() == null ? 0 : this.main.getGuiOwnedItemService().sanitizePlayerInventoryCount(target);
      this.msg(ChatUtils.fixColors(String.valueOf(Lang.PREFIX) + "&7Removed &f" + removed + "&7 leaked GUI item(s) from &f" + target.getName() + "&7."));
   }
}
