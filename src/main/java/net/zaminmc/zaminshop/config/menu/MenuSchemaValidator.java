package net.zaminmc.zaminshop.config.menu;

import java.util.LinkedHashSet;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

public class MenuSchemaValidator {
   private final MenuRootValidator rootValidator = new MenuRootValidator();
   private final CommandMappingValidator commandValidator = new CommandMappingValidator();
   private final MaterialDirectiveValidator materialValidator = new MaterialDirectiveValidator();
   private final PaginationValidator paginationValidator = new PaginationValidator();
   private final MenuItemValidator itemValidator = new MenuItemValidator(this.materialValidator, this.paginationValidator);

   public MenuValidationReport validate(String filePath, ConfigurationSection root) {
      MenuValidationReport report = new MenuValidationReport();
      if (root == null) {
         report.addError(filePath, "", "menu root is missing.");
         return report;
      }

      int size = this.rootValidator.validateRoot(filePath, root, report);
      this.commandValidator.validateOpenCommands(filePath, root, report);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, "menu_title", root.getString("menu_title"), report, false);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, "open_actions", root.getStringList("open_actions"), report, false);
      MenuValidationSupport.validatePlaceholderSyntax(filePath, "close_actions", root.getStringList("close_actions"), report, false);
      Set<String> paginationFamilies = this.paginationValidator.validatePagination(filePath, root.getConfigurationSection("pagination"), size, report);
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

         String resolvedType = this.itemValidator.validateItem(filePath, size, itemId, item, report, paginationFamilies);
         if (MenuValidationSupport.DYNAMIC_LIST_PROVIDER_TYPES.contains(resolvedType)) {
            dynamicProviders.add(resolvedType);
         }
      }

      if (dynamicProviders.size() > 1) {
         report.addError(filePath, "items", "Menu " + filePath + " defines multiple dynamic list providers: " + String.join(" and ", dynamicProviders) + ". Only one dynamic provider family is currently supported per menu.");
      }

      return report;
   }
}
