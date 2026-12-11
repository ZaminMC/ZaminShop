package net.zaminmc.zaminshop.config.menu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.ConfigurationSection;

final class MenuValidationSupport {
   static final Set<String> DYNAMIC_LIST_PROVIDER_TYPES = setOf("FAVORITE_ITEM", "RECENT_ITEM", "SEARCH_ITEM");
   static final Set<String> PAGINATION_FAMILY_KEYS = setOf("shop-item-slots", "favorite-item-slots", "recent-item-slots", "search-item-slots");
   static final Set<String> ROOT_KEYS = setOf("enabled", "shop-name", "menu-title", "open-command", "open-commands", "open-sub-command", "register-command", "size", "rows", "update-interval", "refresh", "open-requirement", "open-actions", "close-actions", "pagination", "currencies", "amount-selector", "bulk-buy", "bulk-sell", "purchase-confirmation", "items");
   static final Set<String> ITEM_KEYS = setOf("type", "material", "amount", "quantity", "value", "buy-price", "sell-price", "currency-provider", "dynamic-amount", "slot", "slots", "display-name", "display-page", "only-show-on-page", "lore", "below-lore", "priority", "update", "view-requirement", "click-requirement", "left-click-requirement", "right-click-requirement", "shift-left-click-requirement", "shift-right-click-requirement", "middle-click-requirement", "glow", "item-flags", "flags", "show-when-empty", "show-when-unavailable", "shift-click-jump", "damage", "default", "modes", "current", "shop", "category", "setting-key", "permission", "permissions", "required-permissions", "permission-denied-lore", "custom-model-data", "model", "model-data-component", "item-model", "tooltip-style", "name", "owner", "skin", "skull-owner", "head-owner", "enchantments", "color", "rgb", "patterns", "banner-meta", "base-color", "potion", "potion-effects", "firework-effects", "firework-power", "trim-material", "trim-pattern", "instrument", "mob", "mob-type", "hide-tooltip", "enchantment-glint-override", "nbt", "nbt-strings", "nbt-integers", "nbt-doubles", "nbt-booleans", "nbt-lists", "nbt-compounds", "amount-action", "amount-value", "input-mode", "left-click-actions", "right-click-actions", "shift-left-click-actions", "shift-right-click-actions", "middle-click-actions", "click-actions");
   static final Set<String> ITEM_TYPES = setOf("CUSTOM", "SHOP_ITEM", "SHOP_CATEGORY", "FAVORITE_ITEM", "RECENT_ITEM", "SEARCH_ITEM", "SELL_SLOT", "SELL_ITEM", "SELL_SUMMARY", "PREVIOUS_PAGE", "NEXT_PAGE", "BACK", "SORT_CYCLE", "CONFIRM", "PLAYER_SETTING", "SEARCH", "AMOUNT_CONTROL", "AMOUNT_INPUT", "AMOUNT_CONFIRM", "AMOUNT_CANCEL", "AMOUNT_SELL_ALL", "OPEN_BULK_BUY", "OPEN_BULK_SELL", "RETURN_FROM_BULK");
   static final Set<String> CLICK_KEYS = setOf("left-click-actions", "right-click-actions", "shift-left-click-actions", "shift-right-click-actions", "middle-click-actions", "click-actions");
   static final List<String> PAGE_STATES = Arrays.asList("single-page", "first-page", "middle-page", "last-page");

   private MenuValidationSupport() {
   }

   static String unknownKeyMessage(String key, Set<String> validKeys) {
      String normalizedKey = normalizeKey(key);
      String suggestion = nearestKey(normalizedKey, validKeys);
      return suggestion == null ? "unknown key '" + key + "'." : "unknown key '" + key + "'. Did you mean '" + suggestion + "'?";
   }

   static String normalizeKey(String key) {
      return key == null ? "" : key.toLowerCase(Locale.ROOT).replace('_', '-');
   }

   static String nearestKey(String key, Set<String> validKeys) {
      String best = null;
      int bestDistance = Integer.MAX_VALUE;
      for(String candidate : validKeys) {
         int distance = StringUtils.getLevenshteinDistance(key, candidate);
         if (distance < bestDistance) {
            bestDistance = distance;
            best = candidate;
         }
      }

      return bestDistance <= 4 ? best : null;
   }

   static Set<String> setOf(String... values) {
      return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(values)));
   }

   static List<String> readStringList(ConfigurationSection section, String key) {
      if (section == null || key == null) {
         return Collections.emptyList();
      }

      String resolvedKey = net.zaminmc.zaminshop.config.ConfigurationKeys.find(section, key);
      if (section.isList(resolvedKey)) {
         return new ArrayList<>(section.getStringList(resolvedKey));
      }

      if (section.isString(resolvedKey)) {
         return Collections.singletonList(section.getString(resolvedKey));
      }

      return Collections.emptyList();
   }

   static List<String> readOpenCommands(ConfigurationSection section) {
      if (section == null) {
         return Collections.emptyList();
      }

      if (net.zaminmc.zaminshop.config.ConfigurationKeys.isString(section, "open-command")) {
         return Collections.singletonList(net.zaminmc.zaminshop.config.ConfigurationKeys.getString(section, "open-command"));
      }
      if (net.zaminmc.zaminshop.config.ConfigurationKeys.isList(section, "open-commands")) {
         return new ArrayList<>(net.zaminmc.zaminshop.config.ConfigurationKeys.getStringList(section, "open-commands"));
      }
      return Collections.emptyList();
   }

   static boolean hasOpenCommandConflict(ConfigurationSection section) {
      return section != null
         && net.zaminmc.zaminshop.config.ConfigurationKeys.isString(section, "open-command")
         && net.zaminmc.zaminshop.config.ConfigurationKeys.isSet(section, "open-commands");
   }

   static String normalizeCommand(String value) {
      return value == null ? "" : value.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   static boolean isPositiveInteger(String value) {
      if (value == null) {
         return false;
      }

      String trimmed = value.trim();
      if (trimmed.isEmpty()) {
         return false;
      }

      for(int index = 0; index < trimmed.length(); ++index) {
         if (!Character.isDigit(trimmed.charAt(index))) {
            return false;
         }
      }

      try {
         return Integer.parseInt(trimmed) >= 1;
      } catch (NumberFormatException ignored) {
         return false;
      }
   }

   static void validatePlaceholderSyntax(String filePath, String path, List<String> values, MenuValidationReport report, boolean fatal) {
      if (values == null) {
         return;
      }

      for(String value : values) {
         validatePlaceholderSyntax(filePath, path, value, report, fatal);
      }
   }

   static void validatePlaceholderSyntax(String filePath, String path, String value, MenuValidationReport report, boolean fatal) {
      if (value == null || value.isEmpty()) {
         return;
      }

      if (hasUnbalancedDelimiter(value, '%')) {
         addPlaceholderDiagnostic(filePath, path, "malformed placeholder syntax in '" + value + "'. Unbalanced '%' markers detected.", report, fatal);
      }

      if (hasUnbalancedBraces(value)) {
         addPlaceholderDiagnostic(filePath, path, "malformed placeholder syntax in '" + value + "'. Unbalanced '{' or '}' detected.", report, fatal);
      }
   }

   static void validatePaginationSlots(String filePath, String path, List<?> tokens, int menuSize, MenuValidationReport report) {
      Set<Integer> seen = new java.util.HashSet<>();
      for(Object token : tokens) {
         if (token instanceof Number) {
            validatePaginationSlot(filePath, path, ((Number)token).longValue(), menuSize, seen, report);
            continue;
         }

         String value = token == null ? "" : String.valueOf(token).trim();
         if (value.isEmpty()) {
            report.addError(filePath, path, "empty slot token is not allowed.");
            continue;
         }

         int separator = value.indexOf('-');
         if (separator < 0) {
            Long slot = parseBoundedLong(value);
            if (slot == null) {
               report.addError(filePath, path, "invalid slot token '" + value + "'.");
            } else {
               validatePaginationSlot(filePath, path, slot.longValue(), menuSize, seen, report);
            }
            continue;
         }

         if (separator == 0 || separator == value.length() - 1 || value.indexOf('-', separator + 1) >= 0) {
            report.addError(filePath, path, "invalid slot range '" + value + "'.");
            continue;
         }

         Long start = parseBoundedLong(value.substring(0, separator).trim());
         Long end = parseBoundedLong(value.substring(separator + 1).trim());
         if (start == null || end == null) {
            report.addError(filePath, path, "invalid slot range '" + value + "'.");
            continue;
         }

         if (start.longValue() < 0L || end.longValue() < 0L || start.longValue() >= menuSize || end.longValue() >= menuSize) {
            report.addError(filePath, path, "slot range '" + value + "' is outside menu size " + menuSize + ".");
            continue;
         }

         int first = start.intValue();
         int last = end.intValue();
         int step = first <= last ? 1 : -1;
         for(int slot = first; slot != last + step; slot += step) {
            addPaginationSlot(filePath, path, slot, seen, report);
         }
      }
   }

   private static void validatePaginationSlot(String filePath, String path, long slot, int menuSize, Set<Integer> seen, MenuValidationReport report) {
      if (slot < 0L || slot >= menuSize) {
         report.addError(filePath, path, "slot " + slot + " is outside menu size " + menuSize + ".");
         return;
      }

      addPaginationSlot(filePath, path, (int)slot, seen, report);
   }

   private static void addPaginationSlot(String filePath, String path, int slot, Set<Integer> seen, MenuValidationReport report) {
      if (!seen.add(slot)) {
         report.addWarning(filePath, path, "duplicate slot " + slot + " will be ignored.");
      }
   }

   private static Long parseBoundedLong(String value) {
      if (value == null || value.isEmpty()) {
         return null;
      }

      for(int index = 0; index < value.length(); ++index) {
         if (!Character.isDigit(value.charAt(index))) {
            return null;
         }
      }

      try {
         return Long.valueOf(value);
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static void addPlaceholderDiagnostic(String filePath, String path, String message, MenuValidationReport report, boolean fatal) {
      if (fatal) {
         report.addError(filePath, path, message);
      } else {
         report.addWarning(filePath, path, message);
      }
   }

   private static boolean hasUnbalancedDelimiter(String value, char delimiter) {
      int count = 0;
      for(int i = 0; i < value.length(); ++i) {
         if (value.charAt(i) == delimiter) {
            ++count;
         }
      }

      return count % 2 != 0;
   }

   private static boolean hasUnbalancedBraces(String value) {
      int depth = 0;
      for(int i = 0; i < value.length(); ++i) {
         char current = value.charAt(i);
         if (current == '{') {
            ++depth;
         } else if (current == '}') {
            --depth;
            if (depth < 0) {
               return true;
            }
         }
      }

      return depth != 0;
   }
}
