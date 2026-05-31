package com.zamin.zaminshop.util;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.entity.Player;

public final class PlaceholderUtils {
   private static final Map<String, String> EMPTY_PLACEHOLDERS = Collections.emptyMap();
   private static final Pattern ZAMINSHOP_LANGUAGE_PLACEHOLDER = Pattern.compile("%zaminshop_([A-Za-z0-9_]+)%");
   private static volatile Method placeholderMethod;
   private static volatile boolean placeholderMethodResolved;

   private PlaceholderUtils() {
   }

   public static String apply(Player player, String input) {
      return apply(player, input, EMPTY_PLACEHOLDERS);
   }

   public static String apply(Player player, String input, Map<String, String> placeholders) {
      if (input == null) {
         return null;
      } else {
         String output = replaceBuiltInPlayerPlaceholders(player, input);
         if (placeholders != null && !placeholders.isEmpty()) {
            output = replaceMappedPlaceholders(output, placeholders);
         }

         output = replaceLanguagePlaceholders(output);
         if (placeholders != null && !placeholders.isEmpty()) {
            output = replaceMappedPlaceholders(output, placeholders);
         }

         output = replaceInternalDynamicPlaceholders(player, output);
         output = replaceLanguagePlaceholders(output);
         if (placeholders != null && !placeholders.isEmpty()) {
            output = replaceMappedPlaceholders(output, placeholders);
         }

         output = replaceInternalDynamicPlaceholders(player, output);
         return applyPlaceholderApi(player, output);
      }
   }

   public static List<String> apply(Player player, List<String> input, Map<String, String> placeholders) {
      if (input == null || input.isEmpty()) {
         return input;
      } else {
         List<String> output = new ArrayList<>(input.size());

         for(String line : input) {
            output.add(apply(player, line, placeholders));
         }

         return output;
      }
   }

   private static String replaceBuiltInPlayerPlaceholders(Player player, String input) {
      if (player == null) {
         return input;
      } else {
         return input.replace("%player_name%", player.getName()).replace("%player_displayname%", player.getDisplayName()).replace("%player_uuid%", String.valueOf(player.getUniqueId())).replace("%player_world%", player.getWorld().getName()).replace("%player_world_name%", player.getWorld().getName());
      }
   }

   private static String applyPlaceholderApi(Player player, String input) {
      if (player == null || input == null || input.indexOf(37) == -1 || !PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_PLACEHOLDERAPI)) {
         return input;
      } else {
         Method method = resolvePlaceholderMethod();
         if (method == null) {
            return input;
         } else {
            try {
               Object output = method.invoke((Object)null, player, input);
               return output instanceof String ? (String)output : input;
            } catch (Exception ignored) {
               return input;
            }
         }
      }
   }

   private static String replaceMappedPlaceholders(String input, Map<String, String> placeholders) {
      String output = input;
      for(Map.Entry<String, String> entry : placeholders.entrySet()) {
         String key = entry.getKey();
         if (key != null && !key.isEmpty()) {
            output = output.replace(key, entry.getValue() == null ? "" : entry.getValue());
         }
      }

      return output;
   }

   private static String replaceInternalDynamicPlaceholders(Player player, String input) {
      if (player == null || input == null || input.indexOf("%zaminshop_") == -1) {
         return input;
      }

      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin == null) {
         return input;
      }

      String output = input;
      if (plugin.getFavoriteService() != null) {
         output = output.replace("%zaminshop_favorites%", String.valueOf(plugin.getFavoriteService().getCount(player.getUniqueId())));
      }

      if (plugin.getRecentTransactionService() != null) {
         output = output.replace("%zaminshop_recent_count%", String.valueOf(plugin.getRecentTransactionService().getEntries(player.getUniqueId()).size()));
         output = output.replace("%zaminshop_recent_bought_count%", String.valueOf(plugin.getRecentTransactionService().getBoughtCount(player.getUniqueId())));
         output = output.replace("%zaminshop_recent_sold_count%", String.valueOf(plugin.getRecentTransactionService().getSoldCount(player.getUniqueId())));
      }

      if (plugin.getEconomyManager() != null) {
         try {
            String balance = ChatUtils.formatCurrencyString(plugin.getEconomyManager().getDefaultEconomyProvider(), plugin.getEconomyManager().getDefaultEconomyProvider().getBalance(player));
            output = output.replace("%zaminshop_balance%", balance);
            output = output.replace("%balance%", balance);
         } catch (RuntimeException ignored) {
            output = output.replace("%zaminshop_balance%", "0");
            output = output.replace("%balance%", "0");
         }
      }

      return output.replace("%zaminshop_favorite_limit%", "-");
   }


   private static String replaceLanguagePlaceholders(String input) {
      if (input == null || input.indexOf("%zaminshop_") == -1) {
         return input;
      }

      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin == null || plugin.getLanguageManager() == null) {
         return input;
      }

      Matcher matcher = ZAMINSHOP_LANGUAGE_PLACEHOLDER.matcher(input);
      StringBuffer output = new StringBuffer();
      while(matcher.find()) {
         String key = "zaminshop_" + matcher.group(1).toLowerCase(java.util.Locale.ROOT);
         String value = plugin.getLanguageManager().getIfPresent(key);
         if (value != null) {
            matcher.appendReplacement(output, Matcher.quoteReplacement(value));
         }
      }

      matcher.appendTail(output);
      return output.toString();
   }

   private static Method resolvePlaceholderMethod() {
      if (placeholderMethodResolved) {
         return placeholderMethod;
      } else {
         placeholderMethodResolved = true;

         try {
            Class<?> placeholderApiClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");

            for(Method method : placeholderApiClass.getMethods()) {
               Class<?>[] parameterTypes = method.getParameterTypes();
               if (Modifier.isStatic(method.getModifiers()) && method.getName().equals("setPlaceholders") && parameterTypes.length == 2 && parameterTypes[1] == String.class && parameterTypes[0].isAssignableFrom(Player.class)) {
                  placeholderMethod = method;
                  break;
               }
            }
         } catch (Throwable ignored) {
            placeholderMethod = null;
         }

         return placeholderMethod;
      }
   }
}
