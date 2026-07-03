package com.zamin.zaminshop.config.menu;

import com.zamin.zaminshop.config.ConfigurationKeys;
import com.zamin.zaminshop.config.canonical.CanonicalSoundSpec;
import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import com.zamin.zaminshop.gui.menu.ZMenuActionParser;
import com.zamin.zaminshop.gui.menu.model.ZAction;
import com.zamin.zaminshop.gui.menu.model.ZActionType;
import com.zamin.zaminshop.platform.capability.ServerCapabilityDetector;
import com.zamin.zaminshop.platform.item.VersionedItemFeatureSupport;
import com.zamin.zaminshop.platform.sound.SoundResolver;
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
      } else if (item.isString("material")) {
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
      return type;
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
         return new SoundResolver((new com.zamin.zaminshop.platform.capability.ServerCapabilityDetector()).detect());
      } catch (Throwable ignored) {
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
