package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.util.FileUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class ShopFileManager {
   private static final String DEFAULT_PACK_FOLDER = "survival_shop";
   private static final String BUNDLED_PACK_MAIN = "survival_shop/main.yml";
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

      if (!this.hasPackFolder(shopsDirectory)) {
         this.copyDefaultShopPack(new File(shopsDirectory, DEFAULT_PACK_FOLDER), PACK_MAIN_FILE);
      }

      for(ShopPackDefinition pack : this.getShopPacks(new ShopLoadReport())) {
         this.sanitizeBundledCategoryDefaults(pack.getCategoriesDirectory());
      }
   }

   public List<ShopPackDefinition> getShopPacks() {
      return this.getShopPacks(new ShopLoadReport());
   }

   public List<ShopPackDefinition> getShopPacks(ShopLoadReport report) {
      List<ShopPackDefinition> packs = new ArrayList<>();
      File shopsDirectory = this.getShopsDirectory();
      File[] packFolders = shopsDirectory.listFiles(File::isDirectory);
      if (packFolders == null || packFolders.length == 0) {
         report.warn("shops", "no shop packs were found under plugins/ZaminShop/shops.");
         return Collections.emptyList();
      }

      Arrays.sort(packFolders, (left, right) -> left.getName().compareToIgnoreCase(right.getName()));
      for(File packFolder : packFolders) {
         File mainFile = new File(packFolder, PACK_MAIN_FILE);
         String fileLabel = "shops/" + packFolder.getName() + "/" + PACK_MAIN_FILE;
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
         packs.add(new ShopPackDefinition(packId, packName, packFolder.getName(), PACK_MAIN_FILE, packFolder));
      }

      return packs;
   }

   public List<ShopConfigSource> getShopSources() {
      return this.getShopSources(new ShopLoadReport());
   }

   public List<ShopConfigSource> getShopSources(ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<>();
      for(ShopPackDefinition pack : this.getShopPacks(report)) {
         File categoriesDirectory = pack.getCategoriesDirectory();
         if (!categoriesDirectory.isDirectory()) {
            report.warn(this.describePack(pack), "missing categories directory '" + categoriesDirectory.getPath().replace('\\', '/') + "'.");
            continue;
         }

         File[] categoryFiles = categoriesDirectory.listFiles((directory, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
         if (categoryFiles == null) {
            continue;
         }

         Arrays.sort(categoryFiles, (left, right) -> left.getName().compareToIgnoreCase(right.getName()));
         for(File categoryFile : categoryFiles) {
            ShopConfigSource source = this.loadCategorySource(pack, categoryFile, report);
            if (source != null) {
               sources.add(source);
            }
         }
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
         this.copyBundledResource("shops/" + categoryFileName, new File(categoriesDirectory, categoryFileName));
      }
   }

   private void sanitizeBundledCategoryDefaults(File categoriesDirectory) {
      if (!categoriesDirectory.isDirectory()) {
         return;
      }

      File[] categoryFiles = categoriesDirectory.listFiles((directory, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (categoryFiles == null) {
         return;
      }

      for(File categoryFile : categoryFiles) {
         try {
            String fileLabel = categoryFile.getPath().replace('\\', '/');
            boolean updated = this.applyBundledCategoryTextFixes(categoryFile);
            YamlLoadAssistant.Result result = YamlLoadAssistant.load(categoryFile);
            for(String warning : result.getWarnings()) {
               this.main.warning("Warning: category file '" + fileLabel + "' " + warning);
            }
            if (!result.hasConfiguration()) {
               this.main.warning("Warning: category file '" + fileLabel + "' could not be sanitized. " + result.getError());
               continue;
            }

            YamlConfiguration configuration = result.getConfiguration();
            ConfigurationSection balanceSection = configuration.getConfigurationSection("items.balance");
            if (this.isBundledCategoryBalanceItem(balanceSection)) {
               configuration.set("items.balance", null);
               updated = true;
            }

            if (updated) {
               configuration.save(categoryFile);
            }
         } catch (IOException | RuntimeException exception) {
            this.main.warning("Warning: failed to sanitize bundled category defaults in " + categoryFile.getPath().replace('\\', '/') + ".");
         }
      }
   }

   private boolean applyBundledCategoryTextFixes(File categoryFile) throws IOException {
      String originalContent = new String(Files.readAllBytes(categoryFile.toPath()), StandardCharsets.UTF_8);
      String updatedContent = originalContent
         .replace("  ZOMBIE_SPAWNER:\r\n    type: SHOP_ITEM\r\n    material: SPAWNER-\r\n", "  ZOMBIE_SPAWNER:\r\n    type: SHOP_ITEM\r\n    material: SPAWNER-ZOMBIE\r\n")
         .replace("  ZOMBIE_SPAWNER:\n    type: SHOP_ITEM\n    material: SPAWNER-\n", "  ZOMBIE_SPAWNER:\n    type: SHOP_ITEM\n    material: SPAWNER-ZOMBIE\n");
      if (originalContent.equals(updatedContent)) {
         return false;
      }

      Files.write(categoryFile.toPath(), updatedContent.getBytes(StandardCharsets.UTF_8));
      return true;
   }

   private boolean isBundledCategoryBalanceItem(ConfigurationSection balanceSection) {
      if (balanceSection == null) {
         return false;
      }

      String type = balanceSection.getString("type", "");
      String material = balanceSection.getString("material", "");
      String displayName = balanceSection.getString("display-name", "");
      List<String> lore = balanceSection.getStringList("lore");
      return "CUSTOM".equalsIgnoreCase(type)
         && "EMERALD".equalsIgnoreCase(material)
         && balanceSection.getInt("slot", -1) == 53
         && "&aBalance".equals(displayName)
         && lore.size() == 1
         && "&7Balance: &a%zaminshop_balance%".equals(lore.get(0));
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
      return new File(this.main.getDataFolder(), "shops");
   }

   private String describePack(ShopPackDefinition pack) {
      return "shops/" + pack.getFolderName();
   }

   private String describePackMain(ShopPackDefinition pack) {
      return "shops/" + pack.getFolderName() + "/" + pack.getMainFileName();
   }

   private String describeCategoryFile(ShopPackDefinition pack, File categoryFile) {
      return "shops/" + pack.getFolderName() + "/categories/" + categoryFile.getName();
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
      File[] packFolders = shopsDirectory.listFiles(File::isDirectory);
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

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }
}
