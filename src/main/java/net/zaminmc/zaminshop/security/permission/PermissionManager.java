package net.zaminmc.zaminshop.security.permission;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Evaluates canonical ZaminShop permissions and their wildcard hierarchy.
 */
public final class PermissionManager {
   private static final String MODERN_PREFIX = "zaminshop";

   private PermissionManager() {
   }

   /**
    * Checks a player's canonical permission and parent wildcards.
    *
    * @param player player to check
    * @param permission canonical permission node
    * @return whether access is granted
    */
   public static boolean hasPermission(Player player, String permission) {
      return hasWildcardPermission(player, permission) || player.hasPermission(permission);
   }

   /**
    * Checks a sender's canonical permission and parent wildcards.
    *
    * @param sender command sender to check
    * @param permission canonical permission node
    * @return whether access is granted
    */
   public static boolean hasPermission(CommandSender sender, String permission) {
      return hasWildcardPermission(sender, permission) || sender.hasPermission(permission);
   }

   private static boolean hasWildcardPermission(CommandSender sender, String permission) {
      if (permission == null || permission.isEmpty()) {
         return true;
      }

      if (sender.hasPermission(MODERN_PREFIX + ".*")) {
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
}


