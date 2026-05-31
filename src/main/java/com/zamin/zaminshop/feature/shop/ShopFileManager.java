package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.gui.menu.ZMenuRegistry;
import com.zamin.zaminshop.util.FileUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

public class ShopFileManager {
   private static final String[] DEFAULT_CATEGORY_FILES = new String[]{"armor.yml", "blocks.yml", "drops.yml", "dyes.yml", "farming.yml", "food.yml", "miscellaneous.yml", "ores.yml", "tools.yml"};
   private static final Pattern PARSE_LINE_PATTERN = Pattern.compile("line\\s+(\\d+),\\s+column\\s+(\\d+)");
   private static final Pattern SIMPLE_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_\"'\\-]+:\\s*$");
   private final ZaminShopPlugin main;

   public ShopFileManager(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   public void loadDefaultShopConfigs() {
      File shopsDirectory = this.getShopsDirectory();
      if (!shopsDirectory.exists()) {
         FileUtils.mkdir(shopsDirectory);
      }

      ConfigurationSection shopsSection = this.main.getConfigMain() == null ? null : this.main.getConfigMain().getConfig().getConfigurationSection("shops");
      if (shopsSection == null) {
         return;
      }

      ShopLoadReport report = new ShopLoadReport();
      for(String packId : shopsSection.getKeys(false)) {
         ConfigurationSection packSection = shopsSection.getConfigurationSection(packId);
         if (packSection == null) {
            continue;
         }

         ParsedShopPack parsed = this.parsePack(packId, packSection, report);
         if (parsed == null || !parsed.enabled) {
            continue;
         }

         File packDirectory = new File(shopsDirectory, parsed.folderName);
         File mainFile = new File(packDirectory, parsed.mainFileName);
         if (!mainFile.exists()) {
            this.copyDefaultShopPack(packDirectory, parsed.mainFileName);
         }

         this.removeBundledCategoryBalanceItem(new File(packDirectory, "categories"));
      }
   }

   public List<ShopPackDefinition> getShopPacks() {
      return this.getShopPacks(new ShopLoadReport());
   }

   public List<ShopPackDefinition> getShopPacks(ShopLoadReport report) {
      ConfigurationSection shopsSection = this.main.getConfigMain() == null ? null : this.main.getConfigMain().getConfig().getConfigurationSection("shops");
      if (shopsSection == null) {
         report.warn("config.yml", "shops section is missing. No shop packs will be loaded.");
         return Collections.emptyList();
      }

      List<ShopPackDefinition> packs = new ArrayList<>();
      Map<String, String> usedFolders = new LinkedHashMap<>();
      for(String packId : shopsSection.getKeys(false)) {
         ConfigurationSection packSection = shopsSection.getConfigurationSection(packId);
         if (packSection == null) {
            report.warn("config.yml -> shops." + packId, "shop pack entry must be a YAML section.");
            continue;
         }

         ParsedShopPack parsed = this.parsePack(packId, packSection, report);
         if (parsed == null) {
            continue;
         }

         if (!parsed.enabled) {
            report.info("config.yml -> shops." + packId, "shop pack is disabled and will be ignored.");
            continue;
         }

         String normalizedFolder = parsed.folderName.toLowerCase(Locale.ROOT);
         String existingPack = usedFolders.putIfAbsent(normalizedFolder, packId);
         if (existingPack != null) {
            report.error("config.yml -> shops." + packId, "duplicate shop pack folder '" + parsed.folderName + "' is already used by '" + existingPack + "'.");
            continue;
         }

         File packFolder = new File(this.getShopsDirectory(), parsed.folderName);
         File mainFile = new File(packFolder, parsed.mainFileName);
         if (!packFolder.isDirectory()) {
            report.warn("config.yml -> shops." + packId, "shop pack folder '" + parsed.folderName + "' does not exist. Skipping pack.");
            continue;
         }

         if (!mainFile.isFile()) {
            report.warn("config.yml -> shops." + packId, "shop pack '" + packId + "' is missing " + parsed.mainFileName + ". Skipping pack.");
            continue;
         }

         packs.add(new ShopPackDefinition(packId, parsed.folderName, parsed.mainFileName, packFolder));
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
         String fileLabel = this.describePackMain(pack);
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
      String rawYaml;
      try {
         rawYaml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
      } catch (IOException exception) {
         report.error(fileLabel, "could not read YAML file: " + exception.getMessage());
         return null;
      }

      rawYaml = this.sanitizeYaml(fileLabel, rawYaml, report);
      LoadAttemptResult attempt = this.loadFromString(rawYaml);
      if (attempt.configuration != null) {
         return attempt.configuration;
      }

      RecoveryResult recovery = this.tryRecoverMalformedYaml(rawYaml);
      if (recovery.recoveredYaml != null) {
         LoadAttemptResult recoveredAttempt = this.loadFromString(recovery.recoveredYaml);
         if (recoveredAttempt.configuration != null) {
            report.warn(fileLabel, "recovered " + recovery.fixedLines.size() + " indentation issue(s) in memory at line(s) " + recovery.describeFixedLines() + ". Save the file with aligned keys to remove this warning.");
            return recoveredAttempt.configuration;
         }
      }

      report.error(fileLabel, this.formatYamlError(attempt.exception, rawYaml));
      return null;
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

   private ParsedShopPack parsePack(String packId, ConfigurationSection packSection, ShopLoadReport report) {
      boolean enabled = packSection.getBoolean("enabled", true);
      String folderName = packSection.getString("folder");
      String mainFileName = packSection.getString("file", "main.yml");
      if (folderName != null && !folderName.trim().isEmpty()) {
         return new ParsedShopPack(folderName.trim(), sanitizeFileName(mainFileName, "main.yml"), enabled);
      }

      for(String childKey : packSection.getKeys(false)) {
         ConfigurationSection childSection = packSection.getConfigurationSection(childKey);
         if (childSection == null) {
            continue;
         }

         String nestedFileName = childSection.getString("file", "main.yml");
         return new ParsedShopPack(childKey.trim(), sanitizeFileName(nestedFileName, "main.yml"), enabled);
      }

      report.error("config.yml -> shops." + packId, "missing shop pack folder. Use 'folder: <name>' or the nested '<folder-name>:' format.");
      return null;
   }

   private void copyDefaultShopPack(File packDirectory, String mainFileName) {
      File categoriesDirectory = new File(packDirectory, "categories");
      if (!packDirectory.exists()) {
         FileUtils.mkdir(packDirectory);
      }
      if (!categoriesDirectory.exists()) {
         FileUtils.mkdir(categoriesDirectory);
      }

      this.copyBundledResource("default-shop/main.yml", new File(packDirectory, mainFileName));
      for(String categoryFileName : DEFAULT_CATEGORY_FILES) {
         this.copyBundledResource("shops/" + categoryFileName, new File(categoriesDirectory, categoryFileName));
      }
   }

   private void removeBundledCategoryBalanceItem(File categoriesDirectory) {
      if (!categoriesDirectory.isDirectory()) {
         return;
      }

      File[] categoryFiles = categoriesDirectory.listFiles((directory, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (categoryFiles == null) {
         return;
      }

      for(File categoryFile : categoryFiles) {
         try {
            YamlConfiguration configuration = YamlConfiguration.loadConfiguration(categoryFile);
            ConfigurationSection balanceSection = configuration.getConfigurationSection("items.balance");
            if (!this.isBundledCategoryBalanceItem(balanceSection)) {
               continue;
            }

            configuration.set("items.balance", null);
            configuration.save(categoryFile);
         } catch (IOException | RuntimeException exception) {
            this.main.warning("Warning: failed to sanitize bundled category balance item in " + categoryFile.getPath().replace('\\', '/') + ".");
         }
      }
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

   private String sanitizeYaml(String fileLabel, String yamlContent, ShopLoadReport report) {
      String sanitizedYaml = yamlContent;
      if (sanitizedYaml.startsWith("\ufeff")) {
         sanitizedYaml = sanitizedYaml.substring(1);
         this.main.debug("Removed UTF-8 BOM marker from " + fileLabel + " in memory before parsing.");
      }

      if (sanitizedYaml.indexOf(9) >= 0) {
         sanitizedYaml = sanitizedYaml.replace("\t", "  ");
         report.warn(fileLabel, "replaced tab indentation with spaces in memory before parsing. Save the file with spaces to remove this warning.");
      }

      return sanitizedYaml;
   }

   private LoadAttemptResult loadFromString(String yamlContent) {
      YamlConfiguration configuration = new YamlConfiguration();

      try {
         configuration.loadFromString(yamlContent);
         return new LoadAttemptResult(configuration, null);
      } catch (InvalidConfigurationException exception) {
         return new LoadAttemptResult(null, exception);
      }
   }

   private RecoveryResult tryRecoverMalformedYaml(String yamlContent) {
      RecoveryResult result = new RecoveryResult(yamlContent);

      for(int attempt = 0; attempt < 8; ++attempt) {
         LoadAttemptResult loadAttempt = this.loadFromString(result.recoveredYaml);
         if (loadAttempt.configuration != null) {
            return result;
         }

         ParseLocation location = this.extractParseLocation(loadAttempt.exception);
         if (location == null) {
            break;
         }

         String updatedYaml = this.tryRecoverMisalignedKey(result.recoveredYaml, location);
         if (updatedYaml == null || updatedYaml.equals(result.recoveredYaml)) {
            break;
         }

         result.recoveredYaml = updatedYaml;
         result.fixedLines.add(location.line);
      }

      return result;
   }

   private String tryRecoverMisalignedKey(String yamlContent, ParseLocation location) {
      String[] lines = yamlContent.split("\\r?\\n", -1);
      if (location.line < 1 || location.line > lines.length) {
         return null;
      }

      int lineIndex = location.line - 1;
      String currentLine = lines[lineIndex];
      String trimmedLine = currentLine.trim();
      if (!SIMPLE_KEY_PATTERN.matcher(trimmedLine).matches()) {
         return null;
      }

      int currentIndent = this.countIndent(currentLine);
      int expectedIndent = this.findExpectedIndentForMisalignedKey(lines, lineIndex);
      if (expectedIndent < 0 || currentIndent <= expectedIndent) {
         return null;
      }

      lines[lineIndex] = this.repeat(" ", expectedIndent) + trimmedLine;
      return String.join(System.lineSeparator(), Arrays.asList(lines));
   }

   private int findExpectedIndentForMisalignedKey(String[] lines, int lineIndex) {
      List<IndentSection> sections = new ArrayList<>();

      for(int index = 0; index < lineIndex; ++index) {
         String line = lines[index];
         String trimmed = line.trim();
         if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            continue;
         }

         int indent = this.countIndent(line);
         while(!sections.isEmpty() && indent <= sections.get(sections.size() - 1).indent) {
            sections.remove(sections.size() - 1);
         }

         if (trimmed.endsWith(":") && SIMPLE_KEY_PATTERN.matcher(trimmed).matches()) {
            sections.add(new IndentSection(trimmed.substring(0, trimmed.length() - 1).trim(), indent));
         }
      }

      for(int index = sections.size() - 1; index >= 0; --index) {
         IndentSection section = sections.get(index);
         if (section.key.equalsIgnoreCase("items") || section.key.equalsIgnoreCase("shopMenuItems") || section.key.equalsIgnoreCase("shops")) {
            return section.indent + 2;
         }
      }

      return -1;
   }

   private String formatYamlError(InvalidConfigurationException exception, String yamlContent) {
      ParseLocation location = this.extractParseLocation(exception);
      if (location == null) {
         return "invalid YAML syntax: " + exception.getMessage();
      }

      String[] lines = yamlContent.split("\\r?\\n", -1);
      String offendingLine = location.line >= 1 && location.line <= lines.length ? lines[location.line - 1].trim() : "";
      String hint = offendingLine.matches("^[A-Za-z0-9_\"'\\-]+:\\s*$") ? " Check indentation for this key and align it with its sibling entries." : " Check indentation, colons, and list nesting near this location.";
      return "invalid YAML syntax at line " + location.line + ", column " + location.column + " near '" + offendingLine + "'." + hint;
   }

   private ParseLocation extractParseLocation(InvalidConfigurationException exception) {
      if (exception == null || exception.getMessage() == null) {
         return null;
      }

      Matcher matcher = PARSE_LINE_PATTERN.matcher(exception.getMessage());
      if (!matcher.find()) {
         return null;
      }

      return new ParseLocation(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
   }

   private int countIndent(String value) {
      int indent = 0;
      while(indent < value.length() && Character.isWhitespace(value.charAt(indent))) {
         ++indent;
      }
      return indent;
   }

   private String repeat(String value, int count) {
      StringBuilder builder = new StringBuilder();
      for(int index = 0; index < count; ++index) {
         builder.append(value);
      }
      return builder.toString();
   }

   private String sanitizeFileName(String value, String fallback) {
      if (value == null || value.trim().isEmpty()) {
         return fallback;
      }

      String normalized = value.trim().replace('\\', '/');
      if (normalized.contains("/") || normalized.contains("..")) {
         return fallback;
      }

      return normalized;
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

   private static final class ParsedShopPack {
      private final String folderName;
      private final String mainFileName;
      private final boolean enabled;

      private ParsedShopPack(String folderName, String mainFileName, boolean enabled) {
         this.folderName = folderName;
         this.mainFileName = mainFileName;
         this.enabled = enabled;
      }
   }

   private static final class LoadAttemptResult {
      private final YamlConfiguration configuration;
      private final InvalidConfigurationException exception;

      private LoadAttemptResult(YamlConfiguration configuration, InvalidConfigurationException exception) {
         this.configuration = configuration;
         this.exception = exception;
      }
   }

   private static final class RecoveryResult {
      private String recoveredYaml;
      private final List<Integer> fixedLines = new ArrayList<>();

      private RecoveryResult(String recoveredYaml) {
         this.recoveredYaml = recoveredYaml;
      }

      private String describeFixedLines() {
         return this.fixedLines.toString().replace("[", "").replace("]", "");
      }
   }

   private static final class ParseLocation {
      private final int line;
      private final int column;

      private ParseLocation(int line, int column) {
         this.line = line;
         this.column = column;
      }
   }

   private static final class IndentSection {
      private final String key;
      private final int indent;

      private IndentSection(String key, int indent) {
         this.key = key;
         this.indent = indent;
      }
   }
}
