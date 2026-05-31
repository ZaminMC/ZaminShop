package com.zamin.zaminshop.feature.shop;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.util.FileUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

public class ShopFileManager {
   private static final String YML_FILENAME_REGEX = ".*\\.yml";
   private static final String[] SHOP_FILES = new String[]{"armor.yml", "blocks.yml", "drops.yml", "dyes.yml", "farming.yml", "food.yml", "miscellaneous.yml", "ores.yml", "tools.yml"};
   private static final Pattern PARSE_LINE_PATTERN = Pattern.compile("line\\s+(\\d+),\\s+column\\s+(\\d+)");
   private static final Pattern SIMPLE_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_\"'\\-]+:\\s*$");
   private ZaminShopPlugin main;

   public ShopFileManager(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   public void loadDefaultShopConfigs() {
      File shopsDirectory = this.getShopsDirectory();
      if (!shopsDirectory.exists() || !shopsDirectory.isDirectory()) {
         FileUtils.mkdir(shopsDirectory);
      }

      File[] existingFiles = shopsDirectory.listFiles();
      if (existingFiles == null || existingFiles.length == 0) {
         this.copyShopConfigsFromJar();
      }
   }

   private void copyShopConfigsFromJar() {
      for(String shopFileName : SHOP_FILES) {
         String resourcePath = "shops/" + shopFileName;
         if (this.main.getResource(resourcePath) == null) {
            this.main.warning("Warning: bundled default shop file missing: " + resourcePath);
            continue;
         }

         FileUtils.copy(this.main.getResource(resourcePath), new File(this.getShopsDirectory(), shopFileName));
      }

   }

   private File getShopsDirectory() {
      return new File(this.main.getDataFolder(), "shops/");
   }

   public List<ShopConfigSource> getShopSources() {
      return this.getShopSources(new ShopLoadReport());
   }

   public List<ShopConfigSource> getShopSources(ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<>();
      File shopsDirectory = this.getShopsDirectory();
      File[] shopFiles = shopsDirectory.listFiles();
      if (shopFiles != null) {
         for(File shopFile : shopFiles) {
            if (shopFile.isFile() && shopFile.getName().matches(".*\\.yml")) {
               sources.addAll(this.getShopSources(shopFile, report));
            }
         }
      }

      return sources;
   }

   public List<ConfigurationSection> getShopsConfigs() {
      List<ConfigurationSection> sections = new ArrayList<>();

      for(ShopConfigSource source : this.getShopSources()) {
         sections.add(source.getSection());
      }

      return sections;
   }

   public ShopConfigSource getShopSource(String shopId) {
      for(ShopConfigSource source : this.getShopSources()) {
         if (source.getShopId().equalsIgnoreCase(shopId)) {
            return source;
         }
      }

      return null;
   }

   public ConfigurationSection getShopConfig(String shopId) {
      ShopConfigSource source = this.getShopSource(shopId);
      return source == null ? null : source.getSection();
   }

   private List<ShopConfigSource> getShopSources(File file, ShopLoadReport report) {
      List<ShopConfigSource> sources = new ArrayList<>();
      String fileLabel = "shops/" + file.getName();
      YamlConfiguration loadedConfiguration = this.loadShopConfiguration(file, fileLabel, report);
      if (loadedConfiguration == null) {
         report.incrementSkippedShops();
         return sources;
      }

      ConfigurationSection root = loadedConfiguration;
      if (root != null && (root.isSet("menu_title") || root.isSet("items"))) {
         String shopId = file.getName().replaceFirst("(?i)\\.yml$", "");
         sources.add(new ShopConfigSource(file, fileLabel, "", root, shopId));
      } else {
         report.warn(fileLabel, "ignored shop file because it does not use the Deluxe-style shop format.");
      }

      return sources;
   }

   private YamlConfiguration loadShopConfiguration(File file, String fileLabel, ShopLoadReport report) {
      String rawYaml;
      try {
         rawYaml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
      } catch (IOException exception) {
         report.error(fileLabel, "could not read shop file: " + exception.getMessage());
         return null;
      }

      rawYaml = this.sanitizeYaml(fileLabel, rawYaml, report);

      LoadAttemptResult attempt = this.loadFromString(rawYaml);
      if (attempt.configuration != null) {
         return attempt.configuration;
      } else {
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
      } else {
         int lineIndex = location.line - 1;
         String currentLine = lines[lineIndex];
         String trimmedLine = currentLine.trim();
         if (!SIMPLE_KEY_PATTERN.matcher(trimmedLine).matches()) {
            return null;
         } else {
            int currentIndent = this.countIndent(currentLine);
            int expectedIndent = this.findExpectedIndentForMisalignedKey(lines, lineIndex);
            if (expectedIndent < 0 || currentIndent <= expectedIndent) {
               return null;
            } else {
               lines[lineIndex] = this.repeat(" ", expectedIndent) + trimmedLine;
               return String.join(System.lineSeparator(), Arrays.asList(lines));
            }
         }
      }
   }

   private int findExpectedIndentForMisalignedKey(String[] lines, int lineIndex) {
      List<IndentSection> sections = new ArrayList<>();

      for(int index = 0; index < lineIndex; ++index) {
         String line = lines[index];
         String trimmed = line.trim();
         if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
            int indent = this.countIndent(line);

            while(!sections.isEmpty() && indent <= ((IndentSection)sections.get(sections.size() - 1)).indent) {
               sections.remove(sections.size() - 1);
            }

            if (trimmed.endsWith(":") && SIMPLE_KEY_PATTERN.matcher(trimmed).matches()) {
               String key = trimmed.substring(0, trimmed.length() - 1).trim();
               sections.add(new IndentSection(key, indent));
            }
         }
      }

      for(int index = sections.size() - 1; index >= 0; --index) {
         IndentSection section = (IndentSection)sections.get(index);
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
      } else {
         String[] lines = yamlContent.split("\\r?\\n", -1);
         String offendingLine = location.line >= 1 && location.line <= lines.length ? lines[location.line - 1].trim() : "";
         String hint = offendingLine.matches("^[A-Za-z0-9_\"'\\-]+:\\s*$") ? " Check indentation for this key and align it with its sibling entries." : " Check indentation, colons, and list nesting near this location.";
         return "invalid YAML syntax at line " + location.line + ", column " + location.column + " near '" + offendingLine + "'." + hint;
      }
   }

   private ParseLocation extractParseLocation(InvalidConfigurationException exception) {
      if (exception == null || exception.getMessage() == null) {
         return null;
      } else {
         Matcher matcher = PARSE_LINE_PATTERN.matcher(exception.getMessage());
         if (!matcher.find()) {
            return null;
         } else {
            return new ParseLocation(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
         }
      }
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

   private static class LoadAttemptResult {
      private final YamlConfiguration configuration;
      private final InvalidConfigurationException exception;

      private LoadAttemptResult(YamlConfiguration configuration, InvalidConfigurationException exception) {
         this.configuration = configuration;
         this.exception = exception;
      }
   }

   private static class RecoveryResult {
      private String recoveredYaml;
      private final List<Integer> fixedLines = new ArrayList<>();

      private RecoveryResult(String recoveredYaml) {
         this.recoveredYaml = recoveredYaml;
      }

      private String describeFixedLines() {
         return this.fixedLines.toString().replace("[", "").replace("]", "");
      }
   }

   private static class ParseLocation {
      private final int line;
      private final int column;

      private ParseLocation(int line, int column) {
         this.line = line;
         this.column = column;
      }
   }

   private static class IndentSection {
      private final String key;
      private final int indent;

      private IndentSection(String key, int indent) {
         this.key = key;
         this.indent = indent;
      }
   }
}


