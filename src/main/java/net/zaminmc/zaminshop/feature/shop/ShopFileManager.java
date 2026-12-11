package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.util.FileUtils;
import java.io.File;
import java.nio.file.Path;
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

public class ShopFileManager {
   private static final String SHOPS_DIRECTORY = "shops";
   private static final String PACKS_DIRECTORY = "packs";
   private static final String REGISTRATION_FILE = "shops_registration.yml";
   private static final String DEFAULT_PACK_FOLDER = "survival_shop";
   private static final String DEFAULT_MAIN_MENU_FILE = "main.yml";
   private static final String SHARED_MENUS_DIRECTORY = "shared_menus";
   private static final String BUNDLED_PACK_MAIN = "shops/packs/survival_shop/main.yml";
   // Single-shop layout: one shop menu plus one file per category directly under shops/.
   public static final String SINGLE_SHOP_MAIN_MENU = "main-menu.yml";
   public static final String SINGLE_SHOP_CATEGORIES = "categories";
   public static final String DEFAULT_PACK_ID = "default";
   private static final String BUNDLED_SINGLE_SHOP_MAIN = "shops/main-menu.yml";
   private static final String[] BUNDLED_CATEGORY_FILES = new String[]{"building_blocks.yml", "colorful_blocks.yml", "food.yml", "minerals.yml", "miscellaneous.yml", "mob_drops.yml", "redstone_items.yml", "spawners.yml"};
   private static final String[] DEFAULT_CATEGORY_FILES = new String[]{"building_blocks.yml", "colorful_blocks.yml", "food.yml", "minerals.yml", "miscellaneous.yml", "mob_drops.yml", "redstone_items.yml", "spawners.yml"};
   private final ZaminShopPlugin main;

   public ShopFileManager(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   public void loadDefaultShopConfigs() {
      File shopsDirectory = this.getShopsDirectory();
      if (!shopsDirectory.exists()) {
         FileUtils.mkdir(shopsDirectory);
      }

      this.ensureSharedMenuDefaults(shopsDirectory);

      if (this.usesLegacyPackLayout(shopsDirectory)) {
         // Existing multi-pack servers keep their layout; the single-shop files
         // are only seeded for fresh installs and legacy-free data folders.
         File packsDirectory = new File(shopsDirectory, PACKS_DIRECTORY);
         if (!packsDirectory.exists()) {
            FileUtils.mkdir(packsDirectory);
         }

         this.ensureRegistryDefault();
         File defaultPackDirectory = new File(packsDirectory, DEFAULT_PACK_FOLDER);
         if (!defaultPackDirectory.exists()) {
            this.copyDefaultShopPack(defaultPackDirectory, DEFAULT_MAIN_MENU_FILE);
         }
         return;
      }

      this.copySingleShopDefaults(shopsDirectory);
   }

   /**
    * Whether the data folder still uses the old multi-pack layout. Detected by
    * an existing packs folder plus registration file while no single-shop menu
    * has been created yet.
    */
   private boolean usesLegacyPackLayout(File shopsDirectory) {
      return new File(shopsDirectory, PACKS_DIRECTORY).isDirectory()
         && this.getRegistryFile().isFile()
         && !new File(shopsDirectory, SINGLE_SHOP_MAIN_MENU).isFile();
   }

   private boolean isSingleShopLayout(File shopsDirectory) {
      return new File(shopsDirectory, SINGLE_SHOP_MAIN_MENU).isFile()
         || new File(shopsDirectory, SINGLE_SHOP_CATEGORIES).isDirectory();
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

   public List<ShopPackDefinition> getShopPacks() {
      return this.getShopPacks(new ShopLoadReport());
   }

   public List<ShopPackDefinition> getShopPacks(ShopLoadReport report) {
      if (report == null) {
         report = new ShopLoadReport();
      }

      if (this.isSingleShopLayout(this.getShopsDirectory())) {
         ShopPackDefinition defaultPack = this.buildDefaultShopPack(report);
         return defaultPack == null ? Collections.emptyList() : Collections.singletonList(defaultPack);
      }

      File registryFile = this.getRegistryFile();
      if (!registryFile.isFile()) {
         report.error(REGISTRATION_FILE, "missing " + REGISTRATION_FILE + ".");
         return Collections.emptyList();
      }

      YamlConfiguration registryYaml = this.loadYamlConfiguration(registryFile, REGISTRATION_FILE, report);
      if (registryYaml == null) {
         return Collections.emptyList();
      }

      ConfigurationSection packsSection = registryYaml.getConfigurationSection("shop-packs");
      if (packsSection == null) {
         report.error(REGISTRATION_FILE, "missing shop-packs section.");
         return Collections.emptyList();
      }

      List<ShopPackDefinition> packs = new ArrayList<ShopPackDefinition>();
      Set<String> seenPackIds = new LinkedHashSet<String>();
      for(String packId : packsSection.getKeys(false)) {
         if (packId == null || packId.trim().isEmpty()) {
            report.error(REGISTRATION_FILE + " -> shop-packs", "pack ids must not be empty.");
            continue;
         }

         String normalizedPackId = packId.trim().toLowerCase(Locale.ROOT);
         if (!seenPackIds.add(normalizedPackId)) {
            report.error(REGISTRATION_FILE + " -> shop-packs." + packId, "duplicate pack id '" + packId + "'.");
            continue;
         }

         ConfigurationSection packSection = packsSection.getConfigurationSection(packId);
         if (packSection == null) {
            report.error(REGISTRATION_FILE + " -> shop-packs." + packId, "pack entry must be a configuration section.");
            continue;
         }

         if (!packSection.getBoolean("enabled", true)) {
            continue;
         }

         ShopPackDefinition definition = this.readPackDefinition(packId, packSection, report);
         if (definition != null) {
            packs.add(definition);
         }
      }

      return packs;
   }

   public List<ShopConfigSource> getShopSources() {
      return this.getShopSources(new ShopLoadReport());
   }

   public List<ShopConfigSource> getShopSources(ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<ShopConfigSource>();
      for(ShopPackDefinition pack : this.getShopPacks(report)) {
         sources.addAll(this.getCategorySources(pack, report));
      }
      return sources;
   }

   public ShopConfigSource getShopSource(String shopId) {
      for(ShopConfigSource source : this.getShopSources()) {
         if (source.getShopId().equalsIgnoreCase(shopId)) {
            return source;
         }
      }
      return null;
   }

   public List<ShopMenuSource> getShopMenuSources(ShopLoadReport report) {
      List<ShopMenuSource> sources = new ArrayList<ShopMenuSource>();
      for(ShopPackDefinition pack : this.getShopPacks(report)) {
         ShopMenuSource source = this.getShopMenuSource(pack.getId(), report);
         if (source != null) {
            sources.add(source);
         }
      }
      return sources;
   }

   public ShopPackDefinition getShopPack(String packId, ShopLoadReport report) {
      if (packId == null || packId.trim().isEmpty()) {
         return null;
      }

      for(ShopPackDefinition pack : this.getShopPacks(report)) {
         if (pack.getId().equalsIgnoreCase(packId)) {
            return pack;
         }
      }

      return null;
   }

   public ShopMenuSource getShopMenuSource(String packId, ShopLoadReport report) {
      ShopPackDefinition pack = this.getShopPack(packId, report);
      if (pack == null) {
         return null;
      }

      String fileLabel = this.describePackMain(pack);
      YamlConfiguration configuration = this.loadYamlConfiguration(pack.getMainFile(), fileLabel, report);
      if (configuration == null) {
         return null;
      }

      if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
         report.warn(fileLabel, "ignored shop pack main menu because it does not use the menu format.");
         return null;
      }

      this.validateRemovedPackRuntimeKeys(configuration, fileLabel, report);
      return new ShopMenuSource(pack, fileLabel, configuration);
   }

   public List<ShopConfigSource> getCategorySources(ShopPackDefinition pack, ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<ShopConfigSource>();
      if (pack == null) {
         return sources;
      }

      Set<String> seenShopIds = new LinkedHashSet<String>();
      Set<String> seenResolvedFiles = new LinkedHashSet<String>();
      for(ShopCategoryDefinition definition : pack.getCategoryDefinitions()) {
         if (definition == null) {
            continue;
         }

         String normalizedCategoryId = definition.getId().toLowerCase(Locale.ROOT);
         if (!seenShopIds.add(normalizedCategoryId)) {
            report.error(REGISTRATION_FILE + " -> shop-packs." + pack.getId() + ".categories." + definition.getId(), "duplicate category id '" + definition.getId() + "'.");
            continue;
         }

         String normalizedPath = definition.getFile().toPath().normalize().toString().toLowerCase(Locale.ROOT);
         if (!seenResolvedFiles.add(normalizedPath)) {
            report.error(REGISTRATION_FILE + " -> shop-packs." + pack.getId() + ".categories." + definition.getId(), "duplicate category file '" + definition.getRelativeFilePath() + "'.");
            continue;
         }

         ShopConfigSource source = this.loadCategorySource(pack, definition, report);
         if (source != null) {
            sources.add(source);
         }
      }

      return sources;
   }

   public ShopConfigSource getCategorySource(String packId, String categoryId, ShopLoadReport report) {
      ShopPackDefinition pack = this.getShopPack(packId, report);
      if (pack == null || categoryId == null || categoryId.trim().isEmpty()) {
         return null;
      }

      ShopCategoryDefinition definition = pack.getCategoryDefinition(categoryId);
      return definition == null ? null : this.loadCategorySource(pack, definition, report);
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
    * Builds the one shop pack backing the single-shop layout. Category files
    * under shops/categories are auto-discovered; the main menu decides which
    * are visible.
    */
   private ShopPackDefinition buildDefaultShopPack(ShopLoadReport report) {
      File shopsDirectory = this.getShopsDirectory();
      ShopPackDefinition pack = new ShopPackDefinition(DEFAULT_PACK_ID, "ZaminShop", SHOPS_DIRECTORY, SINGLE_SHOP_MAIN_MENU, shopsDirectory);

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

      pack.replaceCategoryDefinitions(categories);

      if (pack.getMainFile().isFile()) {
         YamlConfiguration mainMenuYaml = this.loadYamlConfiguration(pack.getMainFile(), this.describePackMain(pack), report);
         if (mainMenuYaml != null) {
            this.validateRemovedPackRuntimeKeys(mainMenuYaml, this.describePackMain(pack), report);
            pack.replaceCommandLabels(new LinkedHashSet<String>(this.readOpenCommands(mainMenuYaml, this.describePackMain(pack), report)));
         }
      } else {
         report.error(SINGLE_SHOP_MAIN_MENU, "missing " + SINGLE_SHOP_MAIN_MENU + ". Create it or restore the legacy shops_registration.yml layout.");
      }

      return pack;
   }

   private ShopPackDefinition readPackDefinition(String packId, ConfigurationSection packSection, ShopLoadReport report) {
      String registryBase = REGISTRATION_FILE + " -> shop-packs." + packId;
      String folderName = firstNonBlank(packSection.getString("folder"));
      if (folderName == null) {
         report.error(registryBase + ".folder", "missing folder.");
         return null;
      }

      File packFolder = this.resolvePackFolder(folderName.trim());
      if (!packFolder.isDirectory()) {
         report.error(registryBase + ".folder", "pack folder '" + folderName + "' was not found.");
         return null;
      }

      String mainMenuPath = firstNonBlank(packSection.getString("main-menu"));
      if (mainMenuPath == null) {
         report.error(registryBase + ".main-menu", "missing main-menu.");
         return null;
      }

      File mainMenuFile = this.resolveRelativeToPack(packFolder, mainMenuPath.trim(), registryBase + ".main-menu", report);
      if (mainMenuFile == null) {
         return null;
      }

      if (!mainMenuFile.isFile()) {
         report.error(registryBase + ".main-menu", "main menu file '" + mainMenuPath + "' was not found.");
         return null;
      }

      ShopPackDefinition definition = new ShopPackDefinition(packId, this.formatPackName(packId), folderName.trim(), relativizePackFile(packFolder, mainMenuFile), packFolder);
      definition.replaceCurrencyProviderIds(this.readCurrencyProviderIds(packSection, registryBase + ".currencies", report));
      definition.setAmountSelectorFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.AMOUNT_SELECTOR, registryBase + ".menus.amount-selector", report));
      definition.setBulkBuyFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.BULK_BUY, registryBase + ".menus.bulk-buy", report));
      definition.setBulkSellFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.BULK_SELL, registryBase + ".menus.bulk-sell", report));
      definition.setPurchaseConfirmationFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.PURCHASE_CONFIRMATION, registryBase + ".menus.purchase-confirmation", report));
      definition.replaceCategoryDefinitions(this.readCategoryDefinitions(definition, packSection.getConfigurationSection("categories"), report));

      YamlConfiguration mainMenuYaml = this.loadYamlConfiguration(mainMenuFile, this.describePackMain(definition), report);
      if (mainMenuYaml != null) {
         this.validateRemovedPackRuntimeKeys(mainMenuYaml, this.describePackMain(definition), report);
         definition.replaceCommandLabels(new LinkedHashSet<String>(this.readOpenCommands(mainMenuYaml, this.describePackMain(definition), report)));
      }

      return definition;
   }

   private List<ShopCategoryDefinition> readCategoryDefinitions(ShopPackDefinition pack, ConfigurationSection categoriesSection, ShopLoadReport report) {
      if (categoriesSection == null) {
         report.error(REGISTRATION_FILE + " -> shop-packs." + pack.getId() + ".categories", "missing categories section.");
         return Collections.emptyList();
      }

      List<ShopCategoryDefinition> definitions = new ArrayList<ShopCategoryDefinition>();
      for(String categoryId : categoriesSection.getKeys(false)) {
         String basePath = REGISTRATION_FILE + " -> shop-packs." + pack.getId() + ".categories." + categoryId;
         ConfigurationSection categorySection = categoriesSection.getConfigurationSection(categoryId);
         if (categorySection == null) {
            report.error(basePath, "category entry must be a configuration section.");
            continue;
         }

         String relativeFilePath = firstNonBlank(categorySection.getString("file"));
         if (relativeFilePath == null) {
            report.error(basePath + ".file", "missing file.");
            continue;
         }

         File categoryFile = this.resolveRelativeToPack(pack.getFolder(), relativeFilePath.trim(), basePath + ".file", report);
         if (categoryFile == null) {
            continue;
         }

         if (!categoryFile.isFile()) {
            report.error(basePath + ".file", "category file '" + relativeFilePath + "' was not found.");
            continue;
         }

         PermissionConfig permissionConfig = this.readCategoryPermissions(categorySection, basePath, report);
         definitions.add(new ShopCategoryDefinition(categoryId, relativeFilePath.trim(), categoryFile, permissionConfig.viewPermissions, permissionConfig.buyPermissions));
      }

      return definitions;
   }

   private PermissionConfig readCategoryPermissions(ConfigurationSection categorySection, String basePath, ShopLoadReport report) {
      String compactPermission = trimToNull(categorySection.getString("permission"));
      String viewPermission = trimToNull(categorySection.getString("view-permission"));
      String buyPermission = trimToNull(categorySection.getString("buy-permission"));
      if (compactPermission != null && (viewPermission != null || buyPermission != null)) {
         report.error(basePath, "define either permission or view-permission/buy-permission, not both.");
         return new PermissionConfig(Collections.singletonList(compactPermission), Collections.singletonList(compactPermission));
      }

      if (compactPermission != null) {
         List<String> permissions = Collections.singletonList(compactPermission);
         return new PermissionConfig(permissions, permissions);
      }

      return new PermissionConfig(singlePermissionList(viewPermission), singlePermissionList(buyPermission));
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

   private ShopConfigSource loadCategorySource(ShopPackDefinition pack, ShopCategoryDefinition definition, ShopLoadReport report) {
      String fileLabel = this.describeCategoryFile(pack, definition);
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

      String scopedShopId = pack.getId() + ":" + definition.getId();
      return new ShopConfigSource(definition.getFile(), fileLabel, "", configuration, scopedShopId, pack.getId(), definition.getId(), definition.getViewPermissions(), definition.getBuyPermissions());
   }

   private void validateRemovedPackRuntimeKeys(ConfigurationSection configuration, String fileLabel, ShopLoadReport report) {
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
            report.error(fileLabel, "'" + key + "' now belongs in " + REGISTRATION_FILE + ".");
         }
      }
   }

   private void ensureRegistryDefault() {
      this.copyBundledResource(REGISTRATION_FILE, new File(this.main.getDataFolder(), REGISTRATION_FILE));
   }

   private void copyDefaultShopPack(File packDirectory, String mainFileName) {
      File categoriesDirectory = new File(packDirectory, "categories");
      if (!packDirectory.exists()) {
         FileUtils.mkdir(packDirectory);
      }
      if (!categoriesDirectory.exists()) {
         FileUtils.mkdir(categoriesDirectory);
      }

      this.copyBundledResource(BUNDLED_PACK_MAIN, new File(packDirectory, mainFileName));
      for(String categoryFileName : DEFAULT_CATEGORY_FILES) {
         this.copyBundledResource("shops/packs/survival_shop/categories/" + categoryFileName, new File(categoriesDirectory, categoryFileName));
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

   private File getPacksRoot(File shopsDirectory) {
      return new File(shopsDirectory, PACKS_DIRECTORY);
   }

   private File getRegistryFile() {
      return new File(this.main.getDataFolder(), REGISTRATION_FILE);
   }

   private File resolvePackFolder(String folderName) {
      return new File(this.getPacksRoot(this.getShopsDirectory()), folderName);
   }

   private File resolveRelativeToPack(File packFolder, String relativePath, String configPath, ShopLoadReport report) {
      if (relativePath == null || relativePath.trim().isEmpty()) {
         report.error(configPath, "path must not be empty.");
         return null;
      }

      String normalizedInput = relativePath.trim().replace('\\', '/');
      if (normalizedInput.startsWith("/") || normalizedInput.contains("..")) {
         report.error(configPath, "path traversal is not allowed.");
         return null;
      }

      Path root = packFolder.toPath().toAbsolutePath().normalize();
      Path resolved = root.resolve(normalizedInput).normalize();
      if (!resolved.startsWith(root)) {
         report.error(configPath, "path traversal is not allowed.");
         return null;
      }

      return resolved.toFile();
   }

   private String describePackMain(ShopPackDefinition pack) {
      return "shops/packs/" + pack.getFolderName() + "/" + pack.getMainFileName();
   }

   private String describeCategoryFile(ShopPackDefinition pack, ShopCategoryDefinition definition) {
      return "shops/packs/" + pack.getFolderName() + "/" + definition.getRelativeFilePath().replace('\\', '/');
   }

   private List<String> readCurrencyProviderIds(ConfigurationSection packSection, String path, ShopLoadReport report) {
      List<String> configured = packSection.getStringList("currencies");
      List<String> result = new ArrayList<String>();
      for(String providerId : configured) {
         if (providerId == null || providerId.trim().isEmpty()) {
            continue;
         }

         String normalized = providerId.trim().toLowerCase(Locale.ROOT).replace('_', '-');
         if (!Settings.currencyProviderTypes.containsKey(normalized)) {
            report.warn(path, "currency provider '" + providerId + "' is not enabled in currency.yml and will be ignored.");
         } else if (result.contains(normalized)) {
            report.warn(path, "duplicate currency provider '" + providerId + "' was ignored.");
         } else {
            result.add(normalized);
         }
      }
      return result;
   }

   private String readSharedMenuFileName(ConfigurationSection packSection, String key, String path, ShopLoadReport report) {
      String configured = firstNonBlank(packSection.getString("menus." + key));
      if (configured != null) {
         String trimmed = configured.trim();
         if (!isSharedMenuFileName(trimmed)) {
            report.error(path, "shared menu selection must be a single .yml file name.");
            return "default.yml";
         }
         return trimmed;
      }

      if (this.main.getConfigGuiSettings() == null || this.main.getConfigGuiSettings().getConfig() == null) {
         return "default.yml";
      }

      ConfigurationSection defaults = this.main.getConfigGuiSettings().getConfig().getConfigurationSection("shared-menu-defaults");
      if (defaults == null) {
         return "default.yml";
      }

      String fallback = firstNonBlank(defaults.getString(key));
      return fallback == null || fallback.trim().isEmpty() ? "default.yml" : fallback.trim();
   }

   private static boolean isSharedMenuFileName(String value) {
      if (value == null || value.trim().isEmpty()) {
         return false;
      }

      String normalized = value.trim();
      return !normalized.contains("/") && !normalized.contains("\\") && !normalized.contains("..") && normalized.toLowerCase(Locale.ROOT).endsWith(".yml");
   }

   private String formatPackName(String packId) {
      String[] words = packId.replace('-', ' ').replace('_', ' ').trim().split("\\s+");
      StringBuilder builder = new StringBuilder();
      for(String word : words) {
         if (word.isEmpty()) {
            continue;
         }

         if (builder.length() > 0) {
            builder.append(' ');
         }

         builder.append(Character.toUpperCase(word.charAt(0)));
         if (word.length() > 1) {
            builder.append(word.substring(1).toLowerCase(Locale.ROOT));
         }
      }

      return builder.toString();
   }

   private static String relativizePackFile(File packFolder, File file) {
      return packFolder.toPath().toAbsolutePath().normalize().relativize(file.toPath().toAbsolutePath().normalize()).toString().replace('\\', '/');
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }
      return null;
   }

   private static String trimToNull(String value) {
      return value == null || value.trim().isEmpty() ? null : value.trim();
   }

   private static List<String> singlePermissionList(String permission) {
      return permission == null ? Collections.<String>emptyList() : Collections.singletonList(permission);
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

   public static final class ShopMenuSource {
      private final ShopPackDefinition pack;
      private final String fileLabel;
      private final ConfigurationSection configuration;

      public ShopMenuSource(ShopPackDefinition pack, String fileLabel, ConfigurationSection configuration) {
         this.pack = pack;
         this.fileLabel = fileLabel;
         this.configuration = configuration;
      }

      public ShopPackDefinition getPack() {
         return this.pack;
      }

      public String getFileLabel() {
         return this.fileLabel;
      }

      public ConfigurationSection getConfiguration() {
         return this.configuration;
      }
   }

   private static final class PermissionConfig {
      private final List<String> viewPermissions;
      private final List<String> buyPermissions;

      private PermissionConfig(List<String> viewPermissions, List<String> buyPermissions) {
         this.viewPermissions = viewPermissions == null ? Collections.<String>emptyList() : viewPermissions;
         this.buyPermissions = buyPermissions == null ? Collections.<String>emptyList() : buyPermissions;
      }
   }
}
