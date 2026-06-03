package com.zamin.zaminshop.config.menu;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

final class CommandMappingValidator {
   void validateOpenCommands(String filePath, ConfigurationSection root, MenuValidationReport report) {
      List<String> commands = MenuValidationSupport.readStringList(root, "open_command");
      if (root.getBoolean("register_command", false) && commands.isEmpty()) {
         report.addWarning(filePath, "register_command", "register_command has no effect without at least one open_command value.");
      }

      Set<String> seenCommands = new LinkedHashSet<>();
      for(String command : commands) {
         String normalized = MenuValidationSupport.normalizeCommand(command);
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
}
