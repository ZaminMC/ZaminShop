package com.zamin.zaminshop.config.menu;

import org.bukkit.configuration.ConfigurationSection;

final class MenuRootValidator {
   int validateRoot(String filePath, ConfigurationSection root, MenuValidationReport report) {
      for(String key : root.getKeys(false)) {
         if (!MenuValidationSupport.ROOT_KEYS.contains(key)) {
            report.addWarning(filePath, key, MenuValidationSupport.unknownKeyMessage(key, MenuValidationSupport.ROOT_KEYS));
         }
      }

      int rawSize = root.contains("size") ? root.getInt("size") : root.getInt("rows", 6) * 9;
      if (rawSize < 9 || rawSize > 54 || rawSize % 9 != 0) {
         report.addError(filePath, "size", "menu size must be a multiple of 9 between 9 and 54.");
      }

      return Math.max(9, Math.min(54, rawSize));
   }
}
