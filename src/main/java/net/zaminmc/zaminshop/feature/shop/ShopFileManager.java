package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.service.migration.LegacyPackLayoutMigrator;
import net.zaminmc.zaminshop.util.FileUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Loads the single global shop layout: {@code shops/main-menu.yml} plus one
 * file per category under {@code shops/categories/}. Legacy multi-pack data
 * folders are converted once by {@link LegacyPackLayoutMigrator}; this class
 * no longer reads {@code shops_registration.yml}.
 */
public class ShopFileManager {
   private static final String SHOPS_DIRECTORY = "shops";
   private static final String SHARED_MENUS_DIRECTORY = "shared_menus";
   private static final String DELUXE_MENUS_DIRECTORY = "menus";
   public static final String SINGLE_SHOP_MAIN_MENU = "main-menu.yml";
   public static final String SINGLE_SHOP_CATEGORIES = "categories";
   public static final String DELUXE_MENUS_EXAMPLE_MENU = "example-menu.yml";
   private static final String BUNDLED_SINGLE_SHOP_MAIN = "shops/main-menu.yml";
   private static final String BUNDLED_DELUXE_MENUS_EXAMPLE = "shops/menus/" + DELUXE_MENUS_EXAMPLE_MENU;
   private static final String[] BUNDLED_CATEGORY_FILES = new String[]{"building_blocks.yml", "colorful_blocks.yml", "food.yml", "minerals.yml", "miscellaneous.yml", "mob_drops.yml", "redstone_items.yml", "spawners.yml"};
   private final ZaminShopPlugin main;
   private final LegacyPackLayoutMigrator legacyPackLayoutMigrator;

   public ShopFileManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.legacyPackLayoutMigrator = new LegacyPackLayoutMigrator(plugin);
   }

   public void loadDefaultShopConfigs() {
      File shopsDirectory = this.getShopsDirectory();
      if (!shopsDirectory.exists()) {
         FileUtils.mkdir(shopsDirectory);
      }

      this.ensureSharedMenuDefaults(shopsDirectory);

      // Legacy multi-pack folders are converted to the single-shop layout once;
      // the migrator backs the originals up and is a no-op afterwards.
      this.legacyPackLayoutMigrator.migrateIfNeeded(shopsDirectory);

      this.copySingleShopDefaults(shopsDirectory);
      this.copyDeluxeMenusMenuDefaults(shopsDirectory);
   }

   private void copySingleShopDefaults(File shopsDirectory) {
      File mainMenuFile = new File(shopsDirectory, SINGLE_SHOP_MAIN_MENU);
      if (!mainMenuFile.isFile()) {
         this.copyBundledResource(BUNDLED_SINGLE_SHOP_MAIN, mainMenuFile);
      }

      File categoriesDirectory = new File(shopsDirectory, SINGLE_SHOP_CATEGORIES);
      FileUtils.mkdir(categoriesDirectory);
      for (String categoryFile : BUNDLED_CATEGORY_FILES) {
         File target = new File(categoriesDirectory, categoryFile);
         if (!target.isFile()) {
            this.copyBundledResource("shops/categories/" + categoryFile, target);
         }
      }
   }

   /**
    * Ships the example menu for the embedded DeluxeMenus engine, so
    * {@code shops/menus/} exists and contains a working sample after the first run.
    */
   private void copyDeluxeMenusMenuDefaults(File shopsDirectory) {
      File engineMenusDirectory = new File(shopsDirectory, DELUXE_MENUS_DIRECTORY);
      FileUtils.mkdir(engineMenusDirectory);
      File exampleMenuFile = new File(engineMenusDirectory, DELUXE_MENUS_EXAMPLE_MENU);
      if (!exampleMenuFile.isFile()) {
         this.copyBundledResource(BUNDLED_DELUXE_MENUS_EXAMPLE, exampleMenuFile);
      }
   }

   /**
    * Loads the one shop catalog from the single-shop layout.
    * Returns {@code null} when the main menu is missing or unreadable.
    */
   public ShopCatalog getShopCatalog(ShopLoadReport report) {
      if (report == null) {
         report = new ShopLoadReport();
      }

      return this.buildShopCatalog(report);
   }

   public List<ShopConfigSource> getShopSources() {
      return this.getShopSources(new ShopLoadReport());
   }

   public List<ShopConfigSource> getShopSources(ShopLoadReport report) {
      ShopCatalog catalog = this.getShopCatalog(report);
      if (catalog == null) {
         return Collections.emptyList();
      }

      return this.getCategorySources(catalog, report);
   }

   public ShopConfigSource getShopSource(String shopId) {
      for(ShopConfigSource source : this.getShopSources()) {
         if (source.getShopId().equalsIgnoreCase(shopId)) {
            return source;
         }
      }
      return null;
   }

   public ShopCatalog loadCatalogForMenu(ShopLoadReport report) {
      ShopCatalog catalog = this.getShopCatalog(report);
      if (catalog == null) {
         return null;
      }

      String fileLabel = catalog.getFileLabel();
      YamlConfiguration configuration = this.loadYamlConfiguration(catalog.getMainFile(), fileLabel, report);
      if (configuration == null) {
         return null;
      }

      if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
         report.warn(fileLabel, "ignored shop main menu because it does not use the menu format.");
         return null;
      }

      this.validateRemovedMainMenuKeys(configuration, fileLabel, report);
      return catalog;
   }

   public List<ShopConfigSource> getCategorySources(ShopCatalog catalog, ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<ShopConfigSource>();
      if (catalog == null) {
         return sources;
      }

      Set<String> seenShopIds = new LinkedHashSet<String>();
      Set<String> seenResolvedFiles = new LinkedHashSet<String>();
      for(ShopCategoryDefinition definition : catalog.getCategoryDefinitions()) {
         if (definition == null) {
            continue;
         }

         String normalizedCategoryId = definition.getId().toLowerCase(Locale.ROOT);
         if (!seenShopIds.add(normalizedCategoryId)) {
            report.error(catalog.getFileLabel(), "duplicate category id '" + definition.getId() + "'.");
            continue;
         }

         String normalizedPath = definition.getFile().toPath().normalize().toString().toLowerCase(Locale.ROOT);
         if (!seenResolvedFiles.add(normalizedPath)) {
            report.error(catalog.getFileLabel(), "duplicate category file '" + definition.getRelativeFilePath() + "'.");
            continue;
         }

         ShopConfigSource source = this.loadCategorySource(catalog, definition, report);
         if (source != null) {
            sources.add(source);
         }
      }

      return sources;
   }

   public ShopConfigSource getCategorySource(String categoryId, ShopLoadReport report) {
      ShopCatalog catalog = this.getShopCatalog(report);
      if (catalog == null || categoryId == null || categoryId.trim().isEmpty()) {
         return null;
      }

      ShopCategoryDefinition definition = catalog.getCategoryDefinition(categoryId);
      return definition == null ? null : this.loadCategorySource(catalog, definition, report);
   }

   public YamlConfiguration loadYamlConfiguration(File file, String fileLabel, ShopLoadReport report) {
      YamlLoader.Result result = YamlLoader.load(file);
      for(String warning : result.getWarnings()) {
         report.warn(fileLabel, warning);
      }
      if (!result.hasConfiguration()) {
         report.error(fileLabel, result.getError());
         return null;
      }

      return result.getConfiguration();
   }

   /**
    * Builds the shop catalog. Category files under shops/categories are
    * auto-discovered; the main menu decides which are visible.
    */
   private ShopCatalog buildShopCatalog(ShopLoadReport report) {
      File shopsDirectory = this.getShopsDirectory();
      ShopCatalog catalog = new ShopCatalog(shopsDirectory, SINGLE_SHOP_MAIN_MENU);

      List<ShopCategoryDefinition> categories = new ArrayList<ShopCategoryDefinition>();
      File categoriesDirectory = new File(shopsDirectory, SINGLE_SHOP_CATEGORIES);
      File[] categoryFiles = categoriesDirectory.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (categoryFiles != null) {
         Arrays.sort(categoryFiles, Comparator.comparing(File::getName));
         Set<String> seenFiles = new HashSet<String>();
         for (File categoryFile : categoryFiles) {
            String relativeFilePath = SINGLE_SHOP_CATEGORIES + "/" + categoryFile.getName();
            if (!seenFiles.add(relativeFilePath.toLowerCase(Locale.ROOT))) {
               report.warn(SINGLE_SHOP_CATEGORIES, "duplicate category file '" + relativeFilePath + "' was ignored.");
               continue;
            }

            String categoryId = categoryFile.getName().substring(0, categoryFile.getName().length() - 4);
            categories.add(new ShopCategoryDefinition(categoryId, relativeFilePath, categoryFile, Collections.<String>emptyList(), Collections.<String>emptyList()));
         }
      }

      catalog.replaceCategoryDefinitions(categories);

      if (catalog.getMainFile().isFile()) {
         YamlConfiguration mainMenuYaml = this.loadYamlConfiguration(catalog.getMainFile(), catalog.getFileLabel(), report);
         if (mainMenuYaml != null) {
            this.validateRemovedMainMenuKeys(mainMenuYaml, catalog.getFileLabel(), report);
            catalog.replaceCommandLabels(new LinkedHashSet<String>(this.readOpenCommands(mainMenuYaml, catalog.getFileLabel(), report)));
         }
      } else {
         report.error(SINGLE_SHOP_MAIN_MENU, "missing " + SINGLE_SHOP_MAIN_MENU + ".");
      }

      return catalog;
   }

   private ShopConfigSource loadCategorySource(ShopCatalog catalog, ShopCategoryDefinition definition, ShopLoadReport report) {
      String fileLabel = catalog.describeCategoryFile(definition.getRelativeFilePath());
      YamlConfiguration configuration = this.loadYamlConfiguration(definition.getFile(), fileLabel, report);
      if (configuration == null) {
         report.incrementSkippedShops();
         return null;
      }

      if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
         report.warn(fileLabel, "ignored category file because it does not use the shop menu format.");
         report.incrementSkippedShops();
         return null;
      }

      return new ShopConfigSource(definition.getFile(), fileLabel, "", configuration, definition.getId(), definition.getViewPermissions(), definition.getBuyPermissions());
   }

   private void validateRemovedMainMenuKeys(ConfigurationSection configuration, String fileLabel, ShopLoadReport report) {
      this.failIfPresent(configuration, fileLabel, report, "currencies");
      this.failIfPresent(configuration, fileLabel, report, "amount-selector", "amount_selector");
      this.failIfPresent(configuration, fileLabel, report, "bulk-buy", "bulk_buy");
      this.failIfPresent(configuration, fileLabel, report, "bulk-sell", "bulk_sell");
      this.failIfPresent(configuration, fileLabel, report, "purchase-confirmation", "purchase_confirmation");
   }

   private void failIfPresent(ConfigurationSection configuration, String fileLabel, ShopLoadReport report, String... keys) {
      if (configuration == null || keys == null) {
         return;
      }

      for(String key : keys) {
         if (key != null && configuration.isSet(key)) {
            report.error(fileLabel, "'" + key + "' is no longer a main menu key. Currency providers are configured in currency.yml; category scoping uses the 'currencies' key in the category file.");
         }
      }
   }

   private void ensureSharedMenuDefaults(File shopsDirectory) {
      File sharedMenusDirectory = new File(shopsDirectory, SHARED_MENUS_DIRECTORY);
      FileUtils.mkdir(sharedMenusDirectory);
      this.copyBundledResource("shops/shared_menus/amount-selectors/default.yml", new File(sharedMenusDirectory, "amount-selectors/default.yml"));
      this.copyBundledResource("shops/shared_menus/bulk-buy/default.yml", new File(sharedMenusDirectory, "bulk-buy/default.yml"));
      this.copyBundledResource("shops/shared_menus/bulk-sell/default.yml", new File(sharedMenusDirectory, "bulk-sell/default.yml"));
      this.copyBundledResource("shops/shared_menus/purchase-confirmation/default.yml", new File(sharedMenusDirectory, "purchase-confirmation/default.yml"));
   }

   private void copyBundledResource(String resourcePath, File targetFile) {
      if (targetFile.exists()) {
         return;
      }

      if (this.main.getResource(resourcePath) == null) {
         this.main.warning("Warning: bundled default resource missing: " + resourcePath);
         return;
      }

      File parentDirectory = targetFile.getParentFile();
      if (parentDirectory != null && !parentDirectory.exists()) {
         FileUtils.mkdir(parentDirectory);
      }

      FileUtils.copy(this.main.getResource(resourcePath), targetFile);
   }

   private File getShopsDirectory() {
      return new File(this.main.getDataFolder(), SHOPS_DIRECTORY);
   }

   private List<String> readOpenCommands(ConfigurationSection configuration, String fileLabel, ShopLoadReport report) {
      Set<String> commands = new LinkedHashSet<String>();
      String single = trimToNull(configuration.getString("open_command"));
      List<String> list = configuration.getStringList("open_commands");
      if (single != null && list != null && !list.isEmpty()) {
         report.error(fileLabel, "use either open_command or open_commands, not both.");
         return Collections.emptyList();
      }

      if (single != null) {
         commands.add(normalizeCommand(single));
      }

      if (list != null) {
         for(String value : list) {
            String normalized = normalizeCommand(value);
            if (normalized.isEmpty()) {
               report.error(fileLabel, "open command entries must not be empty.");
            } else {
               commands.add(normalized);
            }
         }
      }

      return new ArrayList<String>(commands);
   }

   public String readSharedMenuFileName(String family) {
      if (this.main.getConfigGuiSettings() == null || this.main.getConfigGuiSettings().getConfig() == null) {
         return "default.yml";
      }

      ConfigurationSection defaults = this.main.getConfigGuiSettings().getConfig().getConfigurationSection("shared-menu-defaults");
      if (defaults == null) {
         return "default.yml";
      }

      String fallback = trimToNull(defaults.getString(family));
      return fallback == null || fallback.trim().isEmpty() || !isSharedMenuFileName(fallback) ? "default.yml" : fallback.trim();
   }

   private static boolean isSharedMenuFileName(String value) {
      if (value == null || value.trim().isEmpty()) {
         return false;
      }

      String normalized = value.trim();
      return !normalized.contains("/") && !normalized.contains("\\") && !normalized.contains("..") && normalized.toLowerCase(Locale.ROOT).endsWith(".yml");
   }

   private static String trimToNull(String value) {
      return value == null || value.trim().isEmpty() ? null : value.trim();
   }

   private static String normalizeCommand(String command) {
      if (command == null) {
         return "";
      }

      String normalized = command.trim().toLowerCase(Locale.ROOT);
      if (normalized.startsWith("/")) {
         normalized = normalized.substring(1).trim();
      }

      return normalized.replaceAll("\\s+", " ");
   }
}
