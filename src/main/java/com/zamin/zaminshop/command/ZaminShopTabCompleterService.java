package com.zamin.zaminshop.command;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.security.permission.PermissionManager;
import com.zamin.zaminshop.service.language.Language;
import com.zamin.zaminshop.service.risk.RiskFinding;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public class ZaminShopTabCompleterService implements TabCompleter {
   private final ZaminShopPlugin main;

   public ZaminShopTabCompleterService(ZaminShopPlugin main) {
      this.main = main;
   }

   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      if (args.length == 0) {
         return Collections.emptyList();
      }

      return "shop".equalsIgnoreCase(alias) || this.main.getShopManager().isShopPackCommand(alias) ? this.completeShop(sender, args) : this.completeAdmin(sender, args);
   }

   private List<String> completeShop(CommandSender sender, String[] args) {
      if (args.length == 1) {
         List<String> values = new ArrayList<>(Arrays.asList("help", "search", "fav", "favorite", "favorites", "recent", "history", "transactions", "sell"));
         return this.filter(values, args[0]);
      }

      if ("help".equalsIgnoreCase(args[0]) || "?".equals(args[0])) {
         return this.filter(Arrays.asList("1", "2", "3"), args[args.length - 1]);
      }

      return Collections.emptyList();
   }

   private List<String> completeAdmin(CommandSender sender, String[] args) {
      if (args.length == 1) {
         List<String> values = new ArrayList<>();
         this.addIfPermitted(values, sender, "help", "zaminshop.admin.help");
         this.addIfPermitted(values, sender, "reload", "zaminshop.admin.reload");
         this.addIfPermitted(values, sender, "validate", "zaminshop.admin.validate");
         this.addIfPermitted(values, sender, "risk", "zaminshop.admin.risk");
         this.addIfPermitted(values, sender, "sanitize", "zaminshop.admin.sanitize");
         this.addIfPermitted(values, sender, "language", "zaminshop.admin.language");
         this.addIfPermitted(values, sender, "lang", "zaminshop.admin.language");
         this.addIfPermitted(values, sender, "worth", "zaminshop.player.worth");
         return this.filter(values, args[0]);
      }

      if ("risk".equalsIgnoreCase(args[0])) {
         if (args.length == 2) {
            return this.filter(Arrays.asList("list", "confirm", "reset"), args[1]);
         }

         if (args.length == 3 && "confirm".equalsIgnoreCase(args[1]) && this.main.getRiskGuardService() != null) {
            List<String> values = new ArrayList<>();
            for(RiskFinding finding : this.main.getRiskGuardService().getFindings()) {
               values.add(finding.getRiskId());
            }

            return this.filter(values, args[2]);
         }
      }

      if ("language".equalsIgnoreCase(args[0]) || "lang".equalsIgnoreCase(args[0])) {
         if (args.length == 2) {
            List<String> values = new ArrayList<>(Arrays.asList("list", "reload"));
            for(Language language : this.main.getLanguageManager().getLanguages()) {
               values.add(language.getCode());
            }

            return this.filter(values, args[1]);
         }
      }

      if ("sanitize".equalsIgnoreCase(args[0]) && args.length == 2) {
         List<String> values = new ArrayList<>();
         org.bukkit.Bukkit.getOnlinePlayers().forEach((player) -> values.add(player.getName()));
         return this.filter(values, args[1]);
      }

      if ("help".equalsIgnoreCase(args[0]) || "?".equals(args[0])) {
         return this.filter(Arrays.asList("1", "2", "3"), args[args.length - 1]);
      }

      return Collections.emptyList();
   }

   private void addIfPermitted(List<String> values, CommandSender sender, String value, String permission) {
      if (PermissionManager.hasPermission(sender, permission)) {
         values.add(value);
      }
   }

   private List<String> filter(List<String> values, String input) {
      String normalized = input == null ? "" : input.toLowerCase(Locale.ROOT);
      List<String> output = new ArrayList<>();
      for(String value : values) {
         if (value != null && value.toLowerCase(Locale.ROOT).startsWith(normalized)) {
            output.add(value);
         }
      }

      Collections.sort(output);
      return output;
   }
}
