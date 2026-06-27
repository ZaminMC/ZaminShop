package com.zamin.zaminshop.config.settings;

import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.config.ConfigSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
            debugSettings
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

      List<String> sellHandAllAliases = normalizeCommands(config == null ? null : config.getStringList("commands.sell.subcommands.handall.aliases"));
      if (sellHandAllAliases.isEmpty()) {
         sellHandAllAliases.add("handall");
         sellHandAllAliases.add("ha");
      }

      boolean sellCommandEnabled = (config == null || config.getBoolean("commands.sell.enabled", true)) && !sellCommandLabels.isEmpty();
      return new CommandSettings(disabledHardcodedCommands, worthCommandEnabled, worthCommandLabels, sellCommandEnabled, sellCommandLabels, sellAllAliases, sellHandAliases, sellHandAllAliases);
   }

   private static MenuSettings buildMenuSettings(FileConfiguration config, FileConfiguration gui, FileConfiguration shopDirectory) {
      boolean disableMainMenu = config != null && config.getBoolean("shops.directory.disable-main-menu", false);
      SettingsSearchMode mode = resolveSearchMode(config);
      boolean searchEnabled = config == null || config.getBoolean("shops.search.enabled", true);
      boolean searchOnUnknown = config != null && config.getBoolean("shops.search.on-unknown-shop-command", false);
      int searchMaxResults = Math.max(1, Math.min(45, config == null ? 45 : config.getInt("shops.search.max-results", 45)));
      boolean recentMenuEnabled = config == null || config.getBoolean("shops.recent.enabled", true);
      boolean recentShowBought = config == null || config.getBoolean("shops.recent.show-bought", true);
      boolean recentShowSold = config == null || config.getBoolean("shops.recent.show-sold", true);
      boolean recentMerge = config == null || config.getBoolean("shops.recent.merge-duplicate-items", true);
      int recentMax = Math.max(1, Math.min(54, config == null ? 20 : config.getInt("shops.recent.max-records-per-player", 20)));
      boolean returnToShop = gui == null || gui.getBoolean("returnToShop", true);
      return new MenuSettings(disableMainMenu, searchEnabled, mode, searchOnUnknown, searchMaxResults, recentMenuEnabled, recentShowBought, recentShowSold, recentMerge, recentMax, returnToShop);
   }

   private static ShopDefaultsSettings buildShopDefaultsSettings(FileConfiguration config, FileConfiguration gui) {
      boolean enableSellAll = gui == null || gui.getBoolean("enableSellAll", config == null || config.getBoolean("selling.commands.sell-all.enabled", true));
      boolean enableBuyGui = gui == null || gui.getBoolean("enableBuyGUI", config == null || config.getBoolean("buying.gui.enabled", true));
      boolean enableSellGui = gui == null || gui.getBoolean("enableSellGUI", config == null || config.getBoolean("selling.gui.enabled", true));
      boolean enableBulkBuyGui = gui == null || gui.getBoolean("enableBulkBuyGUI", config == null || config.getBoolean("buying.bulk.enabled", true));
      boolean enableBulkSellGui = gui == null || gui.getBoolean("enableBulkSellGUI", config == null || config.getBoolean("selling.bulk.enabled", true));
      boolean openBulkGuiImmediately = config != null && config.getBoolean("shops.amount-selector.open-bulk-gui-immediately", false);
      return new ShopDefaultsSettings(enableBuyGui, enableSellGui, enableBulkBuyGui, enableBulkSellGui, enableSellAll, openBulkGuiImmediately);
   }

   private static SafetySettings buildSafetySettings(FileConfiguration config) {
      return new SafetySettings(
         config == null || config.getBoolean("safety.transactions.enabled", true),
         config == null || config.getBoolean("safety.transactions.per-player-lock", true),
         config == null ? 5000L : config.getLong("safety.transactions.lock-timeout-ms", 5000L),
         config != null && config.getBoolean("safety.transactions.debug-failures", false),
         config != null && config.getBoolean("safety.transactions.low-tps.enabled", false),
         config == null || config.getBoolean("safety.gui.log-suspicious-clicks", true),
         config == null || config.getBoolean("safety.gui.close-on-invalid-session", true),
         config == null || config.getBoolean("safety.gui.strict-holder-validation", true),
         config == null || config.getBoolean("safety.gui.strict-inventory-reference-validation", true),
         config == null || config.getBoolean("safety.price-protection.enabled", true),
         config == null || config.getBoolean("safety.price-protection.block-unsafe-shop-items", true)
      );
   }

   private static EconomySettings buildEconomySettings(FileConfiguration config, FileConfiguration currencies) {
      String providerId = (currencies == null ? "vault" : currencies.getString("default-provider", "vault")).trim().toLowerCase(Locale.ROOT);
      return new EconomySettings(
         providerId,
         currencies == null || currencies.getBoolean("currency-selection.enabled", true),
         currencies == null || currencies.getBoolean("currency-selection.open-before-amount-selector", true),
         currencies == null || currencies.getBoolean("currency-selection.remember-last-provider", true)
      );
   }

   private static WebhookSettings buildWebhookSettings(Object shopConfigs) {
      boolean enabled = false;
      if (shopConfigs instanceof com.zamin.zaminshop.config.ShopConfigBundle) {
         com.zamin.zaminshop.config.ShopConfigBundle bundle = (com.zamin.zaminshop.config.ShopConfigBundle)shopConfigs;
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
         config == null || config.getBoolean("advanced.paste.enabled", true),
         Math.max(1000, config == null ? 15000 : config.getInt("advanced.paste.timeout-ms", 15000)),
         Math.max(1000, config == null ? 100000 : config.getInt("advanced.paste.max-chars", 100000))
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

   private static FileConfiguration config(BConfig config) {
      return config == null ? null : config.getConfig();
   }
}
