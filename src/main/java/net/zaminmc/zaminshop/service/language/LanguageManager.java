package net.zaminmc.zaminshop.service.language;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.FileUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import net.zaminmc.zaminshop.service.notification.NotificationKey;

public class LanguageManager {
   public static final String DEFAULT_LANGUAGE = "en_US";
   private static final String[] BUNDLED_LANGUAGES = new String[]{"en_US"};
   private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("%[A-Za-z0-9_]+%");
   private final ZaminShopPlugin main;
   private final File languageDirectory;
   private final Set<String> warnedMissingKeys = ConcurrentHashMap.newKeySet();
   private final Set<String> warnedPlaceholderIssues = ConcurrentHashMap.newKeySet();
   private volatile String requestedLanguageCode = DEFAULT_LANGUAGE;
   private volatile Map<String, Language> languages = Collections.emptyMap();
   private volatile Language selectedLanguage;
   private volatile Language fallbackLanguage;

   public LanguageManager(ZaminShopPlugin main) {
      this.main = main;
      this.languageDirectory = new File(main.getDataFolder(), "lang");
   }

   public synchronized void reload(String selectedCode) {
      this.warnedMissingKeys.clear();
      this.warnedPlaceholderIssues.clear();
      this.requestedLanguageCode = normalizeCode(selectedCode == null || selectedCode.trim().isEmpty() ? DEFAULT_LANGUAGE : selectedCode);
      this.ensureLanguageDirectory();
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
         this.main.debug("Language | selected " + selected.getName() + " (" + selected.getCode() + ")");
      }
   }

   public String get(String key) {
      String normalizedKey = lookupKey(key);
      if (normalizedKey.isEmpty()) {
         return "";
      }

      Language selected = this.selectedLanguage;
      String value = this.resolveStringValue(selected, normalizedKey);
      if (value != null) {
         return this.applyInternalPlaceholders(value);
      }

      Language fallback = this.fallbackLanguage;
      value = this.resolveStringValue(fallback, normalizedKey);
      if (value != null) {
         if (this.shouldWarnForFallbackMiss(selected)) {
            this.warnMissingKeyOnce(normalizedKey, selected);
         }
         return this.applyInternalPlaceholders(value);
      }

      this.warnMissingKeyOnce(normalizedKey, selected);
      return key == null ? normalizedKey : key;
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
      String normalizedKey = lookupKey(key);
      if (normalizedKey.isEmpty()) {
         return null;
      }

      Language selected = this.selectedLanguage;
      String value = this.resolveStringValue(selected, normalizedKey);
      if (value != null) {
         return this.applyInternalPlaceholders(value);
      }

      Language fallback = this.fallbackLanguage;
      return this.applyInternalPlaceholders(this.resolveStringValue(fallback, normalizedKey));
   }

   public List<String> getStringList(String key) {
      String normalizedKey = lookupKey(key);
      if (normalizedKey.isEmpty()) {
         return Collections.emptyList();
      }

      Language selected = this.selectedLanguage;
      List<String> value = this.resolveFlexibleLines(selected, normalizedKey);
      if (value != null) {
         return this.applyInternalPlaceholders(value);
      }

      Language fallback = this.fallbackLanguage;
      value = this.resolveFlexibleLines(fallback, normalizedKey);
      if (value != null) {
         if (this.shouldWarnForFallbackMiss(selected)) {
            this.warnMissingKeyOnce(normalizedKey, selected);
         }
         return this.applyInternalPlaceholders(value);
      }

      this.warnMissingKeyOnce(normalizedKey, selected);
      return Collections.singletonList(key == null ? normalizedKey : key);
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
      if (sender == null) {
         return;
      }

      List<String> lines = this.getFlexibleLines(key, replacements);
      for(String line : lines) {
         if (line != null && line.isEmpty()) {
            continue;
         }
         sender.sendMessage(ChatUtils.fixColors(line));
      }
   }

   public void send(Player player, String key, Object... replacements) {
      this.send((CommandSender)player, key, replacements);
   }

   private String applyInternalPlaceholders(String value) {
      if (value == null || value.isEmpty()) {
         return value;
      }

      return value.replace("%prefix%", this.resolveRawPrefix());
   }

   public String getPrefix() {
      return this.applyInternalPlaceholders(this.resolveRawPrefix());
   }

   private List<String> applyInternalPlaceholders(List<String> values) {
      if (values == null || values.isEmpty()) {
         return values;
      }

      List<String> resolved = new ArrayList<String>(values.size());
      for (String value : values) {
         resolved.add(this.applyInternalPlaceholders(value));
      }
      return resolved;
   }

   private String resolveRawPrefix() {
      String configured = this.resolveStringValue(this.selectedLanguage, lookupKey(Lang.PREFIX.getPath()));
      if (configured != null) {
         return configured;
      }

      configured = this.resolveStringValue(this.fallbackLanguage, lookupKey(Lang.PREFIX.getPath()));
      return configured == null ? Lang.PREFIX.getDefaultValue() : configured;
   }

   /**
    * Sends a localized routine notice through the shared notification limiter.
    *
    * @param player message recipient
    * @param notificationKey semantic message type used for throttling
    * @param languageKey configured language path
    * @param replacements placeholder pairs applied before delivery
    */
   public void sendNotice(Player player, NotificationKey notificationKey, String languageKey, Object... replacements) {
      if (player == null || notificationKey == null) {
         return;
      }

      List<String> lines = this.getFlexibleLines(languageKey, replacements);
      if (lines.isEmpty()) {
         return;
      }

      StringBuilder messageBuilder = new StringBuilder();
      for(String line : lines) {
         if (line != null && line.isEmpty()) {
            continue;
         }
         if (messageBuilder.length() > 0) {
            messageBuilder.append('\n');
         }
         messageBuilder.append(ChatUtils.fixColors(line));
      }
      String message = messageBuilder.toString();
      if (message.isEmpty()) {
         return;
      }
      if (this.main.getNotificationService() == null) {
         player.sendMessage(message);
         return;
      }

      this.main.getNotificationService().send(player, notificationKey, message);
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

   private void copyBundledLanguages() {
      for(String code : BUNDLED_LANGUAGES) {
         File target = new File(this.languageDirectory, code + ".yml");
         InputStream inputStream = this.main.getResource("lang/" + code + ".yml");
         if (inputStream == null) {
            continue;
         }

         if (!target.exists()) {
            FileUtils.copy(inputStream, target);
            continue;
         }
      }
   }

   private Language loadLanguageFile(File file, String fallbackCode, boolean logFailures) {
      if (file == null || !file.exists()) {
         return null;
      }

      YamlLoader.Result result = YamlLoader.load(file);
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
      values.put(lookupKey("LANGUAGE.CODE"), DEFAULT_LANGUAGE);
      values.put(lookupKey("LANGUAGE.NAME"), "English");
      values.put(lookupKey("LANGUAGE.AUTHOR"), "Zamin");
      values.put(lookupKey("GUI.NAVIGATION.PREVIOUS"), "&ePrevious Page");
      values.put(lookupKey("GUI.NAVIGATION.NEXT"), "&eNext Page");
      values.put(lookupKey("GUI.NAVIGATION.BACK"), "&aBack");
      values.put(lookupKey("GUI.BUTTONS.PREVIOUS_PAGE"), "&e&lPrevious page");
      values.put(lookupKey("GUI.BUTTONS.NEXT_PAGE"), "&e&lNext page");
      values.put(lookupKey("GUI.BUTTONS.GO_BACK.NAME"), "&c&lGo back to categories");
      values.put(lookupKey("GUI.LORE.ITEM.BUY_PRICE"), "&7Buy price: &c%buy%");
      values.put(lookupKey("GUI.LORE.ITEM.SELL_PRICE"), "&7Sell price: &a%sell%");
      values.put(lookupKey("GUI.LORE.BUY_MENU.PRICE"), "&7Buy price: &c%buy%");
      values.put(lookupKey("GUI.LORE.SELL_MENU.PRICE"), "&7Sell price: &a%sell%");
      values.put(lookupKey("GUI.LORE.SELL_MENU.SELL_ALL_PRICE"), "&7Sell all for: &a%sell%");
      values.put(lookupKey("MSG.OVERWATCHER.NOTIFY.ADMINS"), "&cZaminShop detected %count% unsafe price configuration(s). Use /zaminshop dump.");
      values.put(lookupKey("MSG.OVERWATCHER.LIST.ENTRY"), "&8- &f%findingId% &7[%level%] &8| &f%shop%/%item% &8| &7%material% &8| &7buy=&f%buy% &7sell=&f%sell% &8| &7%reason%");
      values.put(lookupKey("MSG.OVERWATCHER.LIST.CONFIRM.BUTTON"), "&a[Confirm]");
      values.put(lookupKey("MSG.OVERWATCHER.LIST.CONFIRM.HOVER"), "&7Click to confirm finding &f%findingId%&7 for &f%shop%/%item%");
      values.put(lookupKey("MSG.LANGUAGE.LIST.ENTRY"), "&a%name% &8(%code%) &7by %author%%current%");
      values.put(lookupKey("MSG.LANGUAGE.LIST.CURRENT"), " &a(Current)");
      values.put(lookupKey("MSG.LANGUAGE.LIST.BUTTON"), "&e[Use]");
      values.put(lookupKey("MSG.LANGUAGE.LIST.HOVER"), "&7Switch language to &f%name% &8(%code%)");
      values.put(lookupKey("LOG.TRANSACTION.BUY_COMMAND"), "%player% bought %amount% x %command% command for %price% from %shop% shop");
      values.put(lookupKey("LOG.TRANSACTION.BUY_ENCHANTMENT"), "%player% bought %enchantment% enchantment for %price% from %shop% shop");
      values.put(lookupKey("LOG.TRANSACTION.BUY_PERMISSION"), "%player% bought %permission% permission for %price% from %shop% shop");
      values.put(lookupKey("LOG.TRANSACTION.BUY_ITEM"), "%player% bought %amount% x %item% for %price% from %shop% shop");
      values.put(lookupKey("LOG.TRANSACTION.SELL_ITEM"), "%player% sold %amount% x %item% for %price% to %shop% shop");
      values.put(lookupKey("LOG.TRANSACTION.SELL_ALL"), "%player% sold all %amount% x %item% for %price% to %shop% shop");
      Map<String, List<String>> lists = this.createDefaultLists();
      for(Lang entry : Lang.values()) {
         values.put(lookupKey(entry.getPath()), entry.getDefaultValue());
      }

      return new Language(DEFAULT_LANGUAGE, "English", "Zamin", null, values, lists);
   }

   private Language toLanguage(File file, String fallbackCode, YamlConfiguration config) {
      Map<String, String> values = new LinkedHashMap<>();
      Map<String, List<String>> lists = new LinkedHashMap<>();
      this.collectLanguageEntries(config, null, values, lists);

      if (!config.contains(lookupKey("LANGUAGE.CODE")) || !config.contains(lookupKey("LANGUAGE.NAME"))) {
         this.main.warning("Warning: language file '" + file.getName() + "' is missing LANGUAGE metadata.");
      }

      String code = normalizeCode(fallbackCode);
      String configuredCode = normalizeCode(config.getString(lookupKey("LANGUAGE.CODE"), fallbackCode));
      if (!configuredCode.equalsIgnoreCase(code)) {
         this.main.warning("Warning: language file '" + file.getName() + "' declares LANGUAGE.CODE='" + configuredCode + "'. Using file name '" + code + "' as the authoritative locale code.");
      }

      String name = config.getString(lookupKey("LANGUAGE.NAME"), code);
      String author = config.getString(lookupKey("LANGUAGE.AUTHOR"), "Zamin");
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
         YamlLoader.Result result = YamlLoader.loadFromString(rawYaml);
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

      return language.get(key);
   }

   private List<String> resolveListValue(Language language, String key) {
      if (language == null) {
         return null;
      }

      return language.getList(key);
   }

   private List<String> resolveFlexibleLines(Language language, String key) {
      List<String> listValue = this.resolveListValue(language, key);
      if (listValue != null) {
         return listValue;
      }

      String directValue = this.resolveStringValue(language, key);
      if (directValue == null) {
         return null;
      }

      if (directValue.indexOf('\n') >= 0) {
         String[] parts = directValue.split("\\r?\\n", -1);
         List<String> lines = new ArrayList<String>(parts.length);
         Collections.addAll(lines, parts);
         return lines;
      }

      return Collections.singletonList(directValue);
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

   private Map<String, List<String>> createDefaultLists() {
      Map<String, List<String>> lists = new LinkedHashMap<>();
      lists.put(lookupKey("HELP.HEADER"), java.util.Arrays.asList("&a--------------------", "&a&lZaminShop &fHelp &7(%page%/%max_page%)", "&a--------------------"));
      lists.put(lookupKey("HELP.FOOTER"), java.util.Arrays.asList("&a--------------------"));
      lists.put(lookupKey("HELP.PLAYER"), java.util.Arrays.asList("/shop :: Open shop menu", "/shop help :: Show player help", "/shop favorite :: Open favorites", "/shop recent :: Open recent transactions", "/shop search <item> :: Search shop items", "/shop sell :: Open the sell GUI"));
      lists.put(lookupKey("HELP.ADMIN"), java.util.Arrays.asList("/zaminshop help :: Show admin help", "/zaminshop lookup :: Show the exact material syntax for the item in your hand", "/zaminshop dump :: Create a support paste", "/zaminshop reload :: Reload plugin", "/zaminshop blocklink add <shop> :: Link a block to a shop or pack", "/zaminshop blocklink remove :: Remove a block link", "/zaminshop blocklink list [shop] :: List linked blocks", "/zaminshop blocklink clear <shop> :: Clear links for a shop", "/zaminshop language :: Manage languages"));
      lists.put(lookupKey("GUI.ACCESS.ITEM_NOACCESS.LORE"), java.util.Arrays.asList("&cYou do not have permission to use this item."));
      lists.put(lookupKey("GUI.BUTTONS.GO_BACK.LORE"), java.util.Arrays.asList("&7Click here to return", "&7to the shop directory"));
      lists.put(lookupKey("MSG.OVERWATCHER.LIST.HEADER"), java.util.Arrays.asList("&8&m--------------------------------------------------", "&a&lZaminShop Price Safety &7(%count% active)", "&7Review each unsafe price before confirming it.", "&8&m--------------------------------------------------"));
      lists.put(lookupKey("MSG.OVERWATCHER.LIST.FOOTER"), java.util.Arrays.asList("&8&m--------------------------------------------------"));
      lists.put(lookupKey("MSG.LANGUAGE.LIST.HEADER"), java.util.Arrays.asList("&8&m--------------------", "&a&lZaminShop &fLanguages", "&8&m--------------------"));
      lists.put(lookupKey("MSG.LANGUAGE.LIST.FOOTER"), java.util.Arrays.asList("&8&m--------------------"));
      lists.put(lookupKey("MSG.HOOKS.HEADER"), java.util.Arrays.asList("&8&m--------------------------------------------------", "&a&lZaminShop &fHooks", "&8&m--------------------------------------------------"));
      lists.put(lookupKey("MSG.HOOKS.FOOTER"), java.util.Arrays.asList("&8&m--------------------------------------------------"));
      lists.put(lookupKey("MSG.SELLGUI.SOLD.LINES"), java.util.Arrays.asList("&8- &f%amount%x &7%item% &8-> &a%money%"));
      return lists;
   }

   private static String lookupKey(String key) {
      String normalized = key == null ? "" : key.trim();
      if (normalized.isEmpty()) {
         return "";
      }
      if ("PREFIX".equals(normalized)) {
         return "prefix";
      }
      if ("LANG.CONSOLE".equals(normalized)) {
         return "common.console";
      }
      if (normalized.startsWith("LANGUAGE.")) {
         return "language." + legacyTail(normalized.substring("LANGUAGE.".length()));
      }
      if (normalized.startsWith("HELP.")) {
         return "help." + legacyTail(normalized.substring("HELP.".length()));
      }
      if (normalized.startsWith("GUI.")) {
         return "gui." + legacyTail(normalized.substring("GUI.".length()));
      }
      if (normalized.startsWith("DIALOG.")) {
         return "titles." + legacyTail(normalized.substring("DIALOG.".length()));
      }
      if (normalized.startsWith("LOG.TRANSACTION.")) {
         return "logs.transactions." + legacyTail(normalized.substring("LOG.TRANSACTION.".length()));
      }
      if (normalized.startsWith("WARN.")) {
         return "logs.warnings." + legacyTail(normalized.substring("WARN.".length()));
      }
      if (normalized.startsWith("MSG.NUMBERFORMAT.SHORTSCALE.")) {
         return "formatting.number.short-scale." + legacyTail(normalized.substring("MSG.NUMBERFORMAT.SHORTSCALE.".length()));
      }
      if (normalized.startsWith("MSG.INPUT.")) {
         return "input." + legacyTail(normalized.substring("MSG.INPUT.".length()));
      }
      if ("MSG.SELLGUI.INVALID.ITEM".equals(normalized)) {
         return "messages.sellgui.invalid-item";
      }
      if ("MSG.SELLGUI.NO.ITEMS".equals(normalized)) {
         return "messages.sellgui.no-items";
      }
      if ("MSG.SELLGUI.SOLD.LINES".equals(normalized)) {
         return "messages.sellgui.sold-lines";
      }
      if (normalized.startsWith("MSG.HOOKS.")) {
         return "debug.hooks." + legacyTail(normalized.substring("MSG.HOOKS.".length()));
      }
      if (normalized.startsWith("MSG.OVERWATCHER.")) {
         return "admin.price-safety." + legacyTail(normalized.substring("MSG.OVERWATCHER.".length()));
      }
      if (normalized.startsWith("SHOP.PERMISSION.")) {
         return "shop.permission." + legacyTail(normalized.substring("SHOP.PERMISSION.".length()));
      }
      if (normalized.startsWith("MSG.")) {
         return "messages." + legacyTail(normalized.substring("MSG.".length()));
      }
      return normalized.toLowerCase(Locale.ROOT).replace('_', '-');
   }

   private static String legacyTail(String tail) {
      return tail.toLowerCase(Locale.ROOT).replace('_', '-');
   }

   private static String normalizeCode(String code) {
      return code == null ? DEFAULT_LANGUAGE : code.trim().replace('-', '_');
   }
}
