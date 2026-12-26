package net.zaminmc.zaminshop.config.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.libs.deluxemenus.utils.LegacyMaterialFallback;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.logging.Level;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Validates the embedded DeluxeMenus engine menu files under
 * {@code shops/menus/}: every file must parse, carry a menu title and items
 * with resolvable materials, and every {@code [zshop_*]} / engine action must
 * exist in the engine action registry. Shop category files and the sell GUI
 * layout are validated by the shop loader and the compatibility validator.
 */
public class MenuSettingsValidator {
   /** Engine menu ids the shop runtime opens; a missing one is an error. */
   private static final List<String> REQUIRED_MENUS = Arrays.asList(
      "shop-main", "category", "favorites", "recent", "search",
      "amount-selector", "bulk-buy", "bulk-sell", "purchase-confirmation");
   private static final List<String> SELL_GUI_ACTIONS = Arrays.asList(
      "close", "open", "message", "broadcast", "console", "player", "chat", "sound", "rawsound");

   private final ZaminShopPlugin main;
   private MenuValidationReport lastReport = new MenuValidationReport();

   public MenuSettingsValidator(ZaminShopPlugin main) {
      this.main = main;
   }

   public boolean validateMenus() {
      MenuValidationReport report = this.buildReport();
      this.lastReport = report;
      return !report.hasErrors();
   }

   public MenuValidationReport buildReport() {
      MenuValidationReport report = new MenuValidationReport();

      File menusDirectory = new File(this.main.getDataFolder(), "shops" + File.separator + "menus");
      if (!menusDirectory.isDirectory()) {
         report.addError("shops/menus", "", "engine menus directory is missing. Reinstall or copy the default menu files.");
         this.lastReport = report;
         return report;
      }

      List<String> foundMenus = new ArrayList<>();
      try {
         for (Path path : listYamlFiles(menusDirectory)) {
            File file = path.toFile();
            String relativePath = menusDirectory.toPath().relativize(file.toPath()).toString().replace('\\', '/');
            String fullPath = "shops/menus/" + relativePath;
            this.validateMenuFile(report, fullPath, file, foundMenus);
         }
      } catch (Exception exception) {
         report.addError("shops/menus", "", "failed to scan engine menu directory: " + exception.getMessage());
      }

      for (String required : REQUIRED_MENUS) {
         if (!foundMenus.contains(required)) {
            report.addError("shops/menus/" + required + ".yml", "", "required engine menu is missing.");
         }
      }

      this.lastReport = report;
      return report;
   }

   private void validateMenuFile(MenuValidationReport report, String fullPath, File file, List<String> foundMenus) {
      YamlLoader.Result loadResult = YamlLoader.load(file);
      if (!loadResult.hasConfiguration()) {
         report.addError(fullPath, "", loadResult.getError());
         return;
      }

      for (String warning : loadResult.getWarnings()) {
         report.addWarning(fullPath, "", warning);
      }

      FileConfiguration configuration = loadResult.getConfiguration();
      String menuId = file.getName().substring(0, file.getName().length() - ".yml".length()).toLowerCase(Locale.ROOT);
      foundMenus.add(menuId);

      if (!configuration.isSet("menu_title")) {
         report.addError(fullPath, "menu_title", "engine menus must define menu_title.");
      }

      ConfigurationSection items = configuration.getConfigurationSection("items");
      if (items == null || items.getKeys(false).isEmpty()) {
         report.addError(fullPath, "items", "engine menus must define at least one item.");
         return;
      }

      for (String itemId : items.getKeys(false)) {
         ConfigurationSection item = items.getConfigurationSection(itemId);
         if (item == null) {
            continue;
         }

         String material = item.getString("material");
         if (material == null || material.trim().isEmpty()) {
            report.addError(fullPath, "items." + itemId, "item has no material.");
            continue;
         }

         this.validateMaterial(report, fullPath, "items." + itemId + ".material", material);
      }

      this.validateActions(fullPath, configuration, report);
   }

   /**
    * Checks one configured menu material name. Package-private and static so
    * unit tests can pin the modern, legacy-fallback and fail-loud branches
    * without a live server; the report is threaded through so callers stay in
    * charge of how diagnostics surface.
    */
   static void validateMaterial(MenuValidationReport report, String fullPath, String path, String material) {
      String trimmed = material.trim();
      // Hook prefixes (head-..., nexo-..., oraxen-...) and placeholder materials
      // are resolved by the engine at render time.
      String lower = trimmed.toLowerCase(Locale.ROOT);
      if (trimmed.indexOf('%') >= 0 || lower.startsWith("placeholder-") || lower.startsWith("head-")
         || lower.startsWith("nexo-") || lower.startsWith("oraxen-") || lower.startsWith("base64-")
         || lower.startsWith("texture-") || lower.startsWith("hdb-") || lower.startsWith("itemstack-")) {
         return;
      }

      String materialName = trimmed;
      int dash = trimmed.indexOf('-');
      if (dash > 0 && !trimmed.substring(dash + 1).isEmpty()) {
         materialName = trimmed.substring(0, dash);
      }

      if (Material.matchMaterial(materialName.toUpperCase(Locale.ROOT)) == null) {
         // Legacy (<1.13) servers do not know the 1.13+ flattened material
         // names the bundled engine menus are written with. The documented
         // legacy fallback in LegacyMaterialFallback (engine menu palette
         // table) maps those names onto the closest legacy material + data
         // value; a mapped name is accepted with a warning instead of a
         // boot-blocking error. Names without a legacy equivalent stay
         // fail-loud here.
         LegacyMaterialFallback.LegacyMaterial legacyFallback =
            LegacyMaterialFallback.tryResolve(materialName);
         if (legacyFallback == null) {
            report.addError(fullPath, path, "material '" + trimmed + "' is not a valid material name.");
         } else {
            report.addWarning(fullPath, path, "material '" + trimmed
               + "' does not exist on this legacy server; using the documented legacy fallback '"
               + legacyFallback.getMaterialName()
               + (legacyFallback.getDataValue() != 0 ? ":" + legacyFallback.getDataValue() : "")
               + "'.");
         }
      }
   }

   private void validateActions(String fullPath, FileConfiguration configuration, MenuValidationReport report) {
      for (String key : configuration.getKeys(true)) {
         if (!isActionKey(key)) {
            continue;
         }

         Object value = configuration.get(key);
         if (value instanceof List) {
            for (Object entry : (List<?>) value) {
               this.validateSingleAction(report, fullPath, key, entry);
            }
         } else if (!(value instanceof ConfigurationSection)) {
            this.validateSingleAction(report, fullPath, key, value);
         }
      }
   }

   private static boolean isActionKey(String key) {
      String normalized = key.toLowerCase(Locale.ROOT).replace('_', '-');
      return normalized.endsWith("-commands") || normalized.endsWith("-actions");
   }

   private void validateSingleAction(MenuValidationReport report, String fullPath, String path, Object value) {
      if (value == null) {
         return;
      }

      String raw = String.valueOf(value).trim();
      if (raw.isEmpty() || !raw.startsWith("[")) {
         return;
      }

      int end = raw.indexOf(']');
      if (end <= 1) {
         report.addError(fullPath, path, "invalid action syntax '" + raw + "'");
         return;
      }

      String token = raw.substring(1, end).trim().toLowerCase(Locale.ROOT);
      if (fullPath.endsWith("example-menu.yml") && SELL_GUI_ACTIONS.contains(token)) {
         return;
      }

      if (net.zaminmc.zaminshop.libs.deluxemenus.action.ActionType.getByIdentifier("[" + token + "]") == null) {
         report.addError(fullPath, path, "unknown engine action '[" + token + "]'");
      }
   }

   public MenuValidationReport getLastReport() {
      return this.lastReport;
   }

   static List<Path> listYamlFiles(File root) throws java.io.IOException {
      try (Stream<Path> stream = Files.walk(root.toPath())) {
         return stream
            .filter((path) -> path.toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
            .collect(Collectors.toList());
      }
   }
}
