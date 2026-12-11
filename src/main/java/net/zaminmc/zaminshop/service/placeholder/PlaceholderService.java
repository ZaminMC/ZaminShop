package net.zaminmc.zaminshop.service.placeholder;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.PluginUtils;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.entity.Player;

/**
 * Single resolver for ZaminShop placeholders.
 *
 * <p>Resolution order per pass: caller-supplied local placeholders, then
 * internal context placeholders (kebab-case, with or without the
 * {@code zaminshop-} prefix), then language-file placeholders and PlaceholderAPI
 * where the surface allows them. Structural surfaces (materials, action
 * arguments, requirement values) resolve internal placeholders only, so menu
 * behavior never depends on PlaceholderAPI being installed.</p>
 */
public final class PlaceholderService {
   private static final Pattern INTERNAL_PLACEHOLDER = Pattern.compile("%(zaminshop-)?([a-z0-9-]+)%");

   private final ZaminShopPlugin plugin;
   private volatile Method placeholderApiMethod;
   private volatile boolean placeholderApiMethodResolved;

   public PlaceholderService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public boolean usesPlugin(ZaminShopPlugin plugin) {
      return this.plugin == plugin;
   }

   public String apply(Player player, String input, Map<String, String> localPlaceholders, PlaceholderSurface surface) {
      if (input == null) {
         return null;
      }

      if (input.indexOf('%') == -1 && input.indexOf('{') == -1) {
         return input;
      }

      String output = replaceBuiltInPlayerPlaceholders(player, input);
      boolean hasLocalPlaceholders = localPlaceholders != null && !localPlaceholders.isEmpty();

      for (int pass = 0; pass < 2; pass++) {
         if (hasLocalPlaceholders) {
            output = replaceLocalPlaceholders(output, localPlaceholders);
         }

         output = replaceInternalPlaceholders(player, output, surface);
      }

      return output;
   }

   public List<String> apply(Player player, List<String> input, Map<String, String> localPlaceholders, PlaceholderSurface surface) {
      if (input == null || input.isEmpty()) {
         return input;
      }

      for (int index = 0; index < input.size(); index++) {
         input.set(index, this.apply(player, input.get(index), localPlaceholders, surface));
      }

      return input;
   }

   private String replaceBuiltInPlayerPlaceholders(Player player, String input) {
      if (player == null) {
         return input;
      }

      return input.replace("%player_name%", player.getName())
         .replace("%player_displayname%", player.getDisplayName())
         .replace("%player_uuid%", String.valueOf(player.getUniqueId()))
         .replace("%player_world%", player.getWorld().getName())
         .replace("%player_world_name%", player.getWorld().getName());
   }

   private static String replaceLocalPlaceholders(String input, Map<String, String> placeholders) {
      String output = input;
      for (Map.Entry<String, String> entry : placeholders.entrySet()) {
         String key = entry.getKey();
         if (key != null && !key.isEmpty()) {
            output = output.replace(key, entry.getValue() == null ? "" : entry.getValue());
         }
      }

      return output;
   }

   /**
    * Resolves internal kebab-case placeholders against the context service.
    * Underscore forms are intentionally not matched here: internal YAML is
    * kebab-case only, and snake_case after the zaminshop_ prefix belongs to
    * PlaceholderAPI.
    */
   private String replaceInternalPlaceholders(Player player, String input, PlaceholderSurface surface) {
      if (input.indexOf('%') == -1) {
         return input;
      }

      PlaceholderContextService contextService = this.plugin == null ? null : this.plugin.getPlaceholderContextService();
      Matcher matcher = INTERNAL_PLACEHOLDER.matcher(input);
      StringBuffer output = new StringBuffer();
      while (matcher.find()) {
         String replacement = this.resolveInternalKey(player, matcher.group(), matcher.group(2), surface, contextService);
         matcher.appendReplacement(output, Matcher.quoteReplacement(replacement));
      }

      matcher.appendTail(output);
      return output.toString();
   }

   private String resolveInternalKey(Player player, String rawPlaceholder, String kebabKey, PlaceholderSurface surface, PlaceholderContextService contextService) {
      if (contextService != null && contextService.hasValueFor(player, kebabKey)) {
         return contextService.getValue(player, kebabKey);
      }

      if (surface.isLanguageAllowed()) {
         String languageValue = this.resolveLanguageValue(kebabKey);
         if (languageValue != null) {
            return languageValue;
         }
      }

      return rawPlaceholder;
   }

   private String resolveLanguageValue(String kebabKey) {
      if (this.plugin == null || this.plugin.getLanguageManager() == null) {
         return null;
      }

      return this.plugin.getLanguageManager().getIfPresent("menus.placeholders." + kebabKey.replace('-', '_'));
   }

   /**
    * Final pass for text surfaces: forwards unresolved PlaceholderAPI-style keys
    * to PlaceholderAPI. Structural surfaces never reach this method.
    */
   public String applyPlaceholderApi(Player player, String input) {
      if (player == null || input == null || input.indexOf('%') == -1 || !PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_PLACEHOLDERAPI)) {
         return input;
      }

      Method method = this.resolvePlaceholderMethod();
      if (method == null) {
         return input;
      }

      try {
         Object output = method.invoke((Object) null, player, input);
         return output instanceof String ? (String) output : input;
      } catch (Exception ignored) {
         return input;
      }
   }

   private Method resolvePlaceholderMethod() {
      if (this.placeholderApiMethodResolved) {
         return this.placeholderApiMethod;
      }

      this.placeholderApiMethodResolved = true;
      try {
         Class<?> papiClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
         this.placeholderApiMethod = papiClass.getMethod("setPlaceholders", Player.class, String.class);
      } catch (Exception ignored) {
         this.placeholderApiMethod = null;
      }

      return this.placeholderApiMethod;
   }

   /**
    * Convenience for render paths: resolves with the surface policy, then runs
    * the PlaceholderAPI pass only when the surface allows it.
    */
   public String applyTextSurface(Player player, String input, Map<String, String> localPlaceholders, PlaceholderSurface surface) {
      String resolved = this.apply(player, input, localPlaceholders, surface);
      return surface.isPlaceholderApiAllowed() ? this.applyPlaceholderApi(player, resolved) : resolved;
   }
}
