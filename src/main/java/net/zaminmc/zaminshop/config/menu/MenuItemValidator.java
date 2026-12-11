package net.zaminmc.zaminshop.config.menu;

import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.config.canonical.CanonicalSoundSpec;
import net.zaminmc.zaminshop.config.canonical.CompatibilityWarning;
import net.zaminmc.zaminshop.gui.menu.ZMenuActionParser;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector;
import net.zaminmc.zaminshop.platform.item.VersionedItemFeatureSupport;
import net.zaminmc.zaminshop.platform.sound.SoundResolver;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

final class MenuItemValidator {
   private final MaterialDirectiveValidator materialValidator;
   private final PaginationValidator paginationValidator;
   private final SoundResolver soundResolver = createSoundResolver();
   private final VersionedItemFeatureSupport itemFeatureSupport = new VersionedItemFeatureSupport((new ServerCapabilityDetector()).detect());

   MenuItemValidator(MaterialDirectiveValidator materialValidator, PaginationValidator paginationValidator) {
      this.materialValidator = materialValidator;
      this.paginationValidator = paginationValidator;
   }

   String validateItem(String filePath, int menuSize, String itemId, ConfigurationSection item, MenuValidationReport report, Set<String> paginationFamilies) {
      String prefix = "items." + itemId;
      for(String key : item.getKeys(false)) {
         String normalizedKey = MenuValidationSupport.normalizeKey(key);
         if (!MenuValidationSupport.ITEM_KEYS.contains(normalizedKey) && !isProviderPriceKey(normalizedKey)) {
            report.addWarning(filePath, prefix + "." + key, MenuValidationSupport.unknownKeyMessage(key, MenuValidationSupport.ITEM_KEYS));
         }
      }

      String type = normalizeItemType(item.getString("type", "CUSTOM"));
      if (!MenuValidationSupport.ITEM_TYPES.contains(type)) {
         report.addWarning(filePath, prefix + ".type", "invalid item type '" + type + "'. This item will be skipped.");
      }

      if (this.requiresMaterial(type, itemId, item) && !item.isString("material")) {
         report.addWarning(filePath, prefix + ".material", "material is required for item type " + type + ". This item will be skipped.");
      } else if (item.isString("material") && !this.isRuntimeSelectedItemMaterial(type, itemId, item)) {
         this.materialValidator.validateMaterial(filePath, prefix, item, report);
      }

      if ("SORT_CYCLE".equals(type) || "CONFIRM".equals(type) || "PLAYER_SETTING".equals(type)) {
         this.validateSortCycleMaterials(filePath, prefix, item, report);
      }

      for(CompatibilityWarning warning : this.itemFeatureSupport.inspect(item, prefix)) {
         report.addWarning(filePath, warning.getPath(), warning.getMessage());
      }

      this.paginationValidator.validateSlots(filePath, prefix, item, menuSize, report, type, paginationFamilies);
      this.paginationValidator.validateDisplayPage(filePath, prefix, item, report);
      this.paginationValidator.validatePageVisibility(filePath, prefix, item, report);
      this.validatePrices(filePath, prefix, item, report);
      this.validateClickActions(filePath, prefix, item, report);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, prefix + ".display-name", ConfigurationKeys.getString(item, "display-name"), report, false);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, prefix + ".lore", item.getStringList("lore"), report, false);
      this.validateRemovedAmountBehavior(filePath, prefix, item, report);
      this.validateInternalPlaceholderStyle(filePath, prefix, item, report);
      return type;
   }

   private static final Set<String> REMOVED_AMOUNT_TYPES = new java.util.HashSet<>(java.util.Arrays.asList(
      "AMOUNT_CONTROL", "AMOUNT_CONFIRM", "AMOUNT_CANCEL", "AMOUNT_SELL_ALL", "OPEN_BULK_BUY", "OPEN_BULK_SELL", "RETURN_FROM_BULK"
   ));

   /**
    * Amount behavior moved into click actions. Item types and amount-action
    * metadata no longer trigger anything, so report them with the fix instead of
    * letting menus silently lose their buttons.
    */
   private void validateRemovedAmountBehavior(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      String type = normalizeItemType(item.getString("type", ""));
      if (REMOVED_AMOUNT_TYPES.contains(type)) {
         report.addWarning(filePath, prefix + ".type",
            "item type " + type + " no longer triggers amount behavior. Move the behavior into click actions, for example [amount] set 1, [amount_confirm], or [open_bulk_buy]. This item is now a plain static item.");
      }

      for(String key : item.getKeys(false)) {
         String normalizedKey = MenuValidationSupport.normalizeKey(key);
         if ("amount-action".equals(normalizedKey) || "amount-value".equals(normalizedKey)) {
            report.addWarning(filePath, prefix + "." + key,
               "amount-action/amount-value metadata is no longer supported. Replace it with a click action such as [amount] set 1, [amount] add 1, or [amount] remove 10.");
         }
      }
   }

   private static final java.util.regex.Pattern UNDERSCORE_INTERNAL_PLACEHOLDER = java.util.regex.Pattern.compile(
      "%(?:zaminshop_)?(selected_item[a-z_]*|amount_control_max|amount_max|max_buyable|storage_buyable|menu_mode|menu_type|search_count|search_input|shop_id|shop_name|category_id|category_name|item_id|buy_price|sell_price|current_[a-z_]+)%"
   );

   /**
    * Internal ZaminShop placeholders are kebab-case only. Underscore forms were
    * removed, so point owners at the exact spelling that works.
    */
   private void validateInternalPlaceholderStyle(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      this.validateInternalPlaceholderStyle(filePath, prefix, "material", ConfigurationKeys.getString(item, "material"), report);
      this.validateInternalPlaceholderStyle(filePath, prefix, "display-name", ConfigurationKeys.getString(item, "display-name"), report);
      for(String line : item.getStringList("lore")) {
         this.validateInternalPlaceholderStyle(filePath, prefix, "lore", line, report);
      }
      for(java.util.Map.Entry<String, java.util.List<String>> entry : this.readClickActionLists(item).entrySet()) {
         for(String action : entry.getValue()) {
            this.validateInternalPlaceholderStyle(filePath, prefix, "click-actions", action, report);
         }
      }
   }

   private void validateInternalPlaceholderStyle(String filePath, String prefix, String field, String value, MenuValidationReport report) {
      if (value == null || value.isEmpty()) {
         return;
      }

      java.util.regex.Matcher matcher = UNDERSCORE_INTERNAL_PLACEHOLDER.matcher(value);
      while(matcher.find()) {
         report.addWarning(filePath, prefix + "." + field,
            "placeholder %" + matcher.group(1) + "% uses the removed underscore style. Use %" + matcher.group(1).replace('_', '-') + "%; underscore aliases are no longer supported in ZaminShop YAML.");
      }
   }

   private static java.util.Map<String, java.util.List<String>> readClickActionLists(ConfigurationSection item) {
      java.util.Map<String, java.util.List<String>> actionLists = new java.util.LinkedHashMap<>();
      for(String key : new String[] {"click-actions", "click_actions", "left-click-actions", "right-click-actions", "shift-left-click-actions", "shift-right-click-actions", "middle-click-actions"}) {
         String match = ConfigurationKeys.find(item, key);
         if (match != null && item.isList(match)) {
            actionLists.put(match, item.getStringList(match));
         }
      }

      return actionLists;
   }

   private void validatePrices(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      this.validatePrice(filePath, prefix, item, "buy-price", report);
      this.validatePrice(filePath, prefix, item, "sell-price", report);
      for(String configuredKey : item.getKeys(false)) {
         String normalizedKey = MenuValidationSupport.normalizeKey(configuredKey);
         if (isProviderPriceKey(normalizedKey)) {
            this.validatePrice(filePath, prefix, item, configuredKey, report);
         }
      }
   }

   private static boolean isProviderPriceKey(String key) {
      return key != null
         && (key.endsWith("-buy-price") || key.endsWith("-sell-price"))
         && !"buy-price".equals(key)
         && !"sell-price".equals(key);
   }

   private void validatePrice(String filePath, String prefix, ConfigurationSection item, String canonicalKey, MenuValidationReport report) {
      if (!ConfigurationKeys.isSet(item, canonicalKey)) {
         return;
      }

      String key = ConfigurationKeys.find(item, canonicalKey);
      Object rawValue = item.get(key);
      double value;
      if (rawValue instanceof Number) {
         value = ((Number)rawValue).doubleValue();
      } else {
         try {
            value = Double.parseDouble(String.valueOf(rawValue).trim());
         } catch (RuntimeException exception) {
            report.addWarning(filePath, prefix + "." + key, key + " must be a non-negative finite number. This transaction direction will be disabled.");
            return;
         }
      }

      if (!Double.isFinite(value) || value < 0.0D) {
         report.addWarning(filePath, prefix + "." + key, key + " must be a non-negative finite number. This transaction direction will be disabled.");
      }
   }

   private boolean requiresMaterial(String type, String itemId, ConfigurationSection item) {
      if ("RECENT_ITEM".equals(type) || "FAVORITE_ITEM".equals(type) || "SEARCH_ITEM".equals(type) || "SELL_SLOT".equals(type) || "SORT_CYCLE".equals(type) || "CONFIRM".equals(type) || "PLAYER_SETTING".equals(type) || "SEARCH".equals(type) || "AMOUNT_CONTROL".equals(type) || "AMOUNT_INPUT".equals(type)) {
         return false;
      }

      return !"SHOP_ITEM".equals(type) || !"selected-item".equalsIgnoreCase(itemId);
   }

   private boolean isRuntimeSelectedItemMaterial(String type, String itemId, ConfigurationSection item) {
      if (!"selected-item".equalsIgnoreCase(itemId)) {
         return false;
      }

      String material = ConfigurationKeys.getString(item, "material");
      return material != null && (material.contains("%selected-item%") || material.contains("%selected-item-exact%"));
   }

   private void validateSortCycleMaterials(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      ConfigurationSection current = item.getConfigurationSection("current");
      if (current == null) {
         return;
      }

      for(String mode : current.getKeys(false)) {
         ConfigurationSection modeSection = current.getConfigurationSection(mode);
         if (modeSection != null && modeSection.isString("material")) {
            this.materialValidator.validateMaterial(filePath, prefix + ".current." + mode, modeSection, report);
         }
      }
   }

   private void validateClickActions(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      for(String configuredKey : item.getKeys(false)) {
         String key = MenuValidationSupport.normalizeKey(configuredKey);
         if (!MenuValidationSupport.CLICK_KEYS.contains(key)) {
            continue;
         }

         if (!item.isList(configuredKey)) {
            report.addWarning(filePath, prefix + "." + configuredKey, configuredKey + " must be a list. This action set will be ignored.");
            continue;
         }

         for(String actionText : item.getStringList(configuredKey)) {
            ZAction action = ZMenuActionParser.parse(actionText);
            if (action.getType() == ZActionType.UNKNOWN) {
               report.addWarning(filePath, prefix + "." + configuredKey, "unsupported action '" + actionText + "'. This action will be ignored.");
               continue;
            }

            if ((action.getType() == ZActionType.SOUND || action.getType() == ZActionType.RAWSOUND) && !this.validateSoundArgument(action.getArgument())) {
               report.addWarning(filePath, prefix + "." + configuredKey, "invalid sound action '" + actionText + "'. This action will be ignored.");
            }

            MenuValidationSupport.validatePlaceholderSyntax(filePath, prefix + "." + configuredKey, actionText, report, false);
         }
      }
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
         return new SoundResolver((new net.zaminmc.zaminshop.platform.capability.ServerCapabilityDetector()).detect());
      } catch (Throwable ex) {
         // SoundResolver is optional during offline validation; fallback to null if capability detection fails
         if (net.zaminmc.zaminshop.config.Settings.debug) {
            net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
            if (plugin != null) {
               plugin.getLogger().log(java.util.logging.Level.FINE, "Failed to initialize SoundResolver for menu item validator", ex);
            }
         }
         return null;
      }
   }

   private static String normalizeItemType(String type) {
      if (type == null) {
         return "CUSTOM";
      }

      String normalized = type.trim().toUpperCase(Locale.ROOT);
      return "AMOUNT".equals(normalized) ? "AMOUNT_INPUT" : normalized;
   }
}
