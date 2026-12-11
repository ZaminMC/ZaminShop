package net.zaminmc.zaminshop.config.settings;

import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.config.ConfigSnapshot;
import net.zaminmc.zaminshop.data.DataManager;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public final class SettingsLoader {
   private SettingsLoader() {
   }

   public static SettingsLoadResult load(ConfigSnapshot snapshot) {
      return load(
         snapshot == null ? null : config(snapshot.getConfigMain()),
         snapshot == null ? null : config(snapshot.getConfigCurrency()),
         snapshot == null ? null : config(snapshot.getConfigGuiSettings()),
         snapshot == null ? null : config(snapshot.getConfigShopDirectory()),
         snapshot == null ? null : snapshot.getShopConfigs()
      );
   }

   public static SettingsLoadResult load(FileConfiguration config, FileConfiguration currencyConfig, FileConfiguration guiSettingsConfig, FileConfiguration shopDirectoryConfig, Object shopConfigs) {
      FileConfiguration main = config;
      FileConfiguration currencies = currencyConfig == null ? main : currencyConfig;
      FileConfiguration gui = guiSettingsConfig == null ? main : guiSettingsConfig;
      FileConfiguration shopDirectory = shopDirectoryConfig == null ? gui : shopDirectoryConfig;
      List<String> warnings = new ArrayList<String>();

      CommandSettings commandSettings = buildCommandSettings(main);
      MenuSettings menuSettings = buildMenuSettings(main, gui, shopDirectory);
      ShopDefaultsSettings shopDefaultsSettings = buildShopDefaultsSettings(main, gui);
      SafetySettings safetySettings = buildSafetySettings(main);
      EconomySettings economySettings = buildEconomySettings(main, currencies);
      WebhookSettings webhookSettings = buildWebhookSettings(shopConfigs);
      LanguageSettings languageSettings = new LanguageSettings(main == null ? "en_US" : main.getString("language", "en_US"));
      BlockLinkSettings blockLinkSettings = buildBlockLinkSettings(main);
      IntegrationSettings integrationSettings = new IntegrationSettings(main == null ? "" : main.getString("integrations.spawner-provider", ""));
      DebugSettings debugSettings = buildDebugSettings(main);
      DatabaseSettings databaseSettings = buildDatabaseSettings(main);
      FormattingSettings formattingSettings = buildFormattingSettings(main, gui);
      LoggingSettings loggingSettings = buildLoggingSettings(main);
      DiagnosticsSettings diagnosticsSettings = buildDiagnosticsSettings(main);
      ItemMatchingSettings itemMatchingSettings = buildItemMatchingSettings(main);

      return new SettingsLoadResult(
         new SettingsSnapshot(
            commandSettings,
            menuSettings,
            shopDefaultsSettings,
            safetySettings,
            economySettings,
            webhookSettings,
            languageSettings,
            blockLinkSettings,
            integrationSettings,
            debugSettings,
            databaseSettings,
            formattingSettings,
            loggingSettings,
            diagnosticsSettings,
            itemMatchingSettings
         ),
         warnings
      );
   }

   private static CommandSettings buildCommandSettings(FileConfiguration config) {
      List<String> disabledHardcodedCommands = normalizeCommands(config == null ? null : config.getStringList("commands.disabled-hardcoded"));
      boolean worthCommandEnabled = config == null || config.getBoolean("commands.worth.enabled", true);
      List<String> worthCommandLabels = normalizeCommands(config == null ? null : config.getStringList("commands.worth.labels"));
      if (worthCommandLabels.isEmpty() && worthCommandEnabled) {
         worthCommandLabels.add("worth");
      }

      List<String> sellCommandLabels = normalizeCommands(config == null ? null : config.getStringList("commands.sell.labels"));
      if (sellCommandLabels.isEmpty()) {
         sellCommandLabels.add("sell");
      }

      List<String> sellAllAliases = normalizeCommands(config == null ? null : config.getStringList("commands.sell.subcommands.all.aliases"));
      if (sellAllAliases.isEmpty()) {
         sellAllAliases.add("all");
         sellAllAliases.add("a");
      }

      List<String> sellHandAliases = normalizeCommands(config == null ? null : config.getStringList("commands.sell.subcommands.hand.aliases"));
      if (sellHandAliases.isEmpty()) {
         sellHandAliases.add("hand");
         sellHandAliases.add("h");
      }

      List<String> sellHandAllAliases = normalizeCommands(config == null ? null : config.getStringList("commands.sell.subcommands.hand-all.aliases"));
      if (sellHandAllAliases.isEmpty()) {
         sellHandAllAliases = normalizeCommands(config == null ? null : config.getStringList("commands.sell.subcommands.handall.aliases"));
      }
      if (sellHandAllAliases.isEmpty()) {
         sellHandAllAliases.add("handall");
         sellHandAllAliases.add("ha");
      }

      boolean sellCommandEnabled = (config == null || config.getBoolean("commands.sell.enabled", true)) && !sellCommandLabels.isEmpty();
      return new CommandSettings(disabledHardcodedCommands, worthCommandEnabled, worthCommandLabels, sellCommandEnabled, sellCommandLabels, sellAllAliases, sellHandAliases, sellHandAllAliases);
   }

   private static MenuSettings buildMenuSettings(FileConfiguration config, FileConfiguration gui, FileConfiguration shopDirectory) {
      SettingsSearchMode mode = resolveSearchMode(config);
      boolean searchEnabled = config == null || config.getBoolean("shops.search.enabled", true);
      boolean searchOnUnknown = config != null && config.getBoolean("shops.search.on-unknown-shop-command", false);
      int searchMaxResults = Math.max(1, Math.min(45, config == null ? 45 : config.getInt("shops.search.max-results", 45)));
      boolean recentMenuEnabled = config == null || config.getBoolean("shops.recent.enabled", true);
      boolean recentShowBought = config == null || config.getBoolean("shops.recent.show-bought", true);
      boolean recentShowSold = config == null || config.getBoolean("shops.recent.show-sold", true);
      boolean recentMerge = config == null || config.getBoolean("shops.recent.merge-duplicate-items", true);
      int recentMax = Math.max(1, Math.min(54, gui == null ? (config == null ? 20 : config.getInt("shops.recent.max-records-per-player", 20)) : gui.getInt("recent.max-per-player", config == null ? 20 : config.getInt("shops.recent.max-records-per-player", 20))));
      boolean returnToShop = gui == null || gui.getBoolean("return-to-shop", true);
      return new MenuSettings(false, searchEnabled, mode, searchOnUnknown, searchMaxResults, recentMenuEnabled, recentShowBought, recentShowSold, recentMerge, recentMax, returnToShop);
   }

   private static ShopDefaultsSettings buildShopDefaultsSettings(FileConfiguration config, FileConfiguration gui) {
      boolean enableSellAll = gui == null || gui.getBoolean("enable-sell-all", config == null || config.getBoolean("selling.commands.sell-all.enabled", true));
      boolean enableBuyGui = gui == null || gui.getBoolean("enable-buy-gui", config == null || config.getBoolean("buying.gui.enabled", true));
      boolean enableSellGui = gui == null || gui.getBoolean("enable-sell-gui", config == null || config.getBoolean("selling.gui.enabled", true));
      boolean enableBulkBuyGui = gui == null || gui.getBoolean("enable-bulk-buy-gui", config == null || config.getBoolean("buying.bulk.enabled", true));
      boolean enableBulkSellGui = gui == null || gui.getBoolean("enable-bulk-sell-gui", config == null || config.getBoolean("selling.bulk.enabled", true));
      return new ShopDefaultsSettings(enableBuyGui, enableSellGui, enableBulkBuyGui, enableBulkSellGui, enableSellAll, false);
   }

   private static SafetySettings buildSafetySettings(FileConfiguration config) {
      return new SafetySettings(
         config == null || config.getBoolean("safety.transactions.enabled", true),
         config == null || config.getBoolean("safety.transactions.per-player-lock", true),
         config == null ? 5000L : config.getLong("safety.transactions.lock-timeout-ms", 5000L),
         config != null && config.getBoolean("safety.transactions.debug-failures", false),
         config != null && config.getBoolean("safety.transactions.low-tps.enabled", false),
         true,
         config == null || config.getBoolean("safety.gui.close-on-invalid-session", true),
         true,
         true,
         config == null || config.getBoolean("safety.price-protection.enabled", true),
         config == null || config.getBoolean("safety.price-protection.block-unsafe-shop-items", true)
      );
   }

   private static EconomySettings buildEconomySettings(FileConfiguration config, FileConfiguration currencies) {
      String providerId = EconomyProviderIds.normalize(currencies == null ? EconomyProviderIds.VAULT : currencies.getString("default-provider", EconomyProviderIds.VAULT));
      List<String> providerPriority = new ArrayList<String>();
      List<String> configuredPriority = currencies == null ? Collections.<String>emptyList() : currencies.getStringList("provider-priority");
      if (configuredPriority == null || configuredPriority.isEmpty()) {
         providerPriority.addAll(EconomyProviderIds.DEFAULT_PRIORITY);
      } else {
         for (String candidate : configuredPriority) {
            String normalized = EconomyProviderIds.normalize(candidate);
            if (!normalized.isEmpty() && !providerPriority.contains(normalized)) {
               providerPriority.add(normalized);
            }
         }
      }
      return new EconomySettings(
         providerId,
         providerPriority,
         currencies == null || currencies.getBoolean("currency-selection.enabled", true),
         currencies == null || currencies.getBoolean("currency-selection.open-before-amount-selector", true),
         currencies == null || currencies.getBoolean("currency-selection.remember-last-provider", true)
      );
   }

   private static WebhookSettings buildWebhookSettings(Object shopConfigs) {
      boolean enabled = false;
      if (shopConfigs instanceof net.zaminmc.zaminshop.config.ShopConfigBundle) {
         net.zaminmc.zaminshop.config.ShopConfigBundle bundle = (net.zaminmc.zaminshop.config.ShopConfigBundle)shopConfigs;
         if (bundle.getWebhooks() != null && bundle.getWebhooks().getConfig() != null) {
            enabled = bundle.getWebhooks().getConfig().getBoolean("enabled", false);
         }
      }
      return new WebhookSettings(enabled);
   }

   private static BlockLinkSettings buildBlockLinkSettings(FileConfiguration config) {
      ConfigurationSection blockLinks = config == null ? null : config.getConfigurationSection("block-links");
      return new BlockLinkSettings(
         blockLinks == null || blockLinks.getBoolean("enabled", true),
         blockLinks == null || blockLinks.getBoolean("cancel-vanilla-interaction", true),
         blockLinks != null && blockLinks.getBoolean("require-permission-to-use", false),
         blockLinks == null || blockLinks.getBoolean("allow-left-click-info", true),
         blockLinks == null || blockLinks.getBoolean("prevent-breaking-linked-blocks", true),
         blockLinks != null && blockLinks.getBoolean("remove-link-if-block-breaks", false),
         normalizeActions(blockLinks == null ? null : blockLinks.getStringList("open-actions")),
         blockLinks == null ? "zaminshop.player.block-links" : blockLinks.getString("permission", "zaminshop.player.block-links"),
         Math.max(1L, blockLinks == null ? 60L : blockLinks.getLong("link-tool-timeout-seconds", 60L))
      );
   }

   private static DebugSettings buildDebugSettings(FileConfiguration config) {
      return new DebugSettings(
         config != null && config.getBoolean("debug", false),
         config == null || config.getBoolean("startup.logging.banner", true),
         config != null && config.getBoolean("startup.logging.show-shop-breakdown", false),
         config != null && config.getBoolean("startup.hide-shop-loading-support-message", false),
         Math.max(1000, config == null ? 15000 : config.getInt("advanced.paste.timeout-ms", 15000)),
         Math.max(1000, config == null ? 100000 : config.getInt("advanced.paste.max-chars", 100000))
      );
   }

   private static DatabaseSettings buildDatabaseSettings(FileConfiguration config) {
      DataManager.DatabaseType databaseType;
      try {
         databaseType = DataManager.DatabaseType.valueOf((config == null ? "SQLITE" : config.getString("database.type", "SQLITE")).toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ignored) {
         databaseType = DataManager.DatabaseType.SQLITE;
      }

      Map<String, String> mysqlParameters = new LinkedHashMap<String, String>();
      ConfigurationSection parametersSection = config == null ? null : config.getConfigurationSection("database.mysql.parameters");
      if (parametersSection != null) {
         for (String parameterName : parametersSection.getKeys(false)) {
            mysqlParameters.put(parameterName, parametersSection.getString(parameterName, ""));
         }
      }

      return new DatabaseSettings(
         databaseType,
         config == null ? "localhost" : config.getString("database.mysql.host", "localhost"),
         config == null ? 3306 : config.getInt("database.mysql.port", 3306),
         config == null ? "db" : config.getString("database.mysql.name", "db"),
         config == null ? "root" : config.getString("database.mysql.user", "root"),
         config == null ? "" : config.getString("database.mysql.password", ""),
         config == null ? "players" : config.getString("database.tables.players", "players"),
         mysqlParameters
      );
   }

   private static FormattingSettings buildFormattingSettings(FileConfiguration config, FileConfiguration gui) {
      return new FormattingSettings(
         config == null || config.getBoolean("formatting.messages.auto-prefix", true),
         gui == null ? "-" : gui.getString("buy-price-for-unsellable-placeholder", "-"),
         gui == null ? "-" : gui.getString("sell-price-for-unsellable-placeholder", "-"),
         config == null ? "." : config.getString("formatting.number.decimal-separator", "."),
         config == null ? "," : config.getString("formatting.number.grouping-separator", ","),
         config == null ? 1 : config.getInt("formatting.number.minimum-integer-digits", 1),
         config == null ? 32 : config.getInt("formatting.number.maximum-integer-digits", 32),
         config == null ? 0 : config.getInt("formatting.number.minimum-fraction-digits", 0),
         config == null ? 8 : config.getInt("formatting.number.maximum-fraction-digits", 8),
         config == null || config.getBoolean("formatting.number.hide-fraction", true),
         config != null && config.getBoolean("formatting.number.short-scale.enabled", false),
         config == null ? 1000000 : config.getInt("formatting.number.short-scale.start-at", 1000000),
         config == null ? 2 : config.getInt("formatting.number.short-scale.decimal-limit", 2),
         config == null ? 32 : config.getInt("formatting.number.short-scale.number-limit", 32),
         config == null || config.getBoolean("formatting.item-names.capitalize", true),
         config == null || config.getBoolean("pricing.modifiers.display-as-percent", true)
      );
   }

   private static LoggingSettings buildLoggingSettings(FileConfiguration config) {
      return new LoggingSettings(
         config != null && config.getBoolean("logging.transactions.to-console", false),
         config != null && config.getBoolean("logging.transactions.to-file", false),
         config != null && config.getBoolean("logging.transaction-audit.enabled", false),
         config != null && config.getBoolean("logging.transaction-audit.log-success", false),
         config == null || config.getBoolean("logging.transaction-audit.log-failures", true),
         config != null && config.getBoolean("logging.transaction-audit.include-inventory-summary", false),
         config == null ? "yyyy/MM/dd HH:mm:ss" : config.getString("logging.date-format", "yyyy/MM/dd HH:mm:ss"),
         config == null ? "" : config.getString("logging.formats.buy-command", ""),
         config == null ? "" : config.getString("logging.formats.buy-enchantment", ""),
         config == null ? "" : config.getString("logging.formats.buy-permission", ""),
         config == null ? "" : config.getString("logging.formats.buy-item", ""),
         config == null ? "" : config.getString("logging.formats.sell-item", ""),
         config == null ? "" : config.getString("logging.formats.sell-all", "")
      );
   }

   private static DiagnosticsSettings buildDiagnosticsSettings(FileConfiguration config) {
      return new DiagnosticsSettings(
         Math.max(1000, config == null ? 15000 : config.getInt("advanced.paste.timeout-ms", 15000)),
         Math.max(1000, config == null ? 100000 : config.getInt("advanced.paste.max-chars", 100000)),
         config == null ? "detailed" : config.getString("diagnostics.yaml-errors.style", "detailed"),
         Math.max(0, config == null ? 2 : config.getInt("diagnostics.yaml-errors.show-context-lines", 2)),
         config == null || config.getBoolean("diagnostics.yaml-errors.show-suggested-fix", config.getBoolean("diagnostics.yaml-errors.show-fixed-preview", true)),
         config == null || config.getBoolean("diagnostics.yaml-errors.show-visible-spaces", true)
      );
   }

   private static ItemMatchingSettings buildItemMatchingSettings(FileConfiguration config) {
      return new ItemMatchingSettings(
         config != null && config.getBoolean("item-matching.defaults.compare-meta", false),
         config != null && config.getBoolean("item-matching.defaults.strip-item-meta", false),
         config == null || config.getBoolean("item-matching.defaults.compare-model", true),
         config != null && config.getBoolean("item-matching.defaults.compare-damage", false),
         config != null && config.getBoolean("item-matching.defaults.compare-nbt", false),
         config != null && config.getBoolean("item-matching.defaults.compare-repair-cost", false),
         config == null || config.getBoolean("item-matching.enforce-default-stack-size", true),
         config != null && config.getBoolean("enchantments.disable-unsafe-check", false),
         config != null && config.getBoolean("enchantments.limit-level-difference", false),
         config == null || config.getBoolean("enchantments.allow-level-increase", true),
         config == null ? -1 : config.getInt("enchantments.max-enchantments", -1)
      );
   }

   private static SettingsSearchMode resolveSearchMode(FileConfiguration config) {
      String configuredMode = config == null ? "" : config.getString("shops.search.mode", "").trim();
      if (!configuredMode.isEmpty()) {
         try {
            return SettingsSearchMode.valueOf(configuredMode.toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException ignored) {
         }
      }

      return config != null && !config.getBoolean("shops.search.fuzzy", true) ? SettingsSearchMode.SIMPLE : SettingsSearchMode.FUZZY;
   }

   private static List<String> normalizeCommands(List<String> values) {
      List<String> normalized = new ArrayList<String>();
      if (values == null) {
         return normalized;
      }

      for(String value : values) {
         if (value == null) {
            continue;
         }

         String command = value.trim().toLowerCase(Locale.ROOT);
         if (command.startsWith("/")) {
            command = command.substring(1);
         }

         if (!command.isEmpty() && !normalized.contains(command)) {
            normalized.add(command);
         }
      }

      return normalized;
   }

   private static List<String> normalizeActions(List<String> values) {
      List<String> normalized = new ArrayList<String>();
      if (values == null) {
         return normalized;
      }

      for(String value : values) {
         if (value == null) {
            continue;
         }

         String action = value.trim().toUpperCase(Locale.ROOT);
         if (!action.isEmpty() && !normalized.contains(action)) {
            normalized.add(action);
         }
      }

      return normalized;
   }

   private static FileConfiguration config(ZaminConfig config) {
      return config == null ? null : config.getConfig();
   }
}
