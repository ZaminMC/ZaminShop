package net.zaminmc.zaminshop.config.menu;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.ConfigurationSection;

final class PaginationValidator {
   Set<String> validatePagination(String filePath, ConfigurationSection pagination, int menuSize, MenuValidationReport report) {
      Set<String> families = new LinkedHashSet<>();
      if (pagination == null) {
         return families;
      }

      for(String key : pagination.getKeys(false)) {
         String normalized = key.toLowerCase(Locale.ROOT);
         families.add(normalized);
         if (!MenuValidationSupport.PAGINATION_FAMILY_KEYS.contains(normalized)) {
            report.addWarning(filePath, "pagination." + key, "unknown pagination family '" + key + "'. Supported families are " + String.join(", ", MenuValidationSupport.PAGINATION_FAMILY_KEYS) + ".");
         }

         if (pagination.isList(key)) {
            MenuValidationSupport.validatePaginationSlots(filePath, "pagination." + key, pagination.getList(key, Collections.emptyList()), menuSize, report);
            continue;
         }

         ConfigurationSection familySection = pagination.getConfigurationSection(key);
         if (familySection == null) {
            report.addWarning(filePath, "pagination." + key, "pagination entry must be a slot list or a section with single-page/first-page/middle-page/last-page.");
            continue;
         }

         boolean foundPageState = false;
         for(String pageKey : MenuValidationSupport.PAGE_STATES) {
            if (familySection.isList(pageKey)) {
               foundPageState = true;
               MenuValidationSupport.validatePaginationSlots(filePath, "pagination." + key + "." + pageKey, familySection.getList(pageKey, Collections.emptyList()), menuSize, report);
            }
         }

         if (!foundPageState) {
            report.addWarning(filePath, "pagination." + key, "pagination section must define at least one of single-page, first-page, middle-page, or last-page.");
         }

         for(String childKey : familySection.getKeys(false)) {
            if (!MenuValidationSupport.PAGE_STATES.contains(childKey)) {
               report.addWarning(filePath, "pagination." + key + "." + childKey, MenuValidationSupport.unknownKeyMessage(childKey, MenuValidationSupport.setOf("single-page", "first-page", "middle-page", "last-page")));
            }
         }
      }

      return families;
   }

   void validateDisplayPage(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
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

   void validatePageVisibility(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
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

   void validateSlots(String filePath, String prefix, ConfigurationSection item, int menuSize, MenuValidationReport report, String type, Set<String> paginationFamilies) {
      boolean hasSlot = item.contains("slot");
      boolean hasSlots = item.contains("slots");
      boolean suppliedByPagination = this.paginationSuppliesSlots(type, paginationFamilies);
      if (!hasSlot && !hasSlots) {
         if (!suppliedByPagination) {
            report.addWarning(filePath, prefix + ".slot", "slot or slots must be provided. This item will be skipped.");
         }
         return;
      }

      List<String> rawTokens = new java.util.ArrayList<>();
      if (item.isInt("slot")) {
         rawTokens.add(String.valueOf(item.getInt("slot")));
      } else if (item.isString("slot")) {
         rawTokens.add(item.getString("slot"));
      }

      if (hasSlots) {
         if (item.isConfigurationSection("slots")) {
            ConfigurationSection slotSection = item.getConfigurationSection("slots");
            boolean foundPageState = false;
            for (String pageKey : MenuValidationSupport.PAGE_STATES) {
               if (slotSection.isList(pageKey)) {
                  foundPageState = true;
                  for (Object token : slotSection.getList(pageKey, Collections.emptyList())) {
                     rawTokens.add(String.valueOf(token));
                  }
               }
            }
            if (!foundPageState) {
               report.addWarning(filePath, prefix + ".slots", "slots section must define at least one of single-page, first-page, middle-page, or last-page.");
            }
         } else if (!item.isList("slots")) {
            report.addWarning(filePath, prefix + ".slots", "slots must be a list or a page-state section. This item will be skipped.");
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

            Integer start = this.parseSlot(parts[0].trim());
            Integer end = this.parseSlot(parts[1].trim());
            if (start == null || end == null) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot range '" + trimmed + "'. This item will be skipped.");
               continue;
            }
            if (start < 0 || end < 0 || start >= menuSize || end >= menuSize) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot range '" + trimmed + "'. Menu size is " + menuSize + " slots. This item will be skipped.");
            }
         } else if (!StringUtils.isNumeric(trimmed)) {
            report.addWarning(filePath, prefix + ".slot", "invalid slot value '" + trimmed + "'. This item will be skipped.");
         } else {
            Integer slot = this.parseSlot(trimmed);
            if (slot == null) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot value '" + trimmed + "'. This item will be skipped.");
               continue;
            }
            if (slot < 0 || slot >= menuSize) {
               report.addWarning(filePath, prefix + ".slot", "invalid slot '" + slot + "'. Menu size is " + menuSize + " slots. This item will be skipped.");
            }
         }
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
         return parts.length == 2 && MenuValidationSupport.isPositiveInteger(parts[0]) && MenuValidationSupport.isPositiveInteger(parts[1]);
      }

      return MenuValidationSupport.isPositiveInteger(value);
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

   private Integer parseSlot(String value) {
      try {
         return Integer.valueOf(value);
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private boolean isDynamicListType(String type) {
      return "FAVORITE_ITEM".equals(type) || "RECENT_ITEM".equals(type) || "SEARCH_ITEM".equals(type);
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
}
