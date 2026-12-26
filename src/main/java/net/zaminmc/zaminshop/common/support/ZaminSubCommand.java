package net.zaminmc.zaminshop.common.support;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public abstract class ZaminSubCommand {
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
         this.notice(NotificationKey.NO_PERMISSION, Lang.MSG_NOACCESS.toMsg());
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

   /**
    * Sends a routine command notice through the shared per-player limiter.
    *
    * @param key semantic notification type
    * @param message rendered message text
    */
   public void notice(NotificationKey key, String message) {
      this.main.getNotificationService().send(this.sender, key, message);
   }

   public void msgConfigLines(String key, Object... replacements) {
      this.msgLines(this.main.getLanguageManager().getFlexibleLines(key, replacements));
   }

   public void msgConfig(String key, Object... replacements) {
      this.msg(ChatUtils.fixColors(this.main.getLanguageManager().get(key, replacements)));
   }

   public void msgLines(List<String> lines) {
      if (lines == null) {
         return;
      }

      for(String line : lines) {
         this.msg(ChatUtils.fixColors(line));
      }
   }

   public void sendCommandButtonLine(String text, String buttonText, String buttonHover, String command) {
      String resolvedText = ChatUtils.fixColors(text == null ? "" : text);
      String resolvedButton = ChatUtils.fixColors(buttonText == null ? "" : buttonText);
      String resolvedHover = ChatUtils.fixColors(buttonHover == null ? "" : buttonHover);
      if (!(this.sender instanceof Player)) {
         String consoleLine = resolvedText;
         if (!resolvedButton.isEmpty()) {
            consoleLine = consoleLine + " " + resolvedButton;
         }

         if (command != null && !command.trim().isEmpty()) {
            consoleLine = consoleLine + ChatUtils.fixColors(" &8-> &f" + command);
         }

         this.msg(consoleLine);
         return;
      }

      TextComponent component = new TextComponent(resolvedText);
      if (!resolvedButton.isEmpty()) {
         TextComponent button = new TextComponent(" " + resolvedButton);
         if (command != null && !command.trim().isEmpty()) {
            button.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
         }

         if (!resolvedHover.isEmpty()) {
            button.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ComponentBuilder(resolvedHover).create()));
         }

         component.addExtra(button);
      }

      ((Player)this.sender).spigot().sendMessage(component);
   }

   public void sendCorrectUsage() {
      String usageMessage = Lang.MSG_USAGE_SUBCOMMAND.toMsg();
      String helpCommand = this.correctUsage != null && this.correctUsage.startsWith("/shop") ? "/shop help" : "/zaminshop help";
      this.notice(NotificationKey.INVALID_COMMAND, usageMessage.replace("%usage%", this.correctUsage).replace("%help%", helpCommand));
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


