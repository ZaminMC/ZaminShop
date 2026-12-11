package net.zaminmc.zaminshop.config.menu;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

final class CommandMappingValidator {
   void validateOpenCommands(String filePath, ConfigurationSection root, MenuValidationReport report) {
      if (MenuValidationSupport.hasOpenCommandConflict(root)) {
         report.addError(filePath, "open_command", "Use either open_command or open_commands, not both.");
      }

      List<String> commands = MenuValidationSupport.readOpenCommands(root);
      if (net.zaminmc.zaminshop.config.ConfigurationKeys.getBoolean(root, "register-command", false) && commands.isEmpty()) {
         report.addWarning(filePath, "register_command", "register_command has no effect without at least one open command value.");
      }

      Set<String> seenCommands = new LinkedHashSet<>();
      for(String command : commands) {
         String normalized = MenuValidationSupport.normalizeCommand(command);
         if (normalized.isEmpty()) {
            report.addWarning(filePath, "open_command", "open command entries must not be empty.");
            continue;
         }

         if (!seenCommands.add(normalized)) {
            report.addWarning(filePath, "open_command", "duplicate open command '" + normalized + "' will be ignored.");
         }

         if (net.zaminmc.zaminshop.config.ConfigurationKeys.getBoolean(root, "register-command", false) && normalized.contains(" ")) {
            report.addWarning(filePath, "open_command", "register_command menus should use single root command labels. '" + normalized + "' contains spaces and cannot be registered directly.");
         }
      }
   }
}
