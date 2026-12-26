package net.zaminmc.zaminshop.util;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderService;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderSurface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;

/**
 * Compatibility facade for placeholder rendering. All real resolution lives in
 * {@link PlaceholderService}; this class only keeps the historic call signature
 * alive for menu rendering paths and defaults to the menu text surface.
 */
public final class PlaceholderUtils {
   private static final Map<String, String> EMPTY_PLACEHOLDERS = Collections.emptyMap();

   private PlaceholderUtils() {
   }

   public static String apply(Player player, String input) {
      return apply(player, input, EMPTY_PLACEHOLDERS);
   }

   public static String apply(Player player, String input, Map<String, String> placeholders) {
      PlaceholderService service = resolveService();
      if (service == null) {
         return input;
      }

      return service.applyTextSurface(player, input, placeholders, PlaceholderSurface.MENU_TEXT);
   }

   public static List<String> apply(Player player, List<String> input, Map<String, String> placeholders) {
      if (input == null || input.isEmpty()) {
         return input;
      }

      PlaceholderService service = resolveService();
      if (service == null) {
         return input;
      }

      List<String> output = new ArrayList<>(input.size());
      for (String line : input) {
         output.add(service.applyTextSurface(player, line, placeholders, PlaceholderSurface.MENU_TEXT));
      }

      return output;
   }

   private static volatile PlaceholderService fallbackService;

   private static PlaceholderService resolveService() {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin == null) {
         // No instance yet (tests, early startup): locals still resolve, internal
         // context and PlaceholderAPI passes stay off.
         PlaceholderService fallback = fallbackService;
         if (fallback == null || fallback.usesPlugin(null)) {
            fallback = new PlaceholderService(null);
            fallbackService = fallback;
         }

         return fallback;
      }

      PlaceholderService service = plugin.getPlaceholderService();
      if (service != null) {
         return service;
      }

      // Tests and very early startup may not have the plugin field wired yet;
      // a cached instance keeps resolution working against the same plugin.
      PlaceholderService fallback = fallbackService;
      if (fallback == null || !fallback.usesPlugin(plugin)) {
         fallback = new PlaceholderService(plugin);
         fallbackService = fallback;
      }

      return fallback;
   }
}
