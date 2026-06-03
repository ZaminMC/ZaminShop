package com.zamin.zaminshop.config.menu;

import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import com.zamin.zaminshop.gui.menu.ZMenuActionParser;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.item.MaterialDirectiveParser;
import com.zamin.zaminshop.platform.item.MaterialNameResolver;
import com.zamin.zaminshop.platform.item.VersionedItemFeatureSupport;
import com.zamin.zaminshop.platform.sound.SoundResolver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

public class MenuSchemaValidator {
   private static final Set<String> DYNAMIC_LIST_PROVIDER_TYPES = setOf("FAVORITE_ITEM", "RECENT_ITEM", "SEARCH_ITEM");
   private static final Set<String> PAGINATION_FAMILY_KEYS = setOf("shop-item-slots", "favorite-item-slots", "recent-item-slots", "search-item-slots");
   private static final Set<String> ROOT_KEYS = setOf("menu_title", "open_command", "register_command", "size", "rows", "update_interval", "refresh", "open_requirement", "open_actions", "close_actions", "pagination", "items");
   private static final Set<String> ITEM_KEYS = setOf("type", "material", "amount", "quantity", "value", "dynamic_amount", "dynamic-amount", "slot", "slots", "display_name", "display-name", "display_page", "display-page", "only-show-on-page", "only_show_on_page", "lore", "priority", "update", "view_requirement", "view-requirement", "click_requirement", "click-requirement", "left_click_requirement", "left-click-requirement", "right_click_requirement", "right-click-requirement", "shift_left_click_requirement", "shift-left-click-requirement", "shift_right_click_requirement", "shift-right-click-requirement", "middle_click_requirement", "middle-click-requirement", "glow", "item_flags", "item-flags", "flags", "show-when-empty", "show-when-unavailable", "shift-click-jump", "shift_click_jump", "damage", "data", "default", "modes", "current", "shop", "category", "permission", "permissions", "required-permissions", "required_permissions", "permission-deny-lore", "permission_deny_lore", "no-access-lore", "no_access_lore", "permission-lore", "permission_lore", "custom-model-data", "custom_model_data", "model", "model_data", "model_data_component", "item_model", "tooltip_style", "name", "owner", "skin", "skullOwner", "skullowner", "headOwner", "head-owner", "enchantments", "enchants", "color", "rgb", "patterns", "banner_meta", "base_color", "potion", "potion_effects", "fireworkEffects", "fireworkPower", "trim_material", "trim_pattern", "instrument", "mob", "mobType", "hide_tooltip", "enchantment_glint_override", "nbt", "nbt_strings", "nbt_integers", "nbt_doubles", "nbt_booleans", "nbt_lists", "nbt_compounds", "left_click_actions", "right_click_actions", "shift_left_click_actions", "shift_right_click_actions", "middle_click_actions", "click_actions", "left_click_commands", "right_click_commands", "shift_left_click_commands", "shift_right_click_commands", "middle_click_commands", "click_commands");
   private static final Set<String> ITEM_TYPES = setOf("CUSTOM", "SHOP_ITEM", "SHOP_CATEGORY", "FAVORITE_ITEM", "RECENT_ITEM", "SEARCH_ITEM", "SELL_SLOT", "SELL_ITEM", "SELL_SUMMARY", "PREVIOUS_PAGE", "NEXT_PAGE", "BACK", "SORT_CYCLE");
   private static final Set<String> CLICK_KEYS = setOf("left_click_actions", "right_click_actions", "shift_left_click_actions", "shift_right_click_actions", "middle_click_actions", "click_actions", "left_click_commands", "right_click_commands", "shift_left_click_commands", "shift_right_click_commands", "middle_click_commands", "click_commands");
   private final SoundResolver soundResolver = createSoundResolver();
   private final VersionedItemFeatureSupport itemFeatureSupport = new VersionedItemFeatureSupport((new ServerCapabilityDetector()).detect());

   public MenuValidationReport validate(String filePath, ConfigurationSection root) {
      MenuValidationReport report = new MenuValidationReport();
      if (root == null) {
         report.addError(filePath, "", "menu root is missing.");
         return report;
      }

      this.validateRootKeys(filePath, root, report);
      int size = this.resolveMenuSize(root, filePath, report);
      this.validateOpenCommands(filePath, root, report);
      this.validatePlaceholderSyntax(filePath, "menu_title", root.getString("menu_title"), report, false);
      this.validatePlaceholderSyntax(filePath, "open_actions", root.getStringList("open_actions"), report, false);
      this.validatePlaceholderSyntax(filePath, "close_actions", root.getStringList("close_actions"), report, false);
      Set<String> paginationFamilies = this.validatePagination(filePath, root.getConfigurationSection("pagination"), size, report);
      ConfigurationSection items = root.getConfigurationSection("items");
      if (items == null) {
         report.addWarning(filePath, "items", "items section is missing. The menu will render empty.");
         return report;
      }

      Set<String> dynamicProviders = new LinkedHashSet<>();

      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            report.addError(filePath, "items." + itemId, "item entry must be a YAML section.");
            continue;
         }

         String resolvedType = this.validateItem(filePath, size, itemId, item, report, paginationFamilies);
         if (DYNAMIC_LIST_PROVIDER_TYPES.contains(resolvedType)) {
            dynamicProviders.add(resolvedType);
         }
      }

      if (dynamicProviders.size() > 1) {
         report.addError(filePath, "items", "Menu " + filePath + " defines multiple dynamic list providers: " + String.join(" and ", dynamicProviders) + ". Only one dynamic provider family is currently supported per menu.");
      }

      return report;
   }

   private void validateRootKeys(String filePath, ConfigurationSection root, MenuValidationReport report) {
      for(String key : root.getKeys(false)) {
         if (!ROOT_KEYS.contains(key)) {
            report.addWarning(filePath, key, unknownKeyMessage(key, ROOT_KEYS));
         }
      }
   }

   private int resolveMenuSize(ConfigurationSection root, String filePath, MenuValidationReport report) {
      int rawSize = root.contains("size") ? root.getInt("size") : root.getInt("rows", 6) * 9;
      if (rawSize < 9 || rawSize > 54 || rawSize % 9 != 0) {
         report.addError(filePath, "size", "menu size must be a multiple of 9 between 9 and 54.");
      }

      return Math.max(9, Math.min(54, rawSize));
   }

   private String validateItem(String filePath, int menuSize, String itemId, ConfigurationSection item, MenuValidationReport report, Set<String> paginationFamilies) {
      String prefix = "items." + itemId;
      for(String key : item.getKeys(false)) {
         if (!ITEM_KEYS.contains(key)) {
            report.addWarning(filePath, prefix + "." + key, unknownKeyMessage(key, ITEM_KEYS));
         }
      }

      String type = item.getString("type", "CUSTOM").toUpperCase(Locale.ROOT);
      if (!ITEM_TYPES.contains(type)) {
         report.addWarning(filePath, prefix + ".type", "invalid item type '" + type + "'. This item will be skipped.");
      }

      if (this.requiresMaterial(type, itemId, item) && !item.isString("material")) {
         report.addWarning(filePath, prefix + ".material", "material is required for item type " + type + ". This item will be skipped.");
      } else if (item.isString("material")) {
         this.validateMaterial(filePath, prefix, item, report);
      }

      if ("SORT_CYCLE".equals(type)) {
         this.validateSortCycleMaterials(filePath, prefix, item, report);
      }

      for(CompatibilityWarning warning : this.itemFeatureSupport.inspect(item, prefix)) {
         report.addWarning(filePath, warning.getPath(), warning.getMessage());
      }

      this.validateSlots(filePath, prefix, item, menuSize, report, type, paginationFamilies);
      this.validateDisplayPage(filePath, prefix, item, report);
      this.validatePageVisibility(filePath, prefix, item, report);
      this.validateClickActions(filePath, prefix, item, report);
      this.validatePlaceholderSyntax(filePath, prefix + ".display-name", item.isString("display-name") ? item.getString("display-name") : item.getString("display_name"), report, false);
      this.validatePlaceholderSyntax(filePath, prefix + ".lore", item.getStringList("lore"), report, false);
      return type;
   }

   private Set<String> validatePagination(String filePath, ConfigurationSection pagination, int menuSize, MenuValidationReport report) {
      Set<String> families = new LinkedHashSet<>();
      if (pagination == null) {
         return families;
      }

      for(String key : pagination.getKeys(false)) {
         String normalized = key.toLowerCase(Locale.ROOT);
         families.add(normalized);
         if (!PAGINATION_FAMILY_KEYS.contains(normalized)) {
            report.addWarning(filePath, "pagination." + key, "unknown pagination family '" + key + "'. Supported families are " + String.join(", ", PAGINATION_FAMILY_KEYS) + ".");
         }

         if (pagination.isList(key)) {
            this.validatePaginationSlots(filePath, "pagination." + key, pagination.getList(key, Collections.emptyList()), menuSize, report);
            continue;
         }

         ConfigurationSection familySection = pagination.getConfigurationSection(key);
         if (familySection == null) {
            report.addWarning(filePath, "pagination." + key, "pagination entry must be a slot list or a section with single-page/first-page/middle-page/last-page.");
            continue;
         }

         boolean foundPageState = false;
         for(String pageKey : Arrays.asList("single-page", "first-page", "middle-page", "last-page")) {
            if (familySection.isList(pageKey)) {
               foundPageState = true;
               this.validatePaginationSlots(filePath, "pagination." + key + "." + pageKey, familySection.getList(pageKey, Collections.emptyList()), menuSize, report);
            }
         }

         if (!foundPageState) {
            report.addWarning(filePath, "pagination." + key, "pagination section must define at least one of single-page, first-page, middle-page, or last-page.");
         }

         for(String childKey : familySection.getKeys(false)) {
            if (!Arrays.asList("single-page", "first-page", "middle-page", "last-page").contains(childKey)) {
               report.addWarning(filePath, "pagination." + key + "." + childKey, unknownKeyMessage(childKey, setOf("single-page", "first-page", "middle-page", "last-page")));
            }
         }
      }

      return families;
   }

   private void validateOpenCommands(String filePath, ConfigurationSection root, MenuValidationReport report) {
      List<String> commands = this.readStringList(root, "open_command");
      if (root.getBoolean("register_command", false) && commands.isEmpty()) {
         report.addWarning(filePath, "register_command", "register_command has no effect without at least one open_command value.");
      }

      Set<String> seenCommands = new LinkedHashSet<>();
      for(String command : commands) {
         String normalized = normalizeCommand(command);
         if (normalized.isEmpty()) {
            report.addWarning(filePath, "open_command", "open_command entries must not be empty.");
            continue;
         }

         if (!seenCommands.add(normalized)) {
            report.addWarning(filePath, "open_command", "duplicate open_command '" + normalized + "' will be ignored.");
         }

         if (root.getBoolean("register_command", false) && normalized.contains(" ")) {
            report.addWarning(filePath, "open_command", "register_command menus should use single root command labels. '" + normalized + "' contains spaces and cannot be registered directly.");
         }
      }
   }

   private boolean requiresMaterial(String type, String itemId, ConfigurationSection item) {
      if ("RECENT_ITEM".equals(type) || "FAVORITE_ITEM".equals(type) || "SEARCH_ITEM".equals(type) || "SELL_SLOT".equals(type) || "SORT_CYCLE".equals(type)) {
         return false;
      }

      return !"SHOP_ITEM".equals(type) || !("selected-item".equalsIgnoreCase(itemId) || item.isConfigurationSection("item"));
   }

   private void validateMaterial(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      String material = item.getString("material");
      try {
         if (this.isDynamicMaterial(material)) {
            String validationMessage = MaterialDirectiveParser.validationMessage(material);
            if (validationMessage != null) {
               report.addWarning(filePath, prefix + ".material", validationMessage + " This item will be skipped.");
            }
            return;
         }

         if (Bukkit.getServer() == null) {
            if (!this.isResolvableWithoutServer(material)) {
               report.addWarning(filePath, prefix + ".material", "Unknown material '" + material + "'. This item will be skipped.");
            }
            return;
         }

         MaterialNameResolver.resolve(material, item.getString("data", item.getString("damage")));
      } catch (RuntimeException exception) {
         report.addWarning(filePath, prefix + ".material", exception.getMessage() + " This item will be skipped.");
      }
   }

   private void validateSortCycleMaterials(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      ConfigurationSection current = item.getConfigurationSection("current");
      if (current == null) {
         return;
      }

      for(String mode : current.getKeys(false)) {
         ConfigurationSection modeSection = current.getConfigurationSection(mode);
         if (modeSection != null && modeSection.isString("material")) {
            this.validateMaterial(filePath, prefix + ".current." + mode, modeSection, report);
         }
      }
   }

   private void validateSlots(String filePath, String prefix, ConfigurationSection item, int menuSize, MenuValidationReport report, String type, Set<String> paginationFamilies) {
      boolean hasSlot = item.contains("slot");
      boolean hasSlots = item.contains("slots");
      boolean suppliedByPagination = this.paginationSuppliesSlots(type, paginationFamilies);
      if (!hasSlot && !hasSlots) {
         if (!suppliedByPagination) {
            report.addWarning(filePath, prefix + ".slot", "slot or slots must be provided. This item will be skipped.");
         }
         return;
      }

      List<String> rawTokens = new ArrayList<>();
      if (item.isInt("slot")) {
         rawTokens.add(String.valueOf(item.getInt("slot")));
      } else if (item.isString("slot")) {
         rawTokens.add(item.getString("slot"));
      }

         if (hasSlots) {
         if (!item.isList("slots")) {
            report.addWarning(filePath, prefix + ".slots", "slots must be a list. This item will be skipped.");
         } else {
            for(Object token : item.getList("slots", Collections.emptyList())) {
               rawTokens.add(String.valueOf(token));
            }
         }
      }

      for(String token : rawTokens) {
         if (token == null) {
            continue;
         }

         String trimmed = token.trim();
         if (trimmed.isEmpty()) {
            continue;
         }

         if (trimmed.contains("-")) {
            String[] parts = trimmed.split("-", 2);
            if (parts.length != 2 || !StringUtils.isNumeric(parts[0].trim()) || !StringUtils.isNumeric(parts[1].trim())) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot range '" + trimmed + "'. This item will be skipped.");
               continue;
            }

            int start = Integer.parseInt(parts[0].trim());
            int end = Integer.parseInt(parts[1].trim());
            if (start < 0 || end < 0 || start >= menuSize || end >= menuSize) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot range '" + trimmed + "'. Menu size is " + menuSize + " slots. This item will be skipped.");
            }
         } else if (!StringUtils.isNumeric(trimmed)) {
            report.addWarning(filePath, prefix + ".slot", "invalid slot value '" + trimmed + "'. This item will be skipped.");
         } else {
            int slot = Integer.parseInt(trimmed);
            if (slot < 0 || slot >= menuSize) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot '" + slot + "'. Menu size is " + menuSize + " slots. This item will be skipped.");
            }
         }
      }
   }

   private void validatePaginationSlots(String filePath, String path, List<?> tokens, int menuSize, MenuValidationReport report) {
      Set<Integer> seen = new HashSet<>();
      for(Object token : tokens) {
         for(Integer slot : com.zamin.zaminshop.gui.menu.ZMenuLoader.parseSlotTokens(Collections.singletonList(token))) {
            if (slot < 0 || slot >= menuSize) {
               report.addError(filePath, path, "slot " + slot + " is outside menu size " + menuSize + ".");
            }
            if (!seen.add(slot)) {
               report.addError(filePath, path, "duplicate slot " + slot + " is not allowed.");
            }
         }
      }
   }

   private void validateDisplayPage(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      String key = item.contains("display-page") ? "display-page" : item.contains("display_page") ? "display_page" : null;
      if (key == null) {
         return;
      }

      Object value = item.get(key);
      if (!(value instanceof Number)) {
         report.addWarning(filePath, prefix + "." + key, key + " must be a positive number. This option will be ignored.");
         return;
      }

      if (((Number)value).intValue() < 1) {
         report.addWarning(filePath, prefix + "." + key, key + " must be at least 1. This option will be ignored.");
      }
   }

   private void validatePageVisibility(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      String key = item.contains("only-show-on-page") ? "only-show-on-page" : item.contains("only_show_on_page") ? "only_show_on_page" : null;
      if (key == null) {
         return;
      }

      Object rawValue = item.get(key);
      if (rawValue instanceof Number) {
         if (((Number)rawValue).intValue() < 1) {
            report.addWarning(filePath, prefix + "." + key, key + " must be a positive page number or range. This option will be ignored.");
         }
         return;
      }

      if (rawValue instanceof java.util.List<?>) {
         for(Object entry : (java.util.List<?>)rawValue) {
            if (!this.isValidPageVisibilityToken(entry)) {
               report.addWarning(filePath, prefix + "." + key, key + " contains invalid page token '" + entry + "'. Use values like 1, 1-3, or a list of them.");
            }
         }
         return;
      }

      if (!this.isValidPageVisibilityToken(rawValue)) {
         report.addWarning(filePath, prefix + "." + key, key + " must be a positive page number, a range like 1-3, or a list of them.");
      }
   }

   private boolean isValidPageVisibilityToken(Object token) {
      if (token instanceof Number) {
         return ((Number)token).intValue() >= 1;
      }

      if (token == null) {
         return false;
      }

      String value = String.valueOf(token).trim();
      if (value.isEmpty()) {
         return false;
      }

      if (value.contains("-")) {
         String[] parts = value.split("-", 2);
         return parts.length == 2 && isPositiveInteger(parts[0]) && isPositiveInteger(parts[1]);
      }

      return isPositiveInteger(value);
   }

   private static boolean isPositiveInteger(String value) {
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

   private List<String> readStringList(ConfigurationSection section, String key) {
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

   private static String normalizeCommand(String value) {
      return value == null ? "" : value.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   private boolean isDynamicListType(String type) {
      return "FAVORITE_ITEM".equals(type) || "RECENT_ITEM".equals(type) || "SEARCH_ITEM".equals(type);
   }

   private boolean paginationSuppliesSlots(String type, Set<String> paginationFamilies) {
      if (paginationFamilies == null || paginationFamilies.isEmpty()) {
         return false;
      }

      if ("SHOP_ITEM".equals(type)) {
         return paginationFamilies.contains("shop-item-slots");
      }

      return this.isDynamicListType(type) && paginationFamilies.contains(this.dynamicPaginationKey(type));
   }

   private String dynamicPaginationKey(String type) {
      if ("RECENT_ITEM".equals(type)) {
         return "recent-item-slots";
      }
      if ("SEARCH_ITEM".equals(type)) {
         return "search-item-slots";
      }
      return "favorite-item-slots";
   }

   private void validateClickActions(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      for(String key : CLICK_KEYS) {
         if (!item.contains(key)) {
            continue;
         }

         if (!item.isList(key)) {
            report.addWarning(filePath, prefix + "." + key, key + " must be a list. This action set will be ignored.");
            continue;
         }

         for(String actionText : item.getStringList(key)) {
            ZAction action = ZMenuActionParser.parse(actionText);
            if (action.getType() == ZActionType.UNKNOWN) {
               report.addWarning(filePath, prefix + "." + key, "unsupported action '" + actionText + "'. This action will be ignored.");
               continue;
            }

            if ((action.getType() == ZActionType.SOUND || action.getType() == ZActionType.RAWSOUND) && !this.validateSoundArgument(action.getArgument())) {
               report.addWarning(filePath, prefix + "." + key, "invalid sound action '" + actionText + "'. This action will be ignored.");
            }

            this.validatePlaceholderSyntax(filePath, prefix + "." + key, actionText, report, false);
         }
      }
   }

   private void validatePlaceholderSyntax(String filePath, String path, List<String> values, MenuValidationReport report, boolean fatal) {
      if (values == null) {
         return;
      }

      for(String value : values) {
         this.validatePlaceholderSyntax(filePath, path, value, report, fatal);
      }
   }

   private void validatePlaceholderSyntax(String filePath, String path, String value, MenuValidationReport report, boolean fatal) {
      if (value == null || value.isEmpty()) {
         return;
      }

      if (this.hasUnbalancedDelimiter(value, '%')) {
         this.addPlaceholderDiagnostic(filePath, path, "malformed placeholder syntax in '" + value + "'. Unbalanced '%' markers detected.", report, fatal);
      }

      if (this.hasUnbalancedBraces(value)) {
         this.addPlaceholderDiagnostic(filePath, path, "malformed placeholder syntax in '" + value + "'. Unbalanced '{' or '}' detected.", report, fatal);
      }
   }

   private void addPlaceholderDiagnostic(String filePath, String path, String message, MenuValidationReport report, boolean fatal) {
      if (fatal) {
         report.addError(filePath, path, message);
      } else {
         report.addWarning(filePath, path, message);
      }
   }

   private boolean hasUnbalancedDelimiter(String value, char delimiter) {
      int count = 0;
      for(int i = 0; i < value.length(); ++i) {
         if (value.charAt(i) == delimiter) {
            ++count;
         }
      }

      return count % 2 != 0;
   }

   private boolean hasUnbalancedBraces(String value) {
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

   private boolean validateSoundArgument(String argument) {
      if (argument == null || argument.trim().isEmpty()) {
         return false;
      }

      String[] parts = argument.trim().split("\\s+");
      return this.soundResolver == null || this.soundResolver.resolve(new CanonicalSoundSpec(parts[0])) != null;
   }

   private static SoundResolver createSoundResolver() {
      try {
         return new SoundResolver((new com.zamin.zaminshop.platform.capability.ServerCapabilityDetector()).detect());
      } catch (Throwable ignored) {
         return null;
      }
   }

   private static String unknownKeyMessage(String key, Set<String> validKeys) {
      String suggestion = nearestKey(key, validKeys);
      return suggestion == null ? "unknown key '" + key + "'." : "unknown key '" + key + "'. Did you mean '" + suggestion + "'?";
   }

   private static String nearestKey(String key, Set<String> validKeys) {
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

   private static Set<String> setOf(String... values) {
      return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(values)));
   }

   private boolean isResolvableWithoutServer(String material) {
      if (material == null || material.trim().isEmpty()) {
         return false;
      }

      String trimmed = material.trim();
      if (this.isDynamicMaterial(trimmed)) {
         return true;
      }

      String normalized = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
      return Material.getMaterial(normalized) != null || MaterialNameResolver.describeLegacyAlias(normalized) != null;
   }

   private boolean isDynamicMaterial(String material) {
      return MaterialDirectiveParser.isStructuredMaterial(material);
   }
}
