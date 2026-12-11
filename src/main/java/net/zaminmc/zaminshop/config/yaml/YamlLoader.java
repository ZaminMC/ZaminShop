package net.zaminmc.zaminshop.config.yaml;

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

public final class YamlLoader {
   private static final Pattern PARSE_LINE_PATTERN = Pattern.compile("line\\s+(\\d+),\\s+column\\s+(\\d+)");
   private static final Pattern SIMPLE_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_\"'\\-]+:\\s*$");
   private static volatile String errorStyle = "detailed";
   private static volatile int contextLines = 2;
   private static volatile boolean showSuggestedFix = true;
   private static volatile boolean showVisibleSpaces = true;

   private YamlLoader() {
   }

   public static void configure(String style, int contextLineCount, boolean includeSuggestedFix, boolean includeVisibleSpaces) {
      errorStyle = style == null ? "detailed" : style.trim().toLowerCase(Locale.ROOT);
      contextLines = Math.max(0, contextLineCount);
      showSuggestedFix = includeSuggestedFix;
      showVisibleSpaces = includeVisibleSpaces;
   }

   public static Result load(File file) {
      String rawYaml;
      try {
         rawYaml = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
      } catch (IOException exception) {
         return Result.failure("Could not read YAML file: " + exception.getMessage());
      }

      List<String> warnings = new ArrayList<String>();
      String sanitizedYaml = sanitize(rawYaml == null ? "" : rawYaml, warnings);
      persistSanitizedContent(file, rawYaml, sanitizedYaml);
      return loadSanitizedString(sanitizedYaml, warnings);
   }

   public static Result loadFromString(String rawYaml) {
      List<String> warnings = new ArrayList<String>();
      String sanitizedYaml = sanitize(rawYaml == null ? "" : rawYaml, warnings);
      return loadSanitizedString(sanitizedYaml, warnings);
   }

   private static Result loadSanitizedString(String sanitizedYaml, List<String> warnings) {
      DuplicateKeyValidationResult duplicateKeyResult = validateDuplicateMappingKeys(sanitizedYaml);
      if (!duplicateKeyResult.isValid()) {
         return Result.failure(duplicateKeyResult.getError(), duplicateKeyResult.getDetailLines(), warnings);
      }

      String yamlToLoad = sanitizedYaml;
      LoadAttempt initialAttempt = tryLoad(yamlToLoad);
      if (initialAttempt.configuration != null) {
         return Result.success(initialAttempt.configuration, warnings);
      }

      RecoveryResult recovery = tryRecoverMalformedYaml(yamlToLoad);
      if (recovery.recoveredYaml != null && !recovery.fixedLines.isEmpty()) {
         LoadAttempt recoveredAttempt = tryLoad(recovery.recoveredYaml);
         if (recoveredAttempt.configuration != null) {
            warnings.add("recovered " + net.zaminmc.zaminshop.util.StringUtils.pluralize(recovery.fixedLines.size(), "indentation issue")
                  + " at " + net.zaminmc.zaminshop.util.StringUtils.pluralize(recovery.fixedLines.size(), "line")
                  + " " + recovery.describeFixedLines() + ". Save the file with aligned keys to remove this warning.");
            return Result.success(recoveredAttempt.configuration, warnings);
         }
      }

      YamlError yamlError = formatYamlError(initialAttempt.exception, yamlToLoad);
      return Result.failure(yamlError.summary, yamlError.detailLines, warnings);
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

   private static DuplicateKeyValidationResult validateDuplicateMappingKeys(String yamlContent) {
      String[] lines = yamlContent.split("\\r?\\n", -1);
      Map<Integer, String> sectionByIndent = new LinkedHashMap<Integer, String>();
      Map<String, DuplicateKeyLocation> firstLocationByPath = new LinkedHashMap<String, DuplicateKeyLocation>();
      Map<String, Integer> sequenceIndexByPath = new LinkedHashMap<String, Integer>();

      for (int index = 0; index < lines.length; ++index) {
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
               DuplicateKeyLocation location = new DuplicateKeyLocation(index + 1, itemPath);
               DuplicateKeyLocation firstLocation = firstLocationByPath.putIfAbsent(itemPath, location);
               if (firstLocation != null) {
                  return DuplicateKeyValidationResult.failure(
                     "Duplicate YAML key '" + listKey + "'.",
                     Arrays.asList(
                        "Reason: Duplicate YAML key",
                        "First definition: line " + firstLocation.line,
                        "Duplicate definition: line " + location.line,
                        "",
                        "Problem:",
                        "  YAML would overwrite the first key with the second one.",
                        "",
                        "Suggested fix:",
                        "  Rename or remove one of the duplicated keys."
                     )
                  );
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
         DuplicateKeyLocation location = new DuplicateKeyLocation(index + 1, path);
         DuplicateKeyLocation firstLocation = firstLocationByPath.putIfAbsent(path, location);
         if (firstLocation != null) {
            return DuplicateKeyValidationResult.failure(
               "Duplicate YAML key '" + key + "'.",
               Arrays.asList(
                  "Reason: Duplicate YAML key",
                  "First definition: line " + firstLocation.line,
                  "Duplicate definition: line " + location.line,
                  "",
                  "Problem:",
                  "  YAML would overwrite the first key with the second one.",
                  "",
                  "Suggested fix:",
                  "  Rename or remove one of the duplicated keys."
               )
            );
         }

         String remainder = line.substring(separator + 1).trim();
         if (remainder.isEmpty()) {
            sectionByIndent.put(indent, key);
         }
      }

      return DuplicateKeyValidationResult.valid();
   }

   private static String buildMappingPath(Map<Integer, String> sectionByIndent, int indent) {
      StringBuilder path = new StringBuilder();
      for (Map.Entry<Integer, String> entry : sectionByIndent.entrySet()) {
         if (entry.getKey() < indent) {
            path.append('/').append(entry.getValue().toLowerCase(Locale.ROOT));
         }
      }
      return path.toString();
   }

   private static String stripYamlComment(String line) {
      boolean singleQuoted = false;
      boolean doubleQuoted = false;
      for (int index = 0; index < line.length(); ++index) {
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
      for (int index = 0; index < line.length(); ++index) {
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
      for (int attempt = 0; attempt < 8; ++attempt) {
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
      List<IndentSection> sections = new ArrayList<IndentSection>();
      for (int index = 0; index < lineIndex; ++index) {
         String line = lines[index];
         String trimmed = line.trim();
         if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            continue;
         }

         int indent = countIndent(line);
         while (!sections.isEmpty() && indent <= sections.get(sections.size() - 1).indent) {
            sections.remove(sections.size() - 1);
         }

         if (trimmed.endsWith(":") && SIMPLE_KEY_PATTERN.matcher(trimmed).matches()) {
            sections.add(new IndentSection(trimmed.substring(0, trimmed.length() - 1).trim(), indent));
         }
      }

      for (int index = sections.size() - 1; index >= 0; --index) {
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

   private static YamlError formatYamlError(InvalidConfigurationException exception, String yamlContent) {
      if (exception == null) {
         return new YamlError("Bad YAML syntax.", Collections.singletonList("Reason: Bad YAML syntax"));
      }

      ParseLocation location = extractParseLocation(exception);
      if (location == null) {
         return new YamlError("Bad YAML syntax.", Arrays.asList("Reason: Bad YAML syntax", "", "Problem:", "  YAML could not be parsed.", "", "Suggested fix:", "  Check indentation, colons, and list nesting."));
      }

      String[] lines = yamlContent.split("\\r?\\n", -1);
      String offendingLine = location.line >= 1 && location.line <= lines.length ? lines[location.line - 1] : "";
      String exceptionMessage = exception.getMessage() == null ? "" : exception.getMessage();
      YamlErrorKind kind = classifyError(lines, location, offendingLine, exceptionMessage);
      if ("simple".equals(errorStyle)) {
         return formatSimpleYamlError(lines, location, offendingLine, kind);
      }
      return formatDetailedYamlError(lines, location, offendingLine, kind);
   }

   private static YamlError formatSimpleYamlError(String[] lines, ParseLocation location, String offendingLine, YamlErrorKind kind) {
      List<String> detailLines = new ArrayList<String>();
      detailLines.add("Reason: Bad YAML syntax");
      detailLines.add("Line: " + location.line);
      detailLines.add("Column: " + location.column);
      detailLines.add("");
      detailLines.add("Problem:");
      detailLines.add("  " + kind.problem);
      if (showSuggestedFix && kind.suggestedFix != null && !kind.suggestedFix.isEmpty()) {
         detailLines.add("");
         detailLines.add("Suggested fix:");
         for (String line : kind.suggestedFix) {
            detailLines.add("  " + line);
         }
      }
      return new YamlError("Bad YAML syntax at line " + location.line + ", column " + location.column + ".", detailLines);
   }

   private static YamlError formatDetailedYamlError(String[] lines, ParseLocation location, String offendingLine, YamlErrorKind kind) {
      List<String> detailLines = new ArrayList<String>();
      detailLines.add("Reason: Bad YAML syntax");
      detailLines.add("Line: " + location.line);
      detailLines.add("Column: " + location.column);
      detailLines.add("");
      appendContext(detailLines, lines, location);
      detailLines.add("");
      detailLines.add("Problem:");
      detailLines.add("  " + kind.problem);
      if (showSuggestedFix && kind.suggestedFix != null && !kind.suggestedFix.isEmpty()) {
         detailLines.add("");
         detailLines.add("Suggested fix:");
         for (String line : kind.suggestedFix) {
            detailLines.add("  " + line);
         }
      }
      return new YamlError("Bad YAML syntax at line " + location.line + ", column " + location.column + ".", detailLines);
   }

   private static void appendContext(List<String> output, String[] lines, ParseLocation location) {
      int start = Math.max(1, location.line - contextLines);
      int end = Math.min(lines.length, location.line + contextLines);
      for (int line = start; line <= end; ++line) {
         String prefix = line == location.line ? ">" : " ";
         output.add(String.format("%s%2d | %s", prefix, Integer.valueOf(line), visible(lines[line - 1])));
      }

      int caretOffset = Math.max(0, location.column - 1);
      StringBuilder caret = new StringBuilder();
      caret.append("   | ");
      for (int index = 0; index < caretOffset; ++index) {
         caret.append(' ');
      }
      caret.append('^');
      output.add(caret.toString());
   }

   private static YamlErrorKind classifyError(String[] lines, ParseLocation location, String offendingLine, String exceptionMessage) {
      if (startsWithPercentValue(offendingLine, location.column)) {
         String fixedLine = quoteScalarValue(offendingLine);
         return new YamlErrorKind(
            "The value starts with %, which YAML may reject when it is not quoted.",
            fixedLine == null ? Collections.singletonList("Wrap the placeholder value in quotes.") : Collections.singletonList(fixedLine.trim())
         );
      }

      if (offendingLine.indexOf('\t') >= 0) {
         return new YamlErrorKind(
            "This line uses tab indentation, but YAML requires spaces.",
            Collections.singletonList("Replace each tab with spaces.")
         );
      }

      String lowered = exceptionMessage == null ? "" : exceptionMessage.toLowerCase(Locale.ROOT);
      if (lowered.contains("could not find expected ':'")) {
         return new YamlErrorKind(
            "A mapping key is missing its colon.",
            Collections.singletonList("Add the missing ':' after the key name.")
         );
      }

      if (trimmedStartsWithList(offendingLine)) {
         return new YamlErrorKind(
            "This list entry is not nested the way YAML expects.",
            Collections.singletonList("Check the list indentation and make sure each nested '-' lines up with its parent list.")
         );
      }

      int expectedIndent = findExpectedIndentForMisalignedKey(lines, location.line - 1);
      String trimmedLine = offendingLine.trim();
      if (expectedIndent >= 0 && countIndent(offendingLine) > expectedIndent && SIMPLE_KEY_PATTERN.matcher(trimmedLine).matches()) {
         String fixedLine = repeat(" ", expectedIndent) + trimmedLine;
         return new YamlErrorKind(
            "This key is indented deeper than its sibling keys.",
            Collections.singletonList(visible(fixedLine))
         );
      }

      return new YamlErrorKind(
         "YAML could not parse this line.",
         Collections.singletonList("Check indentation, colons, and list nesting around this line.")
      );
   }

   private static boolean startsWithPercentValue(String line, int column) {
      if (line == null) {
         return false;
      }

      int separator = line.indexOf(':');
      if (separator < 0 || separator + 1 >= line.length()) {
         return false;
      }

      String valuePart = line.substring(separator + 1).trim();
      if (!valuePart.startsWith("%")) {
         return false;
      }

      int percentIndex = line.indexOf('%', separator + 1);
      return percentIndex >= 0 && percentIndex + 1 == Math.max(1, column);
   }

   private static String quoteScalarValue(String line) {
      int separator = line.indexOf(':');
      if (separator < 0 || separator + 1 >= line.length()) {
         return null;
      }

      String indentAndKey = line.substring(0, separator + 1);
      String value = line.substring(separator + 1).trim();
      if (value.isEmpty()) {
         return null;
      }

      return indentAndKey + " \"" + value + "\"";
   }

   private static boolean trimmedStartsWithList(String line) {
      return line != null && line.trim().startsWith("-");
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
      while (indent < value.length() && Character.isWhitespace(value.charAt(indent))) {
         ++indent;
      }
      return indent;
   }

   private static String repeat(String value, int count) {
      StringBuilder builder = new StringBuilder();
      for (int index = 0; index < count; ++index) {
         builder.append(value);
      }
      return builder.toString();
   }

   private static String visible(String value) {
      return showVisibleSpaces ? value.replace("\t", "\\t").replace(" ", "·") : value;
   }

   public static final class Result {
      private final YamlConfiguration configuration;
      private final List<String> warnings;
      private final String error;
      private final List<String> errorLines;

      private Result(YamlConfiguration configuration, List<String> warnings, String error, List<String> errorLines) {
         this.configuration = configuration;
         this.warnings = Collections.unmodifiableList(new ArrayList<String>(warnings));
         this.error = error;
         this.errorLines = errorLines == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(errorLines));
      }

      public static Result success(YamlConfiguration configuration, List<String> warnings) {
         return new Result(configuration, warnings, null, Collections.<String>emptyList());
      }

      public static Result failure(String error) {
         return new Result(null, Collections.<String>emptyList(), error, Collections.<String>emptyList());
      }

      public static Result failure(String error, List<String> errorLines, List<String> warnings) {
         return new Result(null, warnings, error, errorLines);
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

      public List<String> getErrorLines() {
         return this.errorLines;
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
      private final List<Integer> fixedLines = new ArrayList<Integer>();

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

   private static final class DuplicateKeyValidationResult {
      private final String error;
      private final List<String> detailLines;

      private DuplicateKeyValidationResult(String error, List<String> detailLines) {
         this.error = error;
         this.detailLines = detailLines;
      }

      private static DuplicateKeyValidationResult valid() {
         return new DuplicateKeyValidationResult(null, Collections.<String>emptyList());
      }

      private static DuplicateKeyValidationResult failure(String error, List<String> detailLines) {
         return new DuplicateKeyValidationResult(error, detailLines);
      }

      private boolean isValid() {
         return this.error == null || this.error.trim().isEmpty();
      }

      private String getError() {
         return this.error;
      }

      private List<String> getDetailLines() {
         return this.detailLines;
      }
   }

   private static final class DuplicateKeyLocation {
      private final int line;
      private final String path;

      private DuplicateKeyLocation(int line, String path) {
         this.line = line;
         this.path = path;
      }
   }

   private static final class YamlError {
      private final String summary;
      private final List<String> detailLines;

      private YamlError(String summary, List<String> detailLines) {
         this.summary = summary;
         this.detailLines = detailLines;
      }
   }

   private static final class YamlErrorKind {
      private final String problem;
      private final List<String> suggestedFix;

      private YamlErrorKind(String problem, List<String> suggestedFix) {
         this.problem = problem;
         this.suggestedFix = suggestedFix;
      }
   }
}
