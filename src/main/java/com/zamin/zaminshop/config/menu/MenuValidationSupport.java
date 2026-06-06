package com.zamin.zaminshop.config.menu;

import com.zamin.zaminshop.gui.menu.ZMenuLoader;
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
   static final Set<String> ROOT_KEYS = setOf("enabled", "shop_name", "menu_title", "open_command", "open_sub_command", "open_sub_commands", "register_command", "size", "rows", "update_interval", "refresh", "open_requirement", "open_actions", "close_actions", "pagination", "items");
   static final Set<String> ITEM_KEYS = setOf("type", "material", "amount", "quantity", "value", "buy-price", "buy_price", "sell-price", "sell_price", "dynamic_amount", "dynamic-amount", "slot", "slots", "display_name", "display-name", "display_page", "display-page", "only-show-on-page", "only_show_on_page", "lore", "priority", "update", "view_requirement", "view-requirement", "click_requirement", "click-requirement", "left_click_requirement", "left-click-requirement", "right_click_requirement", "right-click-requirement", "shift_left_click_requirement", "shift-left-click-requirement", "shift_right_click_requirement", "shift-right-click-requirement", "middle_click_requirement", "middle-click-requirement", "glow", "item_flags", "item-flags", "flags", "show-when-empty", "show-when-unavailable", "shift-click-jump", "shift_click_jump", "damage", "data", "default", "modes", "current", "shop", "category", "setting-key", "setting_key", "config-path", "config_path", "permission", "permissions", "required-permissions", "required_permissions", "permission-deny-lore", "permission_deny_lore", "no-access-lore", "no_access_lore", "permission-lore", "permission_lore", "custom-model-data", "custom_model_data", "model", "model_data", "model_data_component", "item_model", "tooltip_style", "name", "owner", "skin", "skullOwner", "skullowner", "headOwner", "head-owner", "enchantments", "enchants", "color", "rgb", "patterns", "banner_meta", "base_color", "potion", "potion_effects", "fireworkEffects", "fireworkPower", "trim_material", "trim_pattern", "instrument", "mob", "mobType", "hide_tooltip", "enchantment_glint_override", "nbt", "nbt_strings", "nbt_integers", "nbt_doubles", "nbt_booleans", "nbt_lists", "nbt_compounds", "left_click_actions", "right_click_actions", "shift_left_click_actions", "shift_right_click_actions", "middle_click_actions", "click_actions", "left_click_commands", "right_click_commands", "shift_left_click_commands", "shift_right_click_commands", "middle_click_commands", "click_commands");
   static final Set<String> ITEM_TYPES = setOf("CUSTOM", "SHOP_ITEM", "SHOP_CATEGORY", "FAVORITE_ITEM", "RECENT_ITEM", "SEARCH_ITEM", "SELL_SLOT", "SELL_ITEM", "SELL_SUMMARY", "PREVIOUS_PAGE", "NEXT_PAGE", "BACK", "SORT_CYCLE", "CONFIRM", "PLAYER_SETTING", "CONFIG_SETTING");
   static final Set<String> CLICK_KEYS = setOf("left_click_actions", "right_click_actions", "shift_left_click_actions", "shift_right_click_actions", "middle_click_actions", "click_actions", "left_click_commands", "right_click_commands", "shift_left_click_commands", "shift_right_click_commands", "middle_click_commands", "click_commands");
   static final List<String> PAGE_STATES = Arrays.asList("single-page", "first-page", "middle-page", "last-page");

   private MenuValidationSupport() {
   }

   static String unknownKeyMessage(String key, Set<String> validKeys) {
      String suggestion = nearestKey(key, validKeys);
      return suggestion == null ? "unknown key '" + key + "'." : "unknown key '" + key + "'. Did you mean '" + suggestion + "'?";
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

      if (section.isList(key)) {
         return new ArrayList<>(section.getStringList(key));
      }

      if (section.isString(key)) {
         return Collections.singletonList(section.getString(key));
      }

      return Collections.emptyList();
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

      return Integer.parseInt(trimmed) >= 1;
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
         for(Integer slot : ZMenuLoader.parseSlotTokens(Collections.singletonList(token))) {
            if (slot < 0 || slot >= menuSize) {
               report.addError(filePath, path, "slot " + slot + " is outside menu size " + menuSize + ".");
            }
            if (!seen.add(slot)) {
               report.addError(filePath, path, "duplicate slot " + slot + " is not allowed.");
            }
         }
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
