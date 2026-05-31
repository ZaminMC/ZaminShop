package com.zamin.zaminshop.common.support;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.security.permission.PermissionManager;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public abstract class BSubCommand {
   public ZaminShopPlugin main = ZaminShopPlugin.getInstance();
   public List<String> aliases = new ArrayList<>();
   public CommandSender sender;
   public String[] args;
   public Player player;
   public String correctUsage = "";
   public String permission = "";
   public boolean senderMustBePlayer;

   public void execute(CommandSender sender, String[] args) {
      this.execute(sender, args, true);
   }

   public void execute(CommandSender sender, String[] args, boolean removeCommandAlias) {
      this.sender = sender;
      this.player = sender instanceof Player ? (Player)sender : null;
      this.args = removeCommandAlias ? this.withoutCommandAlias(args) : args;

      if (this.permission != null && !this.permission.isEmpty() && !PermissionManager.hasPermission(sender, this.permission)) {
         this.msg(Lang.MSG_NOACCESS.toMsg());
         return;
      }

      if (this.senderMustBePlayer && !this.isPlayer()) {
         this.msg(Lang.MSG_INGAMEONLY.toMsg());
         return;
      }

      this.execute();
   }

   public abstract void execute();

   public void msg(String message) {
      this.sender.sendMessage(message);
   }

   public void msgOther(CommandSender sender, String message) {
      sender.sendMessage(message);
   }

   public void sendCorrectUsage() {
      String usageMessage = Lang.MSG_USAGE_SUBCOMMAND.toMsg();
      this.msg(usageMessage.replace("%usage%", this.correctUsage));
   }

   public boolean isPlayer() {
      return this.player != null;
   }

   public String buildStringFromArgs(int startIndex, int endIndex) {
      if (endIndex < 0) {
         endIndex = 0;
      }

      String joinedArgs;
      if (this.args.length > startIndex + 1) {
         StringBuilder builder = new StringBuilder(this.args[startIndex]);

         for(int index = startIndex + 1; index < endIndex + 1; ++index) {
            builder.append(" ").append(this.args[index]);
         }

         joinedArgs = builder.toString();
      } else {
         joinedArgs = this.args[startIndex];
      }

      return joinedArgs;
   }

   public String str(Object value) {
      return String.valueOf(value);
   }

   public String getSenderName() {
      if (this.isPlayer()) {
         return this.player.getName();
      }

      return Lang.LANG_CONSOLE.toString();
   }

   public boolean assertCommandSenderHasPermission(String permission) {
      return this.isPlayer() ? PermissionManager.hasPermission(this.player, permission) : PermissionManager.hasPermission(this.sender, permission);
   }

   private String[] withoutCommandAlias(String[] originalArgs) {
      LinkedList<String> commandArgs = new LinkedList<>(Arrays.asList(originalArgs));
      if (!commandArgs.isEmpty()) {
         commandArgs.removeFirst();
      }
      return commandArgs.toArray(new String[0]);
   }
}


