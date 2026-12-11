package net.zaminmc.zaminshop.command;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.language.Language;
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

      return this.main.getShopManager().isShopPackCommand(alias) ? this.completeShop(sender, args) : this.completeAdmin(sender, args);
   }

   private List<String> completeShop(CommandSender sender, String[] args) {
      if (args.length == 1) {
         List<String> values = new ArrayList<>(Arrays.asList("help", "search", "favorites", "recent", "sell"));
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
         this.addIfPermitted(values, sender, "dump", "zaminshop.admin.diagnostics");
         this.addIfPermitted(values, sender, "lookup", "zaminshop.admin.lookup");
         this.addIfPermitted(values, sender, "render", "zaminshop.admin.render");
         if (!Settings.isHardcodedCommandDisabled("blocklink") && this.hasAnyBlockLinkPermission(sender)) {
            values.add("blocklink");
         }
         this.addIfPermitted(values, sender, "language", "zaminshop.admin.language");
         this.addIfPermitted(values, sender, "lang", "zaminshop.admin.language");
         return this.filter(values, args[0]);
      }

      if ("dump".equalsIgnoreCase(args[0])) {
         if (args.length == 2) {
            return this.filter(Arrays.asList("shop", "category"), args[1]);
         }
         if (args.length == 3 && "shop".equalsIgnoreCase(args[1])) {
            return this.filter(new ArrayList<String>(this.main.getShopManager().getShopPacksById().keySet()), args[2]);
         }
         if (args.length == 3 && "category".equalsIgnoreCase(args[1])) {
            return this.filter(new ArrayList<String>(this.main.getShopManager().getShopPacksById().keySet()), args[2]);
         }
         if (args.length == 4 && "category".equalsIgnoreCase(args[1])) {
            return this.filter(this.categoryIds(args[2]), args[3]);
         }
      }

      if ("reload".equalsIgnoreCase(args[0])) {
         if (args.length == 2) {
            return this.filter(Arrays.asList("all", "shop", "category"), args[1]);
         }
         if (args.length == 3 && ("shop".equalsIgnoreCase(args[1]) || "category".equalsIgnoreCase(args[1]))) {
            return this.filter(new ArrayList<String>(this.main.getShopManager().getShopPacksById().keySet()), args[2]);
         }
         if (args.length == 4 && "category".equalsIgnoreCase(args[1])) {
            return this.filter(this.categoryIds(args[2]), args[3]);
         }
      }

      if ("blocklink".equalsIgnoreCase(args[0])) {
         if (args.length == 2) {
            List<String> values = new ArrayList<String>();
            this.addIfPermitted(values, sender, "add", "zaminshop.admin.block-links.add");
            this.addIfPermitted(values, sender, "remove", "zaminshop.admin.block-links.remove");
            this.addIfPermitted(values, sender, "list", "zaminshop.admin.block-links.list");
            this.addIfPermitted(values, sender, "clear", "zaminshop.admin.block-links.clear");
            values.add("cancel");
            return this.filter(values, args[1]);
         }
         if (args.length == 3 && ("add".equalsIgnoreCase(args[1]) || "list".equalsIgnoreCase(args[1]) || "clear".equalsIgnoreCase(args[1]))) {
            return this.filter(new ArrayList<String>(this.main.getShopManager().getShopPacksById().keySet()), args[2]);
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

      if ("help".equalsIgnoreCase(args[0]) || "?".equals(args[0])) {
         return this.filter(Arrays.asList("1", "2", "3"), args[args.length - 1]);
      }

      return Collections.emptyList();
   }

   private void addIfPermitted(List<String> values, CommandSender sender, String value, String permission) {
      if (!Settings.isHardcodedCommandDisabled(value) && PermissionManager.hasPermission(sender, permission)) {
         values.add(value);
      }
   }

   private boolean hasAnyBlockLinkPermission(CommandSender sender) {
      return PermissionManager.hasPermission(sender, "zaminshop.admin.block-links.add")
         || PermissionManager.hasPermission(sender, "zaminshop.admin.block-links.remove")
         || PermissionManager.hasPermission(sender, "zaminshop.admin.block-links.list")
         || PermissionManager.hasPermission(sender, "zaminshop.admin.block-links.clear");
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

   private List<String> categoryIds(String packId) {
      List<String> values = new ArrayList<String>();
      if (packId == null || packId.trim().isEmpty()) {
         return values;
      }

      for (net.zaminmc.zaminshop.feature.shop.Shop shop : this.main.getShopManager().shops) {
         if (shop != null && packId.equalsIgnoreCase(shop.getPackId()) && shop.getLocalId() != null && !shop.getLocalId().trim().isEmpty()) {
            values.add(shop.getLocalId());
         }
      }
      return values;
   }
}
