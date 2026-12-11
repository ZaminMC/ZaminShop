package net.zaminmc.zaminshop.util;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;

public final class ConfigLog {
   private ConfigLog() {
   }

   public static void warn(String path, String message) {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null) {
         plugin.warning("Config warning [" + path + "]: " + message);
      }
   }

   public static void warnItemLoad(String path, Exception exception) {
      warn(path, "item not loaded: " + describeException(exception));
   }

   public static void warnMissing(String path, String message) {
      warn(path, message);
   }

   public static void info(String message) {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null) {
         plugin.info(message);
      }
   }

   private static String describeException(Exception exception) {
      if (exception == null) {
         return "unknown error";
      } else if (exception.getMessage() != null && !exception.getMessage().trim().isEmpty()) {
         return exception.getMessage();
      } else {
         return exception.getClass().getSimpleName();
      }
   }
}
