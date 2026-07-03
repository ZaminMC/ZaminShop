package com.zamin.zaminshop.config.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.config.ConfigurationKeys;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.logging.Level;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public class MenuSettingsValidator {
   private static final String[][] REQUIRED_AMOUNT_CONTROLS = new String[][]{
      new String[]{"SET", "1"},
      new String[]{"SET", "16"},
      new String[]{"SET", "64"},
      new String[]{"REMOVE", "1"},
      new String[]{"REMOVE", "10"},
      new String[]{"ADD", "1"},
      new String[]{"ADD", "10"}
   };
   private final ZaminShopPlugin main;
   private final MenuSchemaValidator schemaValidator = new MenuSchemaValidator();
   private MenuValidationReport lastReport = new MenuValidationReport();

   public MenuSettingsValidator(ZaminShopPlugin main) {
      this.main = main;
   }

   public boolean validateMenus() {
      MenuValidationReport report = this.buildReport();
      this.lastReport = report;
      this.validateAmountSelectorControls(report);
      this.lastReport = report;
      return !report.hasErrors();
   }

   public MenuValidationReport buildReport() {
      MenuValidationReport report = new MenuValidationReport();
      Map<String, BConfig> builtInMenuConfigs = this.getBuiltInMenuConfigs();
      List<ValidationSource> sources = new ArrayList<>();
      for(Map.Entry<String, BConfig> entry : builtInMenuConfigs.entrySet()) {
         sources.add(new ValidationSource(entry.getKey(), entry.getValue().getConfig(), null));
         this.merge(report, this.schemaValidator.validate(entry.getKey(), entry.getValue().getConfig()));
      }
      for(com.zamin.zaminshop.feature.shop.ShopFileManager.ShopMenuSource source : this.main.getShopFileManager().getShopMenuSources(new com.zamin.zaminshop.feature.shop.loading.ShopLoadReport())) {
         sources.add(new ValidationSource(source.getFileLabel(), source.getConfiguration(), source.getPack().getId()));
         this.merge(report, this.schemaValidator.validate(source.getFileLabel(), source.getConfiguration()));
      }

      List<File> guiFolders = Arrays.asList(new File(this.main.getDataFolder(), "menus"));
      for (File guiFolder : guiFolders) {
      if (!guiFolder.isDirectory()) {
         continue;
      }

      try {
         for (Path path : listYamlFiles(guiFolder)) {
            File file = path.toFile();
            String relativePath = guiFolder.toPath().relativize(file.toPath()).toString().replace('\\', '/');
            String fullPath = "menus/" + relativePath.replace('\\', '/');
            if ("gui-settings.yml".equalsIgnoreCase(relativePath) || builtInMenuConfigs.containsKey(fullPath)) {
               continue;
            }

            try {
               YamlLoadAssistant.Result loadResult = YamlLoadAssistant.load(file);
               if (!loadResult.hasConfiguration()) {
                  report.addError(fullPath, "", loadResult.getError());
                  continue;
               }

               for(String warning : loadResult.getWarnings()) {
                  report.addWarning(fullPath, "", warning);
               }

               FileConfiguration configuration = loadResult.getConfiguration();
               sources.add(new ValidationSource(fullPath, configuration, null));
               this.merge(report, this.schemaValidator.validate(fullPath, configuration));
            } catch (Exception exception) {
               report.addError(fullPath, "", exception.getMessage());
               if (Settings.debug) {
                  this.main.getLogger().log(Level.SEVERE, "Failed to validate menu " + relativePath, exception);
               }
            }
         }
      } catch (Exception exception) {
         report.addError(guiFolder.getPath().replace('\\', '/'), "", "failed to scan GUI directory: " + exception.getMessage());
      }
      }

      this.validateConfiguredMenuCommands(report, sources);
      this.validateCategoryTargets(report, sources);
      this.lastReport = report;
      return report;
   }

   public MenuValidationReport getLastReport() {
      return this.lastReport;
   }

   private Map<String, BConfig> getBuiltInMenuConfigs() {
      Map<String, BConfig> configs = new LinkedHashMap<>();
      this.putBuiltInMenuConfig(configs, this.main.getConfigAmountSelector());
      this.putBuiltInMenuConfig(configs, this.main.getConfigBulkBuy());
      this.putBuiltInMenuConfig(configs, this.main.getConfigBulkSell());
      this.putBuiltInMenuConfig(configs, this.main.getConfigRecentMenu());
      this.putBuiltInMenuConfig(configs, this.main.getConfigFavoritesMenu());
      this.putBuiltInMenuConfig(configs, this.main.getConfigSearchMenu());
      this.putBuiltInMenuConfig(configs, this.main.getConfigSellGui());
      this.putBuiltInMenuConfig(configs, this.main.getConfigConfirmPurchaseMenu());
      return configs;
   }

   private void putBuiltInMenuConfig(Map<String, BConfig> configs, BConfig config) {
      if (config != null && config.getName() != null) {
         configs.put(config.getName().replace('\\', '/'), config);
      }
   }

   private void merge(MenuValidationReport target, MenuValidationReport source) {
      for(MenuValidationDiagnostic diagnostic : source.getDiagnostics()) {
         if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR) {
            target.addError(diagnostic.getFile(), diagnostic.getLocation(), diagnostic.getMessage());
         } else {
            target.addWarning(diagnostic.getFile(), diagnostic.getLocation(), diagnostic.getMessage());
         }
      }
   }

   private void validateConfiguredMenuCommands(MenuValidationReport report, List<ValidationSource> sources) {
      Map<String, String> ownerByCommand = new LinkedHashMap<>();
      for(ValidationSource source : sources) {
         if (MenuValidationSupport.hasOpenCommandConflict(source.configuration)) {
            report.addError(source.filePath, "open_command", "Use either open_command or open_commands, not both.");
         }

         List<String> commands = MenuValidationSupport.readOpenCommands(source.configuration);
         if (com.zamin.zaminshop.config.ConfigurationKeys.getBoolean(source.configuration, "register-command", false) && commands.isEmpty()) {
            report.addWarning(source.filePath, "register_command", "register_command has no effect without at least one open command.");
         }

         for(String command : commands) {
            String normalized = normalizeCommand(command);
            if (normalized.isEmpty()) {
               continue;
            }

            String existingOwner = ownerByCommand.putIfAbsent(normalized, source.filePath);
            if (existingOwner != null && !existingOwner.equalsIgnoreCase(source.filePath)) {
               report.addWarning(source.filePath, "open_command", "open command '" + normalized + "' is already defined by " + existingOwner + ".");
            }
         }
      }
   }

   private void validateCategoryTargets(MenuValidationReport report, List<ValidationSource> sources) {
      Map<String, Set<String>> shopsByPack = new HashMap<>();
      Set<String> scopedShopIds = new HashSet<>();
      for(ShopConfigSource source : this.main.getShopFileManager().getShopSources(new com.zamin.zaminshop.feature.shop.loading.ShopLoadReport())) {
         String packId = source.getShopPackId();
         String localId = source.getLocalShopId();
         if (packId != null && localId != null) {
            shopsByPack.computeIfAbsent(packId.toLowerCase(Locale.ROOT), ignored -> new LinkedHashSet<>()).add(localId.toLowerCase(Locale.ROOT));
         }

         scopedShopIds.add(source.getShopId().toLowerCase(Locale.ROOT));
      }

      for(ValidationSource source : sources) {
         if (source.shopPackId == null) {
            continue;
         }

         ConfigurationSection items = source.configuration.getConfigurationSection("items");
         if (items == null) {
            continue;
         }

         for(String itemId : items.getKeys(false)) {
            ConfigurationSection itemSection = items.getConfigurationSection(itemId);
            if (itemSection == null) {
               continue;
            }

            String type = itemSection.getString("type", "");
            if (!"SHOP_CATEGORY".equalsIgnoreCase(type)) {
               continue;
            }

            String target = firstNonBlank(itemSection.getString("shop"), itemSection.getString("category"));
            if (target == null) {
               report.addWarning(source.filePath, "items." + itemId, "SHOP_CATEGORY items must define a shop or category target.");
               continue;
            }

            if (!this.hasCategoryTarget(source.shopPackId, target, shopsByPack, scopedShopIds)) {
               report.addWarning(source.filePath, "items." + itemId, "SHOP_CATEGORY target '" + target + "' does not match any loaded category in pack '" + source.shopPackId + "'.");
            }
         }
      }
   }

   private void validateAmountSelectorControls(MenuValidationReport report) {
      BConfig amountSelector = this.main.getConfigAmountSelector();
      if (amountSelector == null || amountSelector.getConfig() == null) {
         return;
      }

      ConfigurationSection items = amountSelector.getConfig().getConfigurationSection("items");
      if (items == null) {
         report.addError("shops/shared_menus/amount-selectors/default.yml", "items", "amount selector menu is missing its items section.");
         return;
      }

      for(String[] required : REQUIRED_AMOUNT_CONTROLS) {
         if (!this.hasAmountControl(items, required[0], required[1])) {
            report.addError(
               "shops/shared_menus/amount-selectors/default.yml",
               "items",
               "required amount selector action is missing for " + required[0].toLowerCase(Locale.ROOT) + ' ' + required[1] + "."
            );
         }
      }
   }

   private boolean hasAmountControl(ConfigurationSection items, String action, String value) {
      for(String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            continue;
         }

         String type = item.getString("type", "");
         if (!"AMOUNT_CONTROL".equalsIgnoreCase(type) && !this.matchesLegacyAmountControl(itemId, action, value, type)) {
            continue;
         }

         if (!"AMOUNT_CONTROL".equalsIgnoreCase(type) && this.matchesLegacyAmountControl(itemId, action, value, type)) {
            return true;
         }

         if (!action.equalsIgnoreCase(item.getString("amount-action", ""))) {
            continue;
         }

         String configuredValue = firstNonBlank(this.readConfiguredValue(item, "amount-value"), this.readConfiguredValue(item, "amount"));
         if (configuredValue != null && configuredValue.trim().equals(value)) {
            return true;
         }
      }

      return false;
   }

   private boolean matchesLegacyAmountControl(String itemId, String action, String value, String type) {
      if (!"CUSTOM".equalsIgnoreCase(type) || itemId == null) {
         return false;
      }

      String normalizedId = itemId.trim().toLowerCase(Locale.ROOT);
      return ("SET".equalsIgnoreCase(action) && "1".equals(value) && "set1".equals(normalizedId))
         || ("SET".equalsIgnoreCase(action) && "16".equals(value) && "set16".equals(normalizedId))
         || ("SET".equalsIgnoreCase(action) && "64".equals(value) && "set64".equals(normalizedId))
         || ("REMOVE".equalsIgnoreCase(action) && "1".equals(value) && "remove1".equals(normalizedId))
         || ("REMOVE".equalsIgnoreCase(action) && "10".equals(value) && "remove10".equals(normalizedId))
         || ("ADD".equalsIgnoreCase(action) && "1".equals(value) && "add1".equals(normalizedId))
         || ("ADD".equalsIgnoreCase(action) && "10".equals(value) && "add10".equals(normalizedId));
   }

   private String readConfiguredValue(ConfigurationSection section, String key) {
      if (section == null || key == null) {
         return null;
      }

      Object value = ConfigurationKeys.get(section, key);
      return value == null ? null : String.valueOf(value);
   }

   private boolean hasCategoryTarget(String shopPackId, String target, Map<String, Set<String>> shopsByPack, Set<String> scopedShopIds) {
      String normalizedTarget = target.trim().toLowerCase(Locale.ROOT);
      if (normalizedTarget.contains(":")) {
         return scopedShopIds.contains(normalizedTarget);
      }

      Set<String> localIds = shopsByPack.getOrDefault(shopPackId.toLowerCase(Locale.ROOT), Collections.emptySet());
      return localIds.contains(normalizedTarget);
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

   static List<Path> listYamlFiles(File root) throws java.io.IOException {
      try (Stream<Path> stream = Files.walk(root.toPath())) {
         return stream
            .filter((path) -> path.toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
            .collect(Collectors.toList());
      }
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private static final class ValidationSource {
      private final String filePath;
      private final ConfigurationSection configuration;
      private final String shopPackId;

      private ValidationSource(String filePath, ConfigurationSection configuration, String shopPackId) {
         this.filePath = filePath;
         this.configuration = configuration;
         this.shopPackId = shopPackId;
      }
   }
}
