package com.zamin.zaminshop.config.menu;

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
         if (!MenuValidationSupport.ITEM_KEYS.contains(key)) {
            report.addWarning(filePath, prefix + "." + key, MenuValidationSupport.unknownKeyMessage(key, MenuValidationSupport.ITEM_KEYS));
         }
      }

      String type = item.getString("type", "CUSTOM").toUpperCase(Locale.ROOT);
      if (!MenuValidationSupport.ITEM_TYPES.contains(type)) {
         report.addWarning(filePath, prefix + ".type", "invalid item type '" + type + "'. This item will be skipped.");
      }

      if (this.requiresMaterial(type, itemId, item) && !item.isString("material")) {
         report.addWarning(filePath, prefix + ".material", "material is required for item type " + type + ". This item will be skipped.");
      } else if (item.isString("material")) {
         this.materialValidator.validateMaterial(filePath, prefix, item, report);
      }

      if ("SORT_CYCLE".equals(type) || "CONFIRM".equals(type) || "PLAYER_SETTING".equals(type) || "CONFIG_SETTING".equals(type)) {
         this.validateSortCycleMaterials(filePath, prefix, item, report);
      }

      for(CompatibilityWarning warning : this.itemFeatureSupport.inspect(item, prefix)) {
         report.addWarning(filePath, warning.getPath(), warning.getMessage());
      }

      this.paginationValidator.validateSlots(filePath, prefix, item, menuSize, report, type, paginationFamilies);
      this.paginationValidator.validateDisplayPage(filePath, prefix, item, report);
      this.paginationValidator.validatePageVisibility(filePath, prefix, item, report);
      this.validateClickActions(filePath, prefix, item, report);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, prefix + ".display-name", item.isString("display-name") ? item.getString("display-name") : item.getString("display_name"), report, false);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, prefix + ".lore", item.getStringList("lore"), report, false);
      return type;
   }

   private boolean requiresMaterial(String type, String itemId, ConfigurationSection item) {
      if ("RECENT_ITEM".equals(type) || "FAVORITE_ITEM".equals(type) || "SEARCH_ITEM".equals(type) || "SELL_SLOT".equals(type) || "SORT_CYCLE".equals(type) || "CONFIRM".equals(type) || "PLAYER_SETTING".equals(type) || "CONFIG_SETTING".equals(type)) {
         return false;
      }

      return !"SHOP_ITEM".equals(type) || !("selected-item".equalsIgnoreCase(itemId) || item.isConfigurationSection("item"));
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
      for(String key : MenuValidationSupport.CLICK_KEYS) {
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

            MenuValidationSupport.validatePlaceholderSyntax(filePath, prefix + "." + key, actionText, report, false);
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
}
