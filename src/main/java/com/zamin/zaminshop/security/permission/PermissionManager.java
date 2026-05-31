package com.zamin.zaminshop.security.permission;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import com.zamin.zaminshop.security.cache.permission.PermissionCache;
import com.zamin.zaminshop.config.Settings;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PermissionManager {
   private static final String MODERN_PREFIX = "zaminshop";
   private static final Map<String, String> MODERN_ALIASES = createModernAliases();

   public static boolean hasPermission(Player player, String permission) {
      if (hasPermissionAlias(player, permission)) {
         return true;
      } else if (hasWildcardPermission(player, permission)) {
         return true;
      } else {
         return Settings.disablePermissionCache ? player.hasPermission(permission) : PermissionCache.hasPermission(player, permission);
      }
   }

   public static boolean hasPermission(CommandSender sender, String permission) {
      return hasPermissionAlias(sender, permission) || hasWildcardPermission(sender, permission) || sender.hasPermission(permission);
   }

   private static boolean hasPermissionAlias(CommandSender sender, String permission) {
      String modernAlias = MODERN_ALIASES.get(permission);
      if (modernAlias != null && sender.hasPermission(modernAlias)) {
         return true;
      }

      for(Map.Entry<String, String> entry : MODERN_ALIASES.entrySet()) {
         if (entry.getValue().equals(permission) && sender.hasPermission(entry.getKey())) {
            return true;
         }
      }
      return false;
   }

   private static boolean hasWildcardPermission(CommandSender sender, String permission) {
      if (permission == null || permission.isEmpty()) {
         return true;
      }

      if (sender.hasPermission(MODERN_PREFIX + ".*")) {
         return true;
      }

      if (permission.startsWith(MODERN_PREFIX + ".admin.") && sender.hasPermission(MODERN_PREFIX + ".admin")) {
         return true;
      }

      int separatorIndex = permission.lastIndexOf('.');
      while(separatorIndex > 0) {
         String wildcard = permission.substring(0, separatorIndex) + ".*";
         if (sender.hasPermission(wildcard)) {
            return true;
         }

         separatorIndex = permission.lastIndexOf('.', separatorIndex - 1);
      }

      return false;
   }

   private static Map<String, String> createModernAliases() {
      Map<String, String> aliases = new HashMap<>();
      aliases.put("zaminshop.shop", "zaminshop.player.shop");
      aliases.put("zaminshop.worth", "zaminshop.player.worth");
      aliases.put("zaminshop.buymore", "zaminshop.player.buy-more");
      aliases.put("zaminshop.sellmore", "zaminshop.player.sell-more");
      aliases.put("zaminshop.bypassgamemode", "zaminshop.player.bypass.gamemode");
      aliases.put("zaminshop.bypassworld", "zaminshop.player.bypass.world");
      aliases.put("zaminshop.others", "zaminshop.admin.open-others");
      aliases.put("zaminshop.reload", "zaminshop.admin.reload");
      aliases.put("zaminshop.validate", "zaminshop.admin.validate");
      aliases.put("zaminshop.admin", "zaminshop.admin.*");
      aliases.put("zaminshop.check", "zaminshop.admin.check");
      aliases.put("zaminshop.language", "zaminshop.admin.language");
      aliases.put("zaminshop.shop.addmodifier", "zaminshop.admin.modifier");
      aliases.put("zaminshop.shop.resetmodifier", "zaminshop.admin.modifier");
      aliases.put("zaminshop.shop.checkmodifiers", "zaminshop.admin.modifier");
      return Collections.unmodifiableMap(aliases);
   }

}


