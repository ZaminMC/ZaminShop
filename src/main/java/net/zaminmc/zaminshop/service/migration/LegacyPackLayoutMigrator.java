package net.zaminmc.zaminshop.service.migration;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.ShopCategoryDefinition;
import net.zaminmc.zaminshop.util.FileUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Converts legacy multi-shop-pack data folders to the single-shop layout.
 *
 * Legacy layout: {@code shops_registration.yml} plus {@code shops/packs/<folder>}
 * trees. Single-shop layout: {@code shops/menus/shop-main.yml} plus
 * {@code shops/categories/<id>.yml}.
 *
 * Guarantees:
 * - The original files are copied into {@code migration-backup/} before anything
 *   is moved or written.
 * - Category files from every enabled pack are converted; the first pack
 *   (alphabetical) provides the main menu.
 * - Colliding category file names get a numeric suffix instead of overwriting.
 * - Converted files are rewritten through YamlConfiguration, which drops YAML
 *   comments; the untouched originals remain in the backup.
 * - After conversion the legacy registration file and packs folder are moved
 *   into the backup, so running the migrator twice is a no-op.
 */
public class LegacyPackLayoutMigrator {
   private static final String LEGACY_PACKS_DIRECTORY = "packs";
   private static final String LEGACY_REGISTRATION_FILE = "shops_registration.yml";
   private static final String SINGLE_SHOP_MAIN_MENU = "menus/shop-main.yml";
   private static final String SINGLE_SHOP_CATEGORIES = "categories";
   private static final String BACKUP_ROOT = "migration-backup";

   private final ZaminShopPlugin plugin;
   private boolean migratedThisRun;
   private final List<String> migrationNotes = new ArrayList<String>();
   private final List<String> migrationWarnings = new ArrayList<String>();

   public LegacyPackLayoutMigrator(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   /** Whether a conversion was performed during this runtime. */
   public boolean hasMigratedThisRun() {
      return this.migratedThisRun;
   }

   public List<String> getMigrationNotes() {
      return this.migrationNotes;
   }

   public List<String> getMigrationWarnings() {
      return this.migrationWarnings;
   }

   public boolean migrateIfNeeded(File shopsDirectory) {
      File packsDirectory = new File(shopsDirectory, LEGACY_PACKS_DIRECTORY);
      File registrationFile = new File(this.plugin.getDataFolder(), LEGACY_REGISTRATION_FILE);
      if (!packsDirectory.isDirectory() || !registrationFile.isFile()) {
         return false;
      }

      this.plugin.getLogger().info("Legacy shop pack layout detected. Converting to the single-shop layout; originals are backed up under " + BACKUP_ROOT + "/.");

      File backupDirectory = this.createBackupDirectory();
      if (backupDirectory == null) {
         this.plugin.getLogger().severe("Could not create the migration backup directory. The legacy layout is left untouched; the single-shop layout was not applied.");
         return false;
      }

      try {
         this.copyToBackup(registrationFile, new File(backupDirectory, LEGACY_REGISTRATION_FILE));
         this.copyTree(packsDirectory.toPath(), new File(backupDirectory, LEGACY_PACKS_DIRECTORY).toPath());
      } catch (IOException exception) {
         this.plugin.getLogger().severe("Backing up the legacy shop packs failed: " + exception.getMessage() + ". The legacy layout is left untouched.");
         return false;
      }

      List<ConvertedPack> packs = this.readRegistryPacks(registrationFile, backupDirectory);
      if (packs.isEmpty()) {
         this.plugin.getLogger().warning("No enabled shop packs were found in " + LEGACY_REGISTRATION_FILE + "; nothing to convert. The legacy files were left in place.");
         return false;
      }

      boolean allConverted = true;
      for (ConvertedPack pack : packs) {
         allConverted &= this.convertPack(pack, shopsDirectory);
      }

      if (!allConverted) {
         this.plugin.getLogger().severe("Some category files could not be converted. The legacy layout is kept; fix the reported problems and restart to retry.");
         return false;
      }

      // Only remove the legacy files after every category converted successfully.
      try {
         Files.move(registrationFile.toPath(), new File(backupDirectory, LEGACY_REGISTRATION_FILE).toPath(), StandardCopyOption.REPLACE_EXISTING);
         moveTree(packsDirectory.toPath(), new File(backupDirectory, LEGACY_PACKS_DIRECTORY).toPath());
      } catch (IOException exception) {
         this.plugin.getLogger().severe("Converted successfully, but moving the legacy files into the backup failed: " + exception.getMessage() + ". Remove shops_registration.yml and shops/packs manually once verified.");
         return false;
      }

      this.migratedThisRun = true;
      this.plugin.getLogger().info("Shop pack migration complete: " + this.migrationNotes.size() + " categories converted. Backup: " + backupDirectory.getPath());
      for (String warning : this.migrationWarnings) {
         this.plugin.getLogger().warning(warning);
      }
      for (String note : this.migrationNotes) {
         this.plugin.getLogger().info(note);
      }
      return true;
   }

   private File createBackupDirectory() {
      String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date());
      File backupDirectory = new File(this.plugin.getDataFolder(), BACKUP_ROOT + "/legacy-packs-" + stamp);
      FileUtils.mkdir(backupDirectory);
      return backupDirectory.isDirectory() ? backupDirectory : null;
   }

   private List<ConvertedPack> readRegistryPacks(File registrationFile, File backupDirectory) {
      List<ConvertedPack> packs = new ArrayList<ConvertedPack>();
      YamlConfiguration registry = YamlConfiguration.loadConfiguration(registrationFile);
      ConfigurationSection packsSection = registry.getConfigurationSection("shop-packs");
      if (packsSection == null) {
         this.migrationWarnings.add(LEGACY_REGISTRATION_FILE + " has no shop-packs section.");
         return packs;
      }

      List<String> packIds = new ArrayList<String>(packsSection.getKeys(false));
      packIds.sort(String.CASE_INSENSITIVE_ORDER);
      for (String packId : packIds) {
         ConfigurationSection packSection = packsSection.getConfigurationSection(packId);
         if (packSection == null || !packSection.getBoolean("enabled", true)) {
            continue;
         }

         String folderName = packSection.getString("folder");
         String mainMenuPath = packSection.getString("main-menu");
         if (folderName == null || folderName.trim().isEmpty() || mainMenuPath == null || mainMenuPath.trim().isEmpty()) {
            this.migrationWarnings.add("Pack '" + packId + "' has no folder or main-menu entry and was skipped.");
            continue;
         }

         File packFolder = new File(new File(this.plugin.getDataFolder(), "shops/" + LEGACY_PACKS_DIRECTORY), folderName.trim());
         if (!packFolder.isDirectory()) {
            this.migrationWarnings.add("Pack '" + packId + "' folder '" + folderName + "' was not found and was skipped.");
            continue;
         }

         List<String> currencyProviderIds = normalizeProviderIds(packSection.getStringList("currencies"));
         List<ConvertedCategory> categories = this.readPackCategories(packId, packSection, packFolder);
         packs.add(new ConvertedPack(packId, packFolder, new File(packFolder, mainMenuPath.trim()), currencyProviderIds, categories));
      }

      return packs;
   }

   private List<ConvertedCategory> readPackCategories(String packId, ConfigurationSection packSection, File packFolder) {
      List<ConvertedCategory> categories = new ArrayList<ConvertedCategory>();
      ConfigurationSection categoriesSection = packSection.getConfigurationSection("categories");
      if (categoriesSection == null) {
         this.migrationWarnings.add("Pack '" + packId + "' has no categories section.");
         return categories;
      }

      List<String> categoryIds = new ArrayList<String>(categoriesSection.getKeys(false));
      categoryIds.sort(String.CASE_INSENSITIVE_ORDER);
      for (String categoryId : categoryIds) {
         ConfigurationSection categorySection = categoriesSection.getConfigurationSection(categoryId);
         if (categorySection == null) {
            continue;
         }

         String relativeFilePath = categorySection.getString("file");
         if (relativeFilePath == null || relativeFilePath.trim().isEmpty()) {
            this.migrationWarnings.add("Pack '" + packId + "' category '" + categoryId + "' has no file entry and was skipped.");
            continue;
         }

         File categoryFile = new File(packFolder, relativeFilePath.trim());
         if (!categoryFile.isFile()) {
            this.migrationWarnings.add("Pack '" + packId + "' category '" + categoryId + "' file '" + relativeFilePath + "' was not found and was skipped.");
            continue;
         }

         categories.add(new ConvertedCategory(categoryId, categoryFile,
            this.readCategoryPermissions(categorySection)));
      }

      return categories;
   }

   private List<String> readCategoryPermissions(ConfigurationSection categorySection) {
      String compact = trimToNull(categorySection.getString("permission"));
      if (compact != null) {
         List<String> permissions = new ArrayList<String>();
         permissions.add(compact);
         return permissions;
      }

      List<String> permissions = new ArrayList<String>();
      String view = trimToNull(categorySection.getString("view-permission"));
      if (view != null) {
         permissions.add(view);
      }
      return permissions;
   }

   private boolean convertPack(ConvertedPack pack, File shopsDirectory) {
      boolean success = true;

      File mainMenuTarget = new File(shopsDirectory, SINGLE_SHOP_MAIN_MENU);
      if (!mainMenuTarget.isFile()) {
         success &= this.copyFile(pack.mainMenuFile, mainMenuTarget);
         if (success) {
            this.migrationNotes.add("Main menu of pack '" + pack.id + "' became shops/" + SINGLE_SHOP_MAIN_MENU + ".");
         }
      }

      File categoriesDirectory = new File(shopsDirectory, SINGLE_SHOP_CATEGORIES);
      FileUtils.mkdir(categoriesDirectory);
      for (ConvertedCategory category : pack.categories) {
         File target = this.nextFreeCategoryFile(categoriesDirectory, pack.id, category.id);
         if (!this.convertCategoryFile(pack, category, target)) {
            success = false;
            continue;
         }

         this.migrationNotes.add("Category '" + category.id + "' of pack '" + pack.id + "' became shops/categories/" + target.getName() + ".");
      }

      return success;
   }

   private File nextFreeCategoryFile(File categoriesDirectory, String packId, String categoryId) {
      String baseName = (packId + "-" + categoryId).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\-_.]", "-");
      File target = new File(categoriesDirectory, baseName + ".yml");
      int suffix = 2;
      while (target.exists()) {
         target = new File(categoriesDirectory, baseName + "-" + suffix + ".yml");
         suffix++;
      }

      return target;
   }

   private boolean convertCategoryFile(ConvertedPack pack, ConvertedCategory category, File target) {
      YamlConfiguration configuration = YamlConfiguration.loadConfiguration(category.file);
      if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
         this.migrationWarnings.add("Category '" + category.id + "' of pack '" + pack.id + "' does not use the shop menu format and was not converted.");
         return false;
      }

      if (!pack.currencyProviderIds.isEmpty()) {
         configuration.set("currencies", pack.currencyProviderIds);
      }

      if (!category.viewPermissions.isEmpty() && !configuration.isSet("view-permission") && !configuration.isSet("permission")) {
         configuration.set("view-permission", category.viewPermissions.get(0));
      }

      try {
         configuration.save(target);
      } catch (IOException exception) {
         this.migrationWarnings.add("Could not write " + target.getName() + ": " + exception.getMessage());
         return false;
      }

      return true;
   }

   private List<String> normalizeProviderIds(List<String> configured) {
      List<String> result = new ArrayList<String>();
      if (configured == null) {
         return result;
      }

      for (String providerId : configured) {
         if (providerId == null || providerId.trim().isEmpty()) {
            continue;
         }

         String normalized = providerId.trim().toLowerCase(Locale.ROOT).replace('_', '-');
         if (!result.contains(normalized)) {
            result.add(normalized);
         }
      }

      return result;
   }

   /** Copies one file into the single-shop layout; returns false when the copy failed. */
   private boolean copyFile(File source, File target) {
      if (source == null || !source.isFile()) {
         return false;
      }

      try {
         FileUtils.mkdir(target.getParentFile());
         try (InputStream input = new FileInputStream(source)) {
            FileUtils.copy(input, target);
         }
         return true;
      } catch (IOException exception) {
         this.migrationWarnings.add("Could not copy " + source.getName() + ": " + exception.getMessage());
         return false;
      }
   }

   private void copyToBackup(File source, File target) throws IOException {
      FileUtils.mkdir(target.getParentFile());
      try (InputStream input = new FileInputStream(source)) {
         FileUtils.copy(input, target);
      }
   }

   private void copyTree(Path source, Path target) throws IOException {
      FileUtils.mkdir(target.toFile());
      try (Stream<Path> paths = Files.walk(source)) {
         for (Path path : paths.sorted().collect(java.util.stream.Collectors.toList())) {
            Path relative = source.relativize(path);
            Path destination = target.resolve(relative);
            if (path.toFile().isDirectory()) {
               FileUtils.mkdir(destination.toFile());
            } else {
               FileUtils.mkdir(destination.getParent().toFile());
               Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
            }
         }
      }
   }

   private static void moveTree(Path source, Path target) throws IOException {
      FileUtils.mkdir(target.getParent() == null ? target.toFile() : target.getParent().toFile());
      Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
   }

   private static String trimToNull(String value) {
      return value == null || value.trim().isEmpty() ? null : value.trim();
   }

   private static final class ConvertedPack {
      private final String id;
      private final File folder;
      private final File mainMenuFile;
      private final List<String> currencyProviderIds;
      private final List<ConvertedCategory> categories;

      private ConvertedPack(String id, File folder, File mainMenuFile, List<String> currencyProviderIds, List<ConvertedCategory> categories) {
         this.id = id;
         this.folder = folder;
         this.mainMenuFile = mainMenuFile;
         this.currencyProviderIds = currencyProviderIds;
         this.categories = categories;
      }
   }

   private static final class ConvertedCategory {
      private final String id;
      private final File file;
      private final List<String> viewPermissions;

      private ConvertedCategory(String id, File file, List<String> viewPermissions) {
         this.id = id;
         this.file = file;
         this.viewPermissions = viewPermissions;
      }
   }
}
