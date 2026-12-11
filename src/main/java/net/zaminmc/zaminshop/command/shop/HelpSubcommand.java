package net.zaminmc.zaminshop.command.shop;

import java.util.List;
import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.NumberUtils;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class HelpSubcommand extends ZaminSubCommand {
   private final boolean adminHelp;

   public HelpSubcommand(boolean adminHelp) {
      this.adminHelp = adminHelp;
      this.aliases.add("help");
      this.aliases.add("?");
      this.correctUsage = adminHelp ? "/zaminshop help [page]" : "/shop help [page]";
      this.permission = adminHelp ? "zaminshop.admin.help" : "";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      this.sendHelp(this.sender, this.args.length > 0 && NumberUtils.isPositiveInteger(this.args[0]) ? Integer.parseInt(this.args[0]) : 1);
   }

   public void sendHelp(CommandSender sender, int requestedPage) {
      List<String> entries = this.filterEntries(this.main.getLanguageManager().getStringList(this.adminHelp ? "HELP.ADMIN" : "HELP.PLAYER"));
      int commandsPerPage = this.getCommandsPerPage();
      int maxPage = Math.max(1, (int)Math.ceil((double)entries.size() / (double)commandsPerPage));
      int page = Math.max(1, Math.min(requestedPage, maxPage));
      for(String line : this.main.getLanguageManager().getStringList("HELP.HEADER")) {
         sender.sendMessage(this.format(line, page, maxPage));
      }

      int start = (page - 1) * commandsPerPage;
      int end = Math.min(entries.size(), start + commandsPerPage);
      for(int index = start; index < end; ++index) {
         sender.sendMessage(this.formatEntry(entries.get(index)));
      }

      this.sendNavigation(sender, page, maxPage);
      for(String line : this.main.getLanguageManager().getStringList("HELP.FOOTER")) {
         sender.sendMessage(this.format(line, page, maxPage));
      }
   }

   private int getCommandsPerPage() {
      String value = Lang.HELP_COMMANDS_PER_PAGE.toString();
      if (!NumberUtils.isPositiveInteger(value)) {
         return 5;
      }

      return Math.max(1, Integer.parseInt(value));
   }

   private String formatEntry(String entry) {
      String[] parts = entry.split("::", 2);
      String command = parts[0].trim();
      String description = parts.length > 1 ? parts[1].trim() : "";
      return ChatUtils.fixColors("&a" + command + (description.isEmpty() ? "" : " &8- &f" + description));
   }

   private String format(String line, int page, int maxPage) {
      return ChatUtils.fixColors(line.replace("%page%", String.valueOf(page)).replace("%max_page%", String.valueOf(maxPage)));
   }

   private void sendNavigation(CommandSender sender, int page, int maxPage) {
      if (maxPage <= 1) {
         return;
      }

      String command = this.adminHelp ? "/zaminshop help " : "/shop help ";
      if (!(sender instanceof Player)) {
         StringBuilder line = new StringBuilder();
         if (page > 1) {
            line.append(Lang.HELP_PREVIOUS_BUTTON.toString()).append(" ").append(command).append(page - 1);
         }

         if (page < maxPage) {
            if (line.length() > 0) {
               line.append(" ");
            }

            line.append(Lang.HELP_NEXT_BUTTON.toString()).append(" ").append(command).append(page + 1);
         }

         sender.sendMessage(ChatUtils.fixColors(line.toString()));
         return;
      }

      TextComponent line = new TextComponent("");
      if (page > 1) {
         TextComponent previous = new TextComponent(ChatUtils.fixColors(Lang.HELP_PREVIOUS_BUTTON.toString()));
         previous.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command + (page - 1)));
         line.addExtra(previous);
      }

      if (page > 1 && page < maxPage) {
         line.addExtra(new TextComponent(" "));
      }

      if (page < maxPage) {
         TextComponent next = new TextComponent(ChatUtils.fixColors(Lang.HELP_NEXT_BUTTON.toString()));
         next.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command + (page + 1)));
         line.addExtra(next);
      }

      ((Player)sender).spigot().sendMessage(line);
   }

   private List<String> filterEntries(List<String> entries) {
      if (!this.adminHelp || entries == null || entries.isEmpty()) {
         return entries;
      }

      java.util.List<String> filtered = new java.util.ArrayList<String>();
      for (String entry : entries) {
         String command = entry == null ? "" : entry.split("::", 2)[0].trim().toLowerCase(java.util.Locale.ROOT);
         if (command.startsWith("/zaminshop ")) {
            String[] parts = command.substring("/zaminshop ".length()).split("\\s+");
            if (parts.length > 0 && Settings.isHardcodedCommandDisabled(parts[0])) {
               continue;
            }
         }
         filtered.add(entry);
      }
      return filtered;
   }
}
