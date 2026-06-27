package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.util.FileUtils;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class ShopFileManager {
   private static final String DEFAULT_PACK_FOLDER = "survival_shop";
   private static final String PACKS_DIRECTORY = "packs";
   private static final String SHOPS_DIRECTORY = "shops";
   private static final String BUNDLED_PACK_MAIN = "shops/packs/survival_shop/main.yml";
   private static final String SHARED_MENUS_DIRECTORY = "shared_menus";
   private static final String[] DEFAULT_CATEGORY_FILES = new String[]{"building_blocks.yml", "colorful_blocks.yml", "food.yml", "minerals.yml", "miscellaneous.yml", "mob_drops.yml", "redstone_items.yml", "spawners.yml"};
   private static final String PACK_MAIN_FILE = "main.yml";
   private final ZaminShopPlugin main;

   public ShopFileManager(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   public void loadDefaultShopConfigs() {
      File shopsDirectory = this.getShopsDirectory();
      if (!shopsDirectory.exists()) {
         FileUtils.mkdir(shopsDirectory);
      }

      File packsDirectory = new File(shopsDirectory, PACKS_DIRECTORY);
      if (!packsDirectory.exists()) {
         FileUtils.mkdir(packsDirectory);
      }
      this.ensureSharedMenuDefaults(shopsDirectory);

      if (!this.hasPackFolder(shopsDirectory)) {
         this.copyDefaultShopPack(new File(packsDirectory, DEFAULT_PACK_FOLDER), PACK_MAIN_FILE);
      }

   }

   public List<ShopPackDefinition> getShopPacks() {
      return this.getShopPacks(new ShopLoadReport());
   }

   public List<ShopPackDefinition> getShopPacks(ShopLoadReport report) {
      List<ShopPackDefinition> packs = new ArrayList<>();
      File shopsDirectory = this.getShopsDirectory();
      File packsRoot = this.getPacksRoot(shopsDirectory);
      File[] packFolders = packsRoot.listFiles(File::isDirectory);
      if (packFolders == null || packFolders.length == 0) {
         report.warn(this.directoryLabel() + "/packs", "no shop packs were found under plugins/ZaminShop/" + this.directoryLabel() + "/packs.");
         return Collections.emptyList();
      }

      Arrays.sort(packFolders, (left, right) -> left.getName().compareToIgnoreCase(right.getName()));
      for(File packFolder : packFolders) {
         File mainFile = new File(packFolder, PACK_MAIN_FILE);
         String fileLabel = this.describePackMain(packFolder, mainFile);
         if (!mainFile.isFile()) {
            report.warn(fileLabel, "shop pack folder is missing main.yml. Skipping pack.");
            continue;
         }

         YamlLoadAssistant.Result result = YamlLoadAssistant.load(mainFile);
         for(String warning : result.getWarnings()) {
            report.warn(fileLabel, warning);
         }
         if (!result.hasConfiguration()) {
            report.error(fileLabel, result.getError());
            continue;
         }

         ConfigurationSection packSection = result.getConfiguration();
         if (!packSection.getBoolean("enabled", true)) {
            report.info(fileLabel, "shop pack is disabled and will be ignored.");
            continue;
         }

         String packId = packFolder.getName();
         String packName = this.readPackDisplayName(packSection, packId);
         ShopPackDefinition definition = new ShopPackDefinition(packId, packName, packFolder.getName(), PACK_MAIN_FILE, packFolder);
         definition.replaceCurrencyProviderIds(this.readCurrencyProviderIds(packSection, fileLabel, report));
         definition.setAmountSelectorFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.AMOUNT_SELECTOR, fileLabel, report));
         definition.setBulkBuyFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.BULK_BUY, fileLabel, report));
         definition.setBulkSellFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.BULK_SELL, fileLabel, report));
         definition.setPurchaseConfirmationFileName(this.readSharedMenuFileName(packSection, ShopPackDefinition.PURCHASE_CONFIRMATION, fileLabel, report));
         packs.add(definition);
      }

      return packs;
   }

   public List<ShopConfigSource> getShopSources() {
      return this.getShopSources(new ShopLoadReport());
   }

   public List<ShopConfigSource> getShopSources(ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<>();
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
      List<ShopMenuSource> sources = new ArrayList<>();
      for(ShopPackDefinition pack : this.getShopPacks(report)) {
         String fileLabel = pack.getFileLabel();
         YamlConfiguration configuration = this.loadYamlConfiguration(pack.getMainFile(), fileLabel, report);
         if (configuration == null) {
            continue;
         }

         if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
            report.warn(fileLabel, "ignored shop pack main menu because it does not use the menu format.");
            continue;
         }

         sources.add(new ShopMenuSource(pack, fileLabel, configuration));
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
      String fileLabel = pack.getFileLabel();
      YamlConfiguration configuration = this.loadYamlConfiguration(pack.getMainFile(), fileLabel, report);
      if (configuration == null) {
         return null;
      }
      if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
         report.warn(fileLabel, "ignored shop pack main menu because it does not use the menu format.");
         return null;
      }
      return new ShopMenuSource(pack, fileLabel, configuration);
   }

   public List<ShopConfigSource> getCategorySources(ShopPackDefinition pack, ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<>();
      if (pack == null) {
         return sources;
      }

      File categoriesDirectory = pack.getCategoriesDirectory();
      if (!categoriesDirectory.isDirectory()) {
         report.warn(this.describePack(pack), "missing categories directory '" + categoriesDirectory.getPath().replace('\\', '/') + "'.");
         return sources;
      }

      File[] categoryFiles = categoriesDirectory.listFiles((directory, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (categoryFiles == null) {
         return sources;
      }

      Arrays.sort(categoryFiles, (left, right) -> left.getName().compareToIgnoreCase(right.getName()));
      for(File categoryFile : categoryFiles) {
         ShopConfigSource source = this.loadCategorySource(pack, categoryFile, report);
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

      File categoryFile = new File(pack.getCategoriesDirectory(), categoryId.trim() + ".yml");
      if (!categoryFile.isFile()) {
         return null;
      }
      return this.loadCategorySource(pack, categoryFile, report);
   }

   public YamlConfiguration loadYamlConfiguration(File file, String fileLabel, ShopLoadReport report) {
      YamlLoadAssistant.Result result = YamlLoadAssistant.load(file);
      for(String warning : result.getWarnings()) {
         report.warn(fileLabel, warning);
      }
      if (!result.hasConfiguration()) {
         report.error(fileLabel, result.getError());
         return null;
      }

      return result.getConfiguration();
   }

   private ShopConfigSource loadCategorySource(ShopPackDefinition pack, File categoryFile, ShopLoadReport report) {
      String fileLabel = this.describeCategoryFile(pack, categoryFile);
      YamlConfiguration configuration = this.loadYamlConfiguration(categoryFile, fileLabel, report);
      if (configuration == null) {
         report.incrementSkippedShops();
         return null;
      }

      if (!configuration.isSet("menu_title") && !configuration.isSet("items")) {
         report.warn(fileLabel, "ignored category file because it does not use the shop menu format.");
         report.incrementSkippedShops();
         return null;
      }

      String localShopId = categoryFile.getName().replaceFirst("(?i)\\.yml$", "");
      String scopedShopId = pack.getId() + ":" + localShopId;
      return new ShopConfigSource(categoryFile, fileLabel, "", configuration, scopedShopId, pack.getId(), localShopId);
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

   private String describePackMain(File packFolder, File mainFile) {
      String normalized = this.getShopsDirectory().toPath().relativize(mainFile.toPath()).toString().replace('\\', '/');
      return this.directoryLabel() + "/" + normalized;
   }

   private String describePack(ShopPackDefinition pack) {
      File parent = pack.getFolder().getParentFile();
      return (parent != null && PACKS_DIRECTORY.equalsIgnoreCase(parent.getName()) ? this.directoryLabel() + "/packs/" : this.directoryLabel() + "/")
         + pack.getFolderName();
   }

   private String describePackMain(ShopPackDefinition pack) {
      return this.describePack(pack) + "/" + pack.getMainFileName();
   }

   private String describeCategoryFile(ShopPackDefinition pack, File categoryFile) {
      return this.describePack(pack) + "/categories/" + categoryFile.getName();
   }

   private String directoryLabel() {
      return this.getShopsDirectory().getName();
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

   private boolean hasPackFolder(File shopsDirectory) {
      File[] packFolders = this.getPacksRoot(shopsDirectory).listFiles(File::isDirectory);
      return packFolders != null && packFolders.length > 0;
   }

   private String readPackDisplayName(ConfigurationSection packSection, String packId) {
      String configuredName = firstNonBlank(
         packSection.getString("shop_name"),
         packSection.getString("shop-name"),
         packSection.getString("pack_name"),
         packSection.getString("pack-name"),
         packSection.getString("name"));
      return configuredName == null ? this.formatPackName(packId) : configuredName.trim();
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

   private List<String> readCurrencyProviderIds(ConfigurationSection packSection, String fileLabel, ShopLoadReport report) {
      List<String> configured = packSection.getStringList("currencies");
      List<String> result = new ArrayList<String>();
      for(String providerId : configured) {
         if (providerId != null && !providerId.trim().isEmpty()) {
            String normalized = providerId.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            if (!Settings.currencyProviderTypes.containsKey(normalized)) {
               report.warn(fileLabel + " -> currencies", "currency provider '" + providerId + "' is not enabled in currency.yml and will be ignored.");
            } else if (result.contains(normalized)) {
               report.warn(fileLabel + " -> currencies", "duplicate currency provider '" + providerId + "' was ignored.");
            } else {
               result.add(normalized);
            }
         }
      }
      return result;
   }

   private String readSharedMenuFileName(ConfigurationSection packSection, String key, String fileLabel, ShopLoadReport report) {
      String configured = firstNonBlank(packSection.getString(key), packSection.getString(key.replace('-', '_')));
      if (configured != null) {
         String trimmed = configured.trim();
         if (!isSharedMenuFileName(trimmed)) {
            report.error(fileLabel + " -> " + key, "shared menu selection must be a single .yml file name.");
            return "default.yml";
         }
         return trimmed;
      }
      if (this.main.getConfigGuiSettings() == null) {
         return "default.yml";
      }
      ConfigurationSection defaults = this.main.getConfigGuiSettings().getConfig().getConfigurationSection("shared-menu-defaults");
      if (defaults == null) {
         return "default.yml";
      }
      String fallback = firstNonBlank(defaults.getString(key), defaults.getString(key.replace('-', '_')));
      return fallback == null || fallback.trim().isEmpty() ? "default.yml" : fallback.trim();
   }

   private static boolean isSharedMenuFileName(String value) {
      if (value == null || value.trim().isEmpty()) {
         return false;
      }

      String normalized = value.trim();
      return !normalized.contains("/") && !normalized.contains("\\") && normalized.toLowerCase(Locale.ROOT).endsWith(".yml");
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }
}
