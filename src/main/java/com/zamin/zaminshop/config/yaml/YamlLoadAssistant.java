package com.zamin.zaminshop.config.yaml;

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
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

public final class YamlLoadAssistant {
   private static final Pattern PARSE_LINE_PATTERN = Pattern.compile("line\\s+(\\d+),\\s+column\\s+(\\d+)");
   private static final Pattern SIMPLE_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_\"'\\-]+:\\s*$");

   private YamlLoadAssistant() {
   }

   public static Result load(File file) {
      String rawYaml;
      try {
         rawYaml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
      } catch (IOException exception) {
         return Result.failure("could not read YAML file: " + exception.getMessage());
      }

      List<String> warnings = new ArrayList<>();
      String sanitizedYaml = sanitize(rawYaml == null ? "" : rawYaml, warnings);
      persistSanitizedContent(file, rawYaml, sanitizedYaml);
      return loadSanitizedString(sanitizedYaml, warnings);
   }

   public static Result loadFromString(String rawYaml) {
      List<String> warnings = new ArrayList<>();
      String sanitizedYaml = sanitize(rawYaml == null ? "" : rawYaml, warnings);
      return loadSanitizedString(sanitizedYaml, warnings);
   }

   private static Result loadSanitizedString(String sanitizedYaml, List<String> warnings) {
      DuplicateKey duplicateKey = findDuplicateMappingKey(sanitizedYaml);
      if (duplicateKey != null) {
         return Result.failure(
            "duplicate YAML key '" + duplicateKey.key + "' at line " + duplicateKey.line
               + " (first defined at line " + duplicateKey.firstLine + "). Rename or remove one entry; YAML would otherwise silently keep only the last value.",
            warnings
         );
      }

      LoadAttempt initialAttempt = tryLoad(sanitizedYaml);
      if (initialAttempt.configuration != null) {
         return Result.success(initialAttempt.configuration, warnings);
      }

      RecoveryResult recovery = tryRecoverMalformedYaml(sanitizedYaml);
      if (recovery.recoveredYaml != null && !recovery.fixedLines.isEmpty()) {
         LoadAttempt recoveredAttempt = tryLoad(recovery.recoveredYaml);
         if (recoveredAttempt.configuration != null) {
            warnings.add("recovered indentation issue(s) at line(s) " + recovery.describeFixedLines() + ". Save the file with aligned keys to remove this warning.");
            return Result.success(recoveredAttempt.configuration, warnings);
         }
      }

      return Result.failure(formatYamlError(initialAttempt.exception, sanitizedYaml), warnings);
   }

   private static String sanitize(String yamlContent, List<String> warnings) {
      String sanitizedYaml = yamlContent;
      if (sanitizedYaml.startsWith("\ufeff")) {
         sanitizedYaml = sanitizedYaml.substring(1);
      }

      if (sanitizedYaml.indexOf('\t') >= 0) {
         sanitizedYaml = sanitizedYaml.replace("\t", "  ");
         warnings.add("replaced tab indentation with spaces in memory before parsing.");
      }

      return sanitizedYaml;
   }

   private static DuplicateKey findDuplicateMappingKey(String yamlContent) {
      String[] lines = yamlContent.split("\\r?\\n", -1);
      Map<Integer, String> sectionByIndent = new LinkedHashMap<Integer, String>();
      Map<String, Integer> firstLineByPath = new LinkedHashMap<String, Integer>();
      Map<String, Integer> sequenceIndexByPath = new LinkedHashMap<String, Integer>();

      for(int index = 0; index < lines.length; ++index) {
         String line = stripYamlComment(lines[index]);
         String trimmed = line.trim();
         if (trimmed.isEmpty()) {
            continue;
         }

         int indent = countIndent(line);
         if (trimmed.startsWith("-")) {
            sectionByIndent.entrySet().removeIf(entry -> entry.getKey() >= indent);
            String parentPath = buildMappingPath(sectionByIndent, indent);
            String sequencePath = parentPath + "/[]@" + indent;
            int sequenceIndex = sequenceIndexByPath.merge(sequencePath, 1, Integer::sum);
            sectionByIndent.put(indent, "[" + sequenceIndex + "]");

            String listValue = trimmed.substring(1).trim();
            int listSeparator = findMappingSeparator(listValue);
            if (listSeparator >= 0) {
               String listKey = unquote(listValue.substring(0, listSeparator).trim());
               String itemPath = buildMappingPath(sectionByIndent, indent + 1) + "/" + listKey.toLowerCase(Locale.ROOT);
               Integer firstLine = firstLineByPath.putIfAbsent(itemPath, index + 1);
               if (firstLine != null) {
                  return new DuplicateKey(listKey, firstLine, index + 1);
               }
               if (listValue.substring(listSeparator + 1).trim().isEmpty()) {
                  sectionByIndent.put(indent + 1, listKey);
               }
            }
            continue;
         }

         int separator = findMappingSeparator(line);
         if (separator < 0) {
            continue;
         }

         String key = unquote(line.substring(indent, separator).trim());
         if (key.isEmpty()) {
            continue;
         }

         sectionByIndent.entrySet().removeIf(entry -> entry.getKey() >= indent);
         String path = buildMappingPath(sectionByIndent, indent) + "/" + key.toLowerCase(Locale.ROOT);

         Integer firstLine = firstLineByPath.putIfAbsent(path, index + 1);
         if (firstLine != null) {
            return new DuplicateKey(key, firstLine, index + 1);
         }

         String remainder = line.substring(separator + 1).trim();
         if (remainder.isEmpty()) {
            sectionByIndent.put(indent, key);
         }
      }
      return null;
   }

   private static String buildMappingPath(Map<Integer, String> sectionByIndent, int indent) {
      StringBuilder path = new StringBuilder();
      for(Map.Entry<Integer, String> entry : sectionByIndent.entrySet()) {
         if (entry.getKey() < indent) {
            path.append('/').append(entry.getValue().toLowerCase(Locale.ROOT));
         }
      }
      return path.toString();
   }

   private static String stripYamlComment(String line) {
      boolean singleQuoted = false;
      boolean doubleQuoted = false;
      for(int index = 0; index < line.length(); ++index) {
         char current = line.charAt(index);
         if (current == '\'' && !doubleQuoted) {
            singleQuoted = !singleQuoted;
         } else if (current == '"' && !singleQuoted && (index == 0 || line.charAt(index - 1) != '\\')) {
            doubleQuoted = !doubleQuoted;
         } else if (current == '#' && !singleQuoted && !doubleQuoted) {
            return line.substring(0, index);
         }
      }
      return line;
   }

   private static int findMappingSeparator(String line) {
      boolean singleQuoted = false;
      boolean doubleQuoted = false;
      for(int index = 0; index < line.length(); ++index) {
         char current = line.charAt(index);
         if (current == '\'' && !doubleQuoted) {
            singleQuoted = !singleQuoted;
         } else if (current == '"' && !singleQuoted && (index == 0 || line.charAt(index - 1) != '\\')) {
            doubleQuoted = !doubleQuoted;
         } else if (current == ':' && !singleQuoted && !doubleQuoted) {
            if (index + 1 == line.length() || Character.isWhitespace(line.charAt(index + 1))) {
               return index;
            }
         }
      }
      return -1;
   }

   private static String unquote(String value) {
      if (value.length() >= 2) {
         char first = value.charAt(0);
         char last = value.charAt(value.length() - 1);
         if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
            return value.substring(1, value.length() - 1);
         }
      }
      return value;
   }

   private static void persistSanitizedContent(File file, String originalYaml, String sanitizedYaml) {
      if (file == null || originalYaml == null || sanitizedYaml == null || originalYaml.equals(sanitizedYaml)) {
         return;
      }

      try {
         Files.write(file.toPath(), sanitizedYaml.getBytes(StandardCharsets.UTF_8));
      } catch (IOException ignored) {
      }
   }

   private static LoadAttempt tryLoad(String yamlContent) {
      YamlConfiguration configuration = new YamlConfiguration();

      try {
         configuration.loadFromString(yamlContent);
         return new LoadAttempt(configuration, null);
      } catch (InvalidConfigurationException exception) {
         return new LoadAttempt(null, exception);
      }
   }

   private static RecoveryResult tryRecoverMalformedYaml(String yamlContent) {
      RecoveryResult result = new RecoveryResult(yamlContent);

      for(int attempt = 0; attempt < 8; ++attempt) {
         LoadAttempt loadAttempt = tryLoad(result.recoveredYaml);
         if (loadAttempt.configuration != null) {
            return result;
         }

         ParseLocation location = extractParseLocation(loadAttempt.exception);
         if (location == null) {
            break;
         }

         String updatedYaml = tryRecoverMisalignedKey(result.recoveredYaml, location);
         if (updatedYaml == null || updatedYaml.equals(result.recoveredYaml)) {
            break;
         }

         result.recoveredYaml = updatedYaml;
         result.fixedLines.add(location.line);
      }

      return result;
   }

   private static String tryRecoverMisalignedKey(String yamlContent, ParseLocation location) {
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

      int currentIndent = countIndent(currentLine);
      int expectedIndent = findExpectedIndentForMisalignedKey(lines, lineIndex);
      if (expectedIndent < 0 || currentIndent <= expectedIndent) {
         return null;
      }

      lines[lineIndex] = repeat(" ", expectedIndent) + trimmedLine;
      return String.join(System.lineSeparator(), Arrays.asList(lines));
   }

   private static int findExpectedIndentForMisalignedKey(String[] lines, int lineIndex) {
      List<IndentSection> sections = new ArrayList<>();

      for(int index = 0; index < lineIndex; ++index) {
         String line = lines[index];
         String trimmed = line.trim();
         if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            continue;
         }

         int indent = countIndent(line);
         while(!sections.isEmpty() && indent <= sections.get(sections.size() - 1).indent) {
            sections.remove(sections.size() - 1);
         }

         if (trimmed.endsWith(":") && SIMPLE_KEY_PATTERN.matcher(trimmed).matches()) {
            sections.add(new IndentSection(trimmed.substring(0, trimmed.length() - 1).trim(), indent));
         }
      }

      for(int index = sections.size() - 1; index >= 0; --index) {
         IndentSection section = sections.get(index);
         if (section.key.equalsIgnoreCase("items")
            || section.key.equalsIgnoreCase("shops")
            || section.key.equalsIgnoreCase("categories")
            || section.key.equalsIgnoreCase("requirements")
            || section.key.equalsIgnoreCase("pagination")) {
            return section.indent + 2;
         }
      }

      return -1;
   }

   private static String formatYamlError(InvalidConfigurationException exception, String yamlContent) {
      ParseLocation location = extractParseLocation(exception);
      if (location == null) {
         return "invalid YAML syntax: " + (exception == null ? "unknown error" : exception.getMessage());
      }

      String[] lines = yamlContent.split("\\r?\\n", -1);
      String offendingLine = location.line >= 1 && location.line <= lines.length ? lines[location.line - 1] : "";
      String trimmedLine = offendingLine.trim();
      List<String> suggestions = buildSuggestions(lines, location, offendingLine, trimmedLine);
      StringBuilder message = new StringBuilder("invalid YAML syntax at line ")
         .append(location.line)
         .append(", column ")
         .append(location.column)
         .append(" near '")
         .append(trimmedLine)
         .append("'.");
      if (!suggestions.isEmpty()) {
         message.append(" Suggestions: ").append(String.join(" ", suggestions));
      }
      return message.toString();
   }

   private static List<String> buildSuggestions(String[] lines, ParseLocation location, String offendingLine, String trimmedLine) {
      if (trimmedLine.isEmpty()) {
         return Collections.singletonList("Check the previous line for a missing key, colon, or list marker.");
      }

      List<String> suggestions = new ArrayList<>();
      if (":".equals(trimmedLine)) {
         suggestions.add("Remove the stray ':' or add the missing key name before it.");
      }

      if (trimmedLine.startsWith("-") && !trimmedLine.contains(":")) {
         suggestions.add("Make sure this list entry belongs under a list key with matching indentation.");
      }

      if (SIMPLE_KEY_PATTERN.matcher(trimmedLine).matches()) {
         suggestions.add("Align this key with its sibling keys under the same section.");
      }

      if (offendingLine.indexOf('\t') >= 0) {
         suggestions.add("Replace tabs with spaces.");
      }

      if (location.line > 1) {
         String previousLine = lines[location.line - 2].trim();
         if (!previousLine.isEmpty() && !previousLine.startsWith("#") && !previousLine.endsWith(":") && !previousLine.startsWith("-")) {
            suggestions.add("Check whether the previous line is missing a trailing colon.");
         }
      }

      if (suggestions.isEmpty()) {
         suggestions.add("Check indentation, colons, and list nesting around this line.");
      }

      return suggestions;
   }

   private static ParseLocation extractParseLocation(InvalidConfigurationException exception) {
      if (exception == null || exception.getMessage() == null) {
         return null;
      }

      Matcher matcher = PARSE_LINE_PATTERN.matcher(exception.getMessage());
      if (!matcher.find()) {
         return null;
      }

      return new ParseLocation(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2)));
   }

   private static int countIndent(String value) {
      int indent = 0;
      while(indent < value.length() && Character.isWhitespace(value.charAt(indent))) {
         ++indent;
      }
      return indent;
   }

   private static String repeat(String value, int count) {
      StringBuilder builder = new StringBuilder();
      for(int index = 0; index < count; ++index) {
         builder.append(value);
      }
      return builder.toString();
   }

   public static final class Result {
      private final YamlConfiguration configuration;
      private final List<String> warnings;
      private final String error;

      private Result(YamlConfiguration configuration, List<String> warnings, String error) {
         this.configuration = configuration;
         this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
         this.error = error;
      }

      public static Result success(YamlConfiguration configuration, List<String> warnings) {
         return new Result(configuration, warnings, null);
      }

      public static Result failure(String error) {
         return new Result(null, Collections.emptyList(), error);
      }

      public static Result failure(String error, List<String> warnings) {
         return new Result(null, warnings, error);
      }

      public boolean hasConfiguration() {
         return this.configuration != null;
      }

      public YamlConfiguration getConfiguration() {
         return this.configuration;
      }

      public List<String> getWarnings() {
         return this.warnings;
      }

      public String getError() {
         return this.error;
      }
   }

   private static final class LoadAttempt {
      private final YamlConfiguration configuration;
      private final InvalidConfigurationException exception;

      private LoadAttempt(YamlConfiguration configuration, InvalidConfigurationException exception) {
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

   private static final class DuplicateKey {
      private final String key;
      private final int firstLine;
      private final int line;

      private DuplicateKey(String key, int firstLine, int line) {
         this.key = key;
         this.firstLine = firstLine;
         this.line = line;
      }
   }
}
