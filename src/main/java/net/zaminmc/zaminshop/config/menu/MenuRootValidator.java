package net.zaminmc.zaminshop.config.menu;

import org.bukkit.configuration.ConfigurationSection;

final class MenuRootValidator {
   int validateRoot(String filePath, ConfigurationSection root, MenuValidationReport report) {
      for(String key : root.getKeys(false)) {
         if (!MenuValidationSupport.ROOT_KEYS.contains(MenuValidationSupport.normalizeKey(key))) {
            report.addWarning(filePath, key, MenuValidationSupport.unknownKeyMessage(key, MenuValidationSupport.ROOT_KEYS));
         }
      }

      if (isDynamicSize(root)) {
         return 54;
      }

      int rawSize = root.contains("size") ? root.getInt("size") : root.getInt("rows", 6) * 9;
      if (rawSize < 9 || rawSize > 54 || rawSize % 9 != 0) {
         report.addError(filePath, "size", "menu size must be a multiple of 9 between 9 and 54.");
      }

      return Math.max(9, Math.min(54, rawSize));
   }

   private boolean isDynamicSize(ConfigurationSection root) {
      return isDynamicToken(root.get("size")) || isDynamicToken(root.get("rows"));
   }

   private boolean isDynamicToken(Object rawValue) {
      return rawValue instanceof String && "dynamic".equalsIgnoreCase(String.valueOf(rawValue).trim());
   }
}
