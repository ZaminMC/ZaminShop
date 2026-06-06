package com.zamin.zaminshop.service.language;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.FileUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LanguageManager {
   public static final String DEFAULT_LANGUAGE = "en_US";
   private static final String[] BUNDLED_LANGUAGES = new String[]{"en_US"};
   private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%[A-Za-z0-9_]+%");
   private final ZaminShopPlugin main;
   private final File languageDirectory;
   private final Map<String, List<String>> builtinDefaultLists;
   private final Set<String> warnedMissingKeys = ConcurrentHashMap.newKeySet();
   private final Set<String> warnedPlaceholderIssues = ConcurrentHashMap.newKeySet();
   private volatile String requestedLanguageCode = DEFAULT_LANGUAGE;
   private volatile Map<String, Language> languages = Collections.emptyMap();
   private volatile Language selectedLanguage;
   private volatile Language fallbackLanguage;

   public LanguageManager(ZaminShopPlugin main) {
      this.main = main;
      this.languageDirectory = new File(main.getDataFolder(), "lang");
      this.builtinDefaultLists = Collections.unmodifiableMap(this.createDefaultLists());
   }

   public synchronized void reload(String selectedCode) {
      this.warnedMissingKeys.clear();
      this.warnedPlaceholderIssues.clear();
      this.requestedLanguageCode = normalizeCode(selectedCode == null || selectedCode.trim().isEmpty() ? DEFAULT_LANGUAGE : selectedCode);
      this.ensureLanguageDirectory();
      this.migrateLegacyLangFile();
      this.copyBundledLanguages();
      Language enumFallback = this.createEnumFallbackLanguage();
      Language fallback = this.loadBundledLanguage(DEFAULT_LANGUAGE);
      if (fallback == null) {
         fallback = this.loadLanguageFile(new File(this.languageDirectory, DEFAULT_LANGUAGE + ".yml"), DEFAULT_LANGUAGE, false);
      }
      if (fallback == null) {
         fallback = enumFallback;
         this.main.warning(Lang.WARN_LANGUAGE_DEFAULT_LOAD_FAILED.toString());
      } else {
         fallback = this.mergeWithFallback(fallback, enumFallback);
      }

      // Install the fallback immediately so any lookups triggered during reload
      // resolve consistently instead of reporting against an unknown locale.
      this.fallbackLanguage = fallback;
      this.selectedLanguage = fallback;

      Map<String, Language> loaded = new LinkedHashMap<>();
      File[] files = this.languageDirectory.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
      if (files != null) {
         java.util.Arrays.sort(files, (left, right) -> left.getName().compareToIgnoreCase(right.getName()));

         for(File file : files) {
            String code = file.getName().substring(0, file.getName().length() - 4);
            this.migrateMissingKeys(file, fallback);
            Language language = this.loadLanguageFile(file, code, true);
            if (language != null) {
               language = this.mergeWithFallback(language, fallback);
               this.validatePlaceholders(language, fallback);
               loaded.put(language.getCode().toLowerCase(Locale.ROOT), language);
            }
         }
      }

      loaded.putIfAbsent(fallback.getCode().toLowerCase(Locale.ROOT), fallback);
      String normalizedSelected = this.requestedLanguageCode;
      Language selected = loaded.get(normalizedSelected.toLowerCase(Locale.ROOT));
      if (selected == null) {
         this.main.warning(Lang.WARN_LANGUAGE_SELECTED_MISSING.format("%language%", selectedCode));
         selected = fallback;
      }

      this.fallbackLanguage = fallback;
      this.selectedLanguage = selected;
      this.languages = Collections.unmodifiableMap(new LinkedHashMap<>(loaded));
      if (this.main.isStartupPhaseMode()) {
         this.main.info("Language: " + selected.getName() + " (" + selected.getCode() + ")");
      }
   }

   public String get(String key) {
      String normalizedKey = key == null ? "" : key.trim();
      if (normalizedKey.isEmpty()) {
         return "";
      }

      Language selected = this.selectedLanguage;
      String value = this.resolveStringValue(selected, normalizedKey);
      if (value != null) {
         return value;
      }

      Language fallback = this.fallbackLanguage;
      value = this.resolveStringValue(fallback, normalizedKey);
      if (value != null) {
         if (this.shouldWarnForFallbackMiss(selected)) {
            this.warnMissingKeyOnce(normalizedKey, selected);
         }
         return value;
      }

      String builtinDefault = this.resolveBuiltinDefaultString(normalizedKey);
      if (builtinDefault != null) {
         return builtinDefault;
      }

      this.warnMissingKeyOnce(normalizedKey, selected);
      return "<MISSING MESSAGE: " + normalizedKey + ">";
   }

   public String get(String key, Object... replacements) {
      String message = this.get(key);
      if (replacements == null) {
         return message;
      }

      for(int index = 0; index + 1 < replacements.length; index += 2) {
         message = message.replace(String.valueOf(replacements[index]), String.valueOf(replacements[index + 1]));
      }

      return message;
   }

   public String getIfPresent(String key) {
      String normalizedKey = key == null ? "" : key.trim();
      if (normalizedKey.isEmpty()) {
         return null;
      }

      Language selected = this.selectedLanguage;
      String value = this.resolveStringValue(selected, normalizedKey);
      if (value != null) {
         return value;
      }

      Language fallback = this.fallbackLanguage;
      return this.resolveStringValue(fallback, normalizedKey);
   }

   public List<String> getStringList(String key) {
      String normalizedKey = key == null ? "" : key.trim();
      if (normalizedKey.isEmpty()) {
         return Collections.emptyList();
      }

      Language selected = this.selectedLanguage;
      List<String> value = this.resolveFlexibleLines(selected, normalizedKey);
      if (value != null) {
         return value;
      }

      Language fallback = this.fallbackLanguage;
      value = this.resolveFlexibleLines(fallback, normalizedKey);
      if (value != null) {
         if (this.shouldWarnForFallbackMiss(selected)) {
            this.warnMissingKeyOnce(normalizedKey, selected);
         }
         return value;
      }

      List<String> builtinDefault = this.resolveBuiltinDefaultLines(normalizedKey);
      if (builtinDefault != null) {
         return builtinDefault;
      }

      this.warnMissingKeyOnce(normalizedKey, selected);
      return Collections.emptyList();
   }

   public List<String> getFlexibleLines(String key, Object... replacements) {
      List<String> rawLines = this.getStringList(key);
      if (rawLines.isEmpty()) {
         return rawLines;
      }

      List<String> formattedLines = new ArrayList<String>(rawLines.size());
      for(String line : rawLines) {
         String formatted = line;
         if (replacements != null) {
            for(int index = 0; index + 1 < replacements.length; index += 2) {
               formatted = formatted.replace(String.valueOf(replacements[index]), String.valueOf(replacements[index + 1]));
            }
         }

         formattedLines.add(formatted);
      }

      return formattedLines;
   }

   public void send(CommandSender sender, String key, Object... replacements) {
      if (sender != null) {
         sender.sendMessage(ChatUtils.fixColors(this.get(key, replacements)));
      }
   }

   public void send(Player player, String key, Object... replacements) {
      this.send((CommandSender)player, key, replacements);
   }

   public Collection<Language> getLanguages() {
      return this.languages.values();
   }

   public Language getSelectedLanguage() {
      return this.selectedLanguage;
   }

   public boolean hasLanguage(String code) {
      return code != null && this.languages.containsKey(normalizeCode(code).toLowerCase(Locale.ROOT));
   }

   private void ensureLanguageDirectory() {
      if (!this.languageDirectory.exists()) {
         FileUtils.mkdir(this.languageDirectory);
      }
   }

   private void migrateLegacyLangFile() {
      File legacyFile = new File(this.main.getDataFolder(), "lang.yml");
      File targetFile = new File(this.languageDirectory, DEFAULT_LANGUAGE + ".yml");
      if (legacyFile.exists() && !targetFile.exists()) {
         try {
            Files.copy(legacyFile.toPath(), targetFile.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
            this.main.info("Migrated lang.yml to lang/" + DEFAULT_LANGUAGE + ".yml.");
         } catch (IOException exception) {
            this.main.warning(Lang.WARN_LANGUAGE_MIGRATION_FAILED.toString());
         }
      }
   }

   private void copyBundledLanguages() {
      for(String code : BUNDLED_LANGUAGES) {
         File target = new File(this.languageDirectory, code + ".yml");
         if (target.exists()) {
            continue;
         }

         InputStream inputStream = this.main.getResource("lang/" + code + ".yml");
         if (inputStream != null) {
            FileUtils.copy(inputStream, target);
         }
      }
   }

   private Language loadLanguageFile(File file, String fallbackCode, boolean logFailures) {
      if (file == null || !file.exists()) {
         return null;
      }

      YamlLoadAssistant.Result result = YamlLoadAssistant.load(file);
      if (!result.hasConfiguration()) {
         if (logFailures) {
            this.main.warning("Warning: language file '" + file.getName() + "' could not be loaded. " + result.getError());
         }

         return null;
      }

      if (logFailures) {
         for(String warning : result.getWarnings()) {
            this.main.warning("Warning: language file '" + file.getName() + "' " + warning);
         }
      }

      return this.toLanguage(file, fallbackCode, result.getConfiguration());
   }

   private Language createEnumFallbackLanguage() {
      Map<String, String> values = new LinkedHashMap<>();
      values.put("LANGUAGE.CODE", DEFAULT_LANGUAGE);
      values.put("LANGUAGE.NAME", "English");
      values.put("LANGUAGE.AUTHOR", "Zamin");
      values.put("GUI.NAVIGATION.PREVIOUS", "&ePrevious Page");
      values.put("GUI.NAVIGATION.NEXT", "&eNext Page");
      values.put("GUI.NAVIGATION.BACK", "&aBack");
      values.put("GUI.BUTTONS.PREVIOUS_PAGE", "&e&lPrevious page");
      values.put("GUI.BUTTONS.NEXT_PAGE", "&e&lNext page");
      values.put("GUI.BUTTONS.GO_BACK.NAME", "&c&lGo back to categories");
      values.put("GUI.LORE.ITEM.BUY_PRICE", "&7Buy price: &c%buy%");
      values.put("GUI.LORE.ITEM.SELL_PRICE", "&7Sell price: &a%sell%");
      values.put("GUI.LORE.BUY_MENU.PRICE", "&7Buy price: &c%buy%");
      values.put("GUI.LORE.SELL_MENU.PRICE", "&7Sell price: &a%sell%");
      values.put("GUI.LORE.SELL_MENU.SELL_ALL_PRICE", "&7Sell all for: &a%sell%");
      values.put("MSG.RISK.NOTIFY.ADMINS", "&cZaminShop detected %count% active economy risk issue(s). Use /zaminshop risk list.");
      values.put("MSG.RISK.LIST.ENTRY", "&8• &f%riskId% &7[%level%] &8| &f%shop%/%item% &8| &7%material% &8| &7buy=&f%buy% &7sell=&f%sell% &8| &7%reason%");
      values.put("MSG.RISK.LIST.CONFIRM.BUTTON", "&a[Confirm]");
      values.put("MSG.RISK.LIST.CONFIRM.HOVER", "&7Click to confirm risk &f%riskId%&7 for &f%shop%/%item%");
      values.put("MSG.VALIDATE.CAPABILITIES", "&8• &7Capabilities: flattening=&f%flattening%&7, customModelData=&f%customModelData%&7, hexColors=&f%hexColors%&7, modernSounds=&f%modernSounds%");
      values.put("MSG.VALIDATE.COMPATIBILITY.ERROR", "&cCompatibility error: &f%detail%");
      values.put("MSG.VALIDATE.COMPATIBILITY.WARNING", "&eCompatibility warning: &f%detail%");
      values.put("MSG.VALIDATE.MENU.SUMMARY", "&8• &7Menus: &f%errors%&c error(s)&7, &f%warnings%&e warning(s)");
      values.put("MSG.VALIDATE.MENU.FILE", "&8• &7Menu file: &f%file%");
      values.put("MSG.VALIDATE.MENU.DIAGNOSTIC", "&8  %severity% &7%detail%");
      values.put("MSG.VALIDATE.MORE", "&8• &7... and &f%count% &7more diagnostics in the console report.");
      values.put("MSG.VALIDATE.MENU.MORE", "&8• &7... and &f%count% &7more menu diagnostics.");
      values.put("MSG.LANGUAGE.LIST.ENTRY", "&a%name% &8(%code%) &7by %author%%current%");
      values.put("MSG.LANGUAGE.LIST.CURRENT", " &a(Current)");
      values.put("MSG.LANGUAGE.LIST.BUTTON", "&e[Use]");
      values.put("MSG.LANGUAGE.LIST.HOVER", "&7Switch language to &f%name% &8(%code%)");
      Map<String, List<String>> lists = this.createDefaultLists();
      for(Lang entry : Lang.values()) {
         values.put(entry.getPath(), entry.getDefaultValue());
      }

      return new Language(DEFAULT_LANGUAGE, "English", "Zamin", null, values, lists);
   }

   private Language toLanguage(File file, String fallbackCode, YamlConfiguration config) {
      Map<String, String> values = new LinkedHashMap<>();
      Map<String, List<String>> lists = new LinkedHashMap<>();
      this.collectLanguageEntries(config, null, values, lists);

      if (!config.contains("LANGUAGE.CODE") || !config.contains("LANGUAGE.NAME")) {
         this.main.warning("Warning: language file '" + file.getName() + "' is missing LANGUAGE metadata.");
      }

      String code = normalizeCode(fallbackCode);
      String configuredCode = normalizeCode(config.getString("LANGUAGE.CODE", fallbackCode));
      if (!configuredCode.equalsIgnoreCase(code)) {
         this.main.warning("Warning: language file '" + file.getName() + "' declares LANGUAGE.CODE='" + configuredCode + "'. Using file name '" + code + "' as the authoritative locale code.");
      }

      String name = config.getString("LANGUAGE.NAME", code);
      String author = config.getString("LANGUAGE.AUTHOR", "Zamin");
      return new Language(code, name, author, file, values, lists);
   }

   /**
    * Walk the language tree without relying on Bukkit path parsing during iteration.
    * Older runtimes are especially sensitive to dotted keys, so this keeps the loaded
    * message map aligned with the keys exactly as they appear in the file.
    */
   private void collectLanguageEntries(ConfigurationSection section, String prefix, Map<String, String> values, Map<String, List<String>> lists) {
      for(Map.Entry<String, Object> entry : section.getValues(false).entrySet()) {
         String key = prefix == null || prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
         Object value = entry.getValue();
         if (value instanceof ConfigurationSection) {
            this.collectLanguageEntries((ConfigurationSection)value, key, values, lists);
            continue;
         }

         if (value instanceof List) {
            lists.put(key, section.getStringList(entry.getKey()));
            continue;
         }

         values.put(key, value == null ? "" : String.valueOf(value));
      }
   }

   private Language loadBundledLanguage(String code) {
      InputStream inputStream = this.main.getResource("lang/" + code + ".yml");
      if (inputStream == null) {
         return null;
      }

      try (InputStream stream = inputStream; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
         byte[] buffer = new byte[4096];
         int read;
         while((read = stream.read(buffer)) != -1) {
            output.write(buffer, 0, read);
         }

         String rawYaml = new String(output.toByteArray(), StandardCharsets.UTF_8);
         YamlLoadAssistant.Result result = YamlLoadAssistant.loadFromString(rawYaml);
         return result.hasConfiguration() ? this.toLanguage(null, code, result.getConfiguration()) : null;
      } catch (IOException exception) {
         return null;
      }
   }

   private Language mergeWithFallback(Language primary, Language fallback) {
      if (primary == null || fallback == null || primary == fallback) {
         return primary;
      }

      Map<String, String> mergedMessages = new LinkedHashMap<String, String>(fallback.getMessages());
      mergedMessages.putAll(primary.getMessages());
      Map<String, List<String>> mergedLists = new LinkedHashMap<String, List<String>>(fallback.getLists());
      mergedLists.putAll(primary.getLists());
      return new Language(primary.getCode(), primary.getName(), primary.getAuthor(), primary.getFile(), mergedMessages, mergedLists);
   }

   private void migrateMissingKeys(File file, Language fallback) {
      if (file == null || fallback == null || !file.exists()) {
         return;
      }

      Language current = this.loadLanguageFile(file, file.getName().replace(".yml", ""), false);
      if (current == null) {
         return;
      }

      List<Map.Entry<String, String>> missing = new ArrayList<>();
      for(Map.Entry<String, String> entry : fallback.getMessages().entrySet()) {
         if (!current.getMessages().containsKey(entry.getKey()) && !this.containsLiteralKey(file, entry.getKey())) {
            missing.add(entry);
         }
      }

      List<Map.Entry<String, List<String>>> missingLists = new ArrayList<>();
      for(Map.Entry<String, List<String>> entry : fallback.getLists().entrySet()) {
         if (!current.getLists().containsKey(entry.getKey()) && !this.containsLiteralKey(file, entry.getKey())) {
            missingLists.add(entry);
         }
      }

      if (missing.isEmpty() && missingLists.isEmpty()) {
         return;
      }

      try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8, StandardOpenOption.APPEND)) {
         writer.newLine();
         writer.write("# Added by ZaminShop language migration");
         writer.newLine();
         for(Map.Entry<String, String> entry : missing) {
            writer.write(entry.getKey());
            writer.write(": ");
            writer.write(quoteYaml(entry.getValue()));
            writer.newLine();
         }
         for(Map.Entry<String, List<String>> entry : missingLists) {
            writer.write(entry.getKey());
            writer.write(":");
            writer.newLine();
            for(String value : entry.getValue()) {
               writer.write("  - ");
               writer.write(quoteYaml(value));
               writer.newLine();
            }
         }
      } catch (IOException exception) {
         this.main.warning("Warning: could not append missing language keys to " + file.getName() + ". Fallback messages may be used.");
         return;
      }

      int added = missing.size() + missingLists.size();
      this.main.info("Added " + added + " missing translation key" + (added == 1 ? "" : "s") + " to " + file.getName() + ".");
   }

   private boolean containsLiteralKey(File file, String key) {
      if (file == null || key == null || key.trim().isEmpty() || !file.isFile()) {
         return false;
      }

      try {
         String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
         return Pattern.compile("(?m)^" + Pattern.quote(key) + "\\s*:").matcher(content).find();
      } catch (IOException exception) {
         return false;
      }
   }

   private void validatePlaceholders(Language language, Language fallback) {
      for(Map.Entry<String, String> entry : fallback.getMessages().entrySet()) {
         String localized = language.get(entry.getKey());
         if (localized == null) {
            continue;
         }

         Set<String> expected = extractPlaceholders(entry.getValue());
         Set<String> actual = extractPlaceholders(localized);
         for(String placeholder : expected) {
            if (!actual.contains(placeholder)) {
               String warningKey = language.getCode() + ":" + entry.getKey() + ":" + placeholder;
               if (this.warnedPlaceholderIssues.add(warningKey)) {
                  this.main.warning("Warning: translation key '" + entry.getKey() + "' in " + language.getCode() + ".yml is missing placeholder " + placeholder + ".");
               }
            }
         }
      }
   }

   private void warnMissingKeyOnce(String key, Language selected) {
      String code = selected == null ? this.requestedLanguageCode : selected.getCode();
      String warningKey = code + ":" + key;
      if (this.warnedMissingKeys.add(warningKey)) {
         this.main.warning("Warning: missing translation key '" + key + "' in " + code + ".yml. Falling back to " + DEFAULT_LANGUAGE + ".yml.");
      }
   }

   private boolean shouldWarnForFallbackMiss(Language selected) {
      return selected != null && !DEFAULT_LANGUAGE.equalsIgnoreCase(selected.getCode());
   }

   private String resolveStringValue(Language language, String key) {
      if (language == null) {
         return null;
      }

      String directValue = language.get(key);
      if (directValue != null) {
         return directValue;
      }

      String aliasKey = LanguageKeyAliases.resolveStringKey(key);
      if (aliasKey != null) {
         String aliasValue = language.get(aliasKey);
         if (aliasValue != null) {
            return aliasValue;
         }
      }

      LanguageKeyAliases.IndexedListAlias indexedAlias = LanguageKeyAliases.resolveIndexedListKey(key);
      if (indexedAlias == null) {
         return null;
      }

      List<String> lines = language.getList(indexedAlias.getListKey());
      return lines != null && indexedAlias.getIndex() >= 0 && indexedAlias.getIndex() < lines.size() ? lines.get(indexedAlias.getIndex()) : null;
   }

   private List<String> resolveListValue(Language language, String key) {
      if (language == null) {
         return null;
      }

      List<String> directValue = language.getList(key);
      if (directValue != null) {
         return directValue;
      }

      String aliasKey = LanguageKeyAliases.resolveListKey(key);
      return aliasKey == null ? null : language.getList(aliasKey);
   }

   private List<String> resolveFlexibleLines(Language language, String key) {
      List<String> listValue = this.resolveListValue(language, key);
      if (listValue != null) {
         return listValue;
      }

      String directValue = this.resolveStringValue(language, key);
      return directValue == null ? null : Collections.singletonList(directValue);
   }

   private static Set<String> extractPlaceholders(String value) {
      Set<String> placeholders = new LinkedHashSet<>();
      if (value == null) {
         return placeholders;
      }

      Matcher matcher = PLACEHOLDER_PATTERN.matcher(value);
      while(matcher.find()) {
         placeholders.add(matcher.group());
      }

      return placeholders;
   }

   private static String quoteYaml(String value) {
      String safeValue = value == null ? "" : value;
      return "\"" + safeValue.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "\\r").replace("\n", "\\n") + "\"";
   }

   private Map<String, List<String>> createDefaultLists() {
      Map<String, List<String>> lists = new LinkedHashMap<>();
      lists.put("HELP.HEADER", java.util.Arrays.asList("&a--------------------", "&a&lZaminShop &fHelp &7(%page%/%max_page%)", "&a--------------------"));
      lists.put("HELP.FOOTER", java.util.Arrays.asList("&a--------------------"));
      lists.put("HELP.PLAYER", java.util.Arrays.asList("/shop :: Open shop menu", "/shop help :: Show player help", "/shop favorite :: Open favorites", "/shop recent :: Open recent transactions", "/shop search <item> :: Search shop items", "/shop sell :: Open the sell GUI"));
      lists.put("HELP.ADMIN", java.util.Arrays.asList("/zaminshop help :: Show admin help", "/zaminshop reload :: Reload plugin", "/zaminshop validate :: Validate shops", "/zaminshop risk list :: List economy risks", "/zaminshop language :: Manage languages"));
      lists.put("GUI.ACCESS.ITEM_NOACCESS.LORE", java.util.Arrays.asList("&cYou do not have permission to use this item."));
      lists.put("GUI.BUTTONS.GO_BACK.LORE", java.util.Arrays.asList("&7Click here to return", "&7to the shop directory"));
      lists.put("MSG.RISK.LIST.HEADER", java.util.Arrays.asList("&8&m--------------------------------------------------", "&a&lRisk Guard &7(%count% active)", "&7Review each critical finding before confirming it.", "&8&m--------------------------------------------------"));
      lists.put("MSG.RISK.LIST.FOOTER", java.util.Arrays.asList("&8&m--------------------------------------------------"));
      lists.put("MSG.VALIDATE.HEADER", java.util.Arrays.asList("&8&m--------------------------------------------------", "&a&lValidation Report", "&8• &7Config version: &f%configVersion%", "&8• &7Server version: &f%serverVersion%", "&8&m--------------------------------------------------"));
      lists.put("MSG.LANGUAGE.LIST.HEADER", java.util.Arrays.asList("&8&m--------------------", "&a&lZaminShop &fLanguages", "&8&m--------------------"));
      lists.put("MSG.LANGUAGE.LIST.FOOTER", java.util.Arrays.asList("&8&m--------------------"));
      return lists;
   }

   private String resolveBuiltinDefaultString(String key) {
      for(Lang entry : Lang.values()) {
         if (entry.getPath().equals(key)) {
            return entry.getDefaultValue();
         }
      }

      return null;
   }

   private List<String> resolveBuiltinDefaultLines(String key) {
      List<String> lines = this.builtinDefaultLists.get(key);
      if (lines != null) {
         return lines;
      }

      String directValue = this.resolveBuiltinDefaultString(key);
      return directValue == null ? null : Collections.singletonList(directValue);
   }

   private static String normalizeCode(String code) {
      return code == null ? DEFAULT_LANGUAGE : code.trim().replace('-', '_');
   }
}
