package com.zamin.zaminshop.config.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.gui.menu.ZMenuRegistry;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import org.bukkit.configuration.file.FileConfiguration;

public class MenuSettingsValidator {
   private static final String[] AMOUNT_SELECTION_GUI_REQUIRED_BUTTON_IDS = new String[]{"set1", "set16", "set64", "remove1", "remove10", "add1", "add10", "sellAll", "buyMore", "sellMore", "confirm", "cancel"};
   private final ZaminShopPlugin main;
   private final MenuSchemaValidator schemaValidator = new MenuSchemaValidator();
   private MenuValidationReport lastReport = new MenuValidationReport();

   public MenuSettingsValidator(ZaminShopPlugin main) {
      this.main = main;
   }

   public boolean validateMenus() {
      MenuValidationReport report = this.buildReport();
      this.lastReport = report;
      for(MenuValidationDiagnostic diagnostic : report.getDiagnostics()) {
         String prefix = diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR ? "Menu error: " : "Menu warning: ";
         this.main.warning(prefix + diagnostic.format());
      }

      boolean missingRequiredButtons = false;
      for(String buttonId : AMOUNT_SELECTION_GUI_REQUIRED_BUTTON_IDS) {
         if (Settings.amountSelectionGUISettings.getButton(buttonId) == null) {
            this.main.getLogger().warning(Lang.WARN_GUI_REQUIRED_ITEM_MISSING.format("%menu%", "guis/amount-selector.yml", "%item%", "items." + buttonId, "%reason%", "required amount selector actions must exist; set slot to -1 to hide an item safely"));
            missingRequiredButtons = true;
         }
      }

      return !missingRequiredButtons;
   }

   public MenuValidationReport buildReport() {
      MenuValidationReport report = new MenuValidationReport();
      Map<String, BConfig> builtInMenuConfigs = this.getBuiltInMenuConfigs();
      for(Map.Entry<String, BConfig> entry : builtInMenuConfigs.entrySet()) {
         this.merge(report, this.schemaValidator.validate(entry.getKey(), entry.getValue().getConfig()));
      }
      for(com.zamin.zaminshop.feature.shop.ShopFileManager.ShopMenuSource source : this.main.getShopFileManager().getShopMenuSources(new com.zamin.zaminshop.feature.shop.loading.ShopLoadReport())) {
         this.merge(report, this.schemaValidator.validate(source.getFileLabel(), source.getConfiguration()));
      }

      File guiFolder = new File(this.main.getDataFolder(), "guis");
      if (!guiFolder.isDirectory()) {
         this.lastReport = report;
         return report;
      }

      try {
         Files.walk(guiFolder.toPath()).filter((path) -> path.toString().toLowerCase().endsWith(".yml")).forEach((path) -> {
            File file = path.toFile();
            String relativePath = guiFolder.toPath().relativize(file.toPath()).toString().replace('\\', '/');
            if ("gui-settings.yml".equalsIgnoreCase(relativePath) || builtInMenuConfigs.containsKey("guis/" + relativePath.replace('\\', '/'))) {
               return;
            }

            try {
               FileConfiguration configuration = ZMenuRegistry.loadConfiguration(file);
               this.merge(report, this.schemaValidator.validate("guis/" + relativePath, configuration));
            } catch (Exception exception) {
               String message = ZMenuRegistry.describeYamlError(exception);
               report.addError("guis/" + relativePath, "", message);
               if (Settings.startupLogDebug) {
                  this.main.getLogger().log(Level.SEVERE, "Failed to validate menu " + relativePath, exception);
               }
            }
         });
      } catch (Exception exception) {
         report.addError("guis", "", "failed to scan GUI directory: " + exception.getMessage());
      }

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
}
