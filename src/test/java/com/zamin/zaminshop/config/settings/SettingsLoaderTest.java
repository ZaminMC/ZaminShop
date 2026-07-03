package com.zamin.zaminshop.config.settings;

import java.util.Arrays;
import java.util.Collections;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsLoaderTest {
   @Test
   void loadsGroupedCommandMenuSafetyAndBlockLinkSettings() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("language", "tr_TR");
      config.set("commands.disabled-hardcoded", Arrays.asList("lang", "/reload"));
      config.set("commands.worth.enabled", false);
      config.set("commands.sell.enabled", true);
      config.set("commands.sell.labels", Arrays.asList("/sellitems", "sell"));
      config.set("commands.sell.subcommands.all.aliases", Arrays.asList("everything"));
      config.set("shops.search.enabled", true);
      config.set("shops.search.mode", "smart");
      config.set("shops.search.on-unknown-shop-command", true);
      config.set("shops.search.max-results", 12);
      config.set("shops.recent.enabled", false);
      config.set("safety.transactions.enabled", true);
      config.set("safety.transactions.per-player-lock", false);
      config.set("safety.transactions.lock-timeout-ms", 3210L);
      config.set("safety.gui.close-on-invalid-session", false);
      config.set("safety.price-protection.enabled", false);
      config.set("advanced.paste.timeout-ms", 2222);
      config.set("advanced.paste.max-chars", 4444);
      config.set("diagnostics.yaml-errors.style", "simple");
      config.set("diagnostics.yaml-errors.show-context-lines", 3);
      config.set("diagnostics.yaml-errors.show-fixed-preview", false);
      config.set("diagnostics.yaml-errors.show-visible-spaces", false);
      config.set("integrations.spawner-provider", "example");
      config.set("block-links.enabled", false);
      config.set("block-links.cancel-vanilla-interaction", false);
      config.set("block-links.open-actions", Arrays.asList("LEFT_CLICK", "RIGHT_CLICK"));
      config.set("block-links.permission", "zaminshop.custom.blocklink");
      config.set("block-links.link-tool-timeout-seconds", 15L);
      config.set("database.type", "mysql");
      config.set("database.mysql.host", "db.example.net");
      config.set("database.mysql.port", 3307);
      config.set("database.mysql.name", "zaminshop");
      config.set("database.mysql.user", "shop");
      config.set("database.mysql.password", "secret");
      config.set("database.tables.players", "shop_players");
      config.set("database.mysql.parameters.useSSL", "false");
      config.set("formatting.messages.auto-prefix", false);
      config.set("formatting.number.decimal-separator", ",");
      config.set("formatting.number.grouping-separator", ".");
      config.set("formatting.number.minimum-integer-digits", 2);
      config.set("formatting.number.maximum-integer-digits", 16);
      config.set("formatting.number.minimum-fraction-digits", 1);
      config.set("formatting.number.maximum-fraction-digits", 4);
      config.set("formatting.number.hide-fraction", true);
      config.set("formatting.number.short-scale.enabled", true);
      config.set("formatting.number.short-scale.start-at", 2500);
      config.set("formatting.number.short-scale.decimal-limit", 1);
      config.set("formatting.number.short-scale.number-limit", 8);
      config.set("formatting.item-names.capitalize", false);
      config.set("pricing.modifiers.display-as-percent", false);
      config.set("logging.transactions.to-console", true);
      config.set("logging.transactions.to-file", true);
      config.set("logging.transaction-audit.enabled", true);
      config.set("logging.transaction-audit.log-success", true);
      config.set("logging.transaction-audit.log-failures", false);
      config.set("logging.transaction-audit.include-inventory-summary", true);
      config.set("logging.date-format", "dd/MM/yyyy");
      config.set("logging.formats.buy-command", "buy-command");
      config.set("logging.formats.buy-enchantment", "buy-enchantment");
      config.set("logging.formats.buy-permission", "buy-permission");
      config.set("logging.formats.buy-item", "buy-item");
      config.set("logging.formats.sell-item", "sell-item");
      config.set("logging.formats.sell-all", "sell-all");
      config.set("item-matching.defaults.compare-meta", true);
      config.set("item-matching.defaults.strip-item-meta", true);
      config.set("item-matching.defaults.compare-model", false);
      config.set("item-matching.defaults.compare-damage", true);
      config.set("item-matching.defaults.compare-nbt", true);
      config.set("item-matching.defaults.compare-repair-cost", true);
      config.set("item-matching.enforce-default-stack-size", false);
      config.set("enchantments.disable-unsafe-check", true);
      config.set("enchantments.limit-level-difference", true);
      config.set("enchantments.allow-level-increase", false);
      config.set("enchantments.max-enchantments", 5);

      YamlConfiguration currency = new YamlConfiguration();
      currency.set("default-provider", "essentialsx");
      currency.set("provider-priority", Arrays.asList("vault", "internal", "exp-levels"));
      currency.set("currency-selection.enabled", false);
      currency.set("currency-selection.open-before-amount-selector", false);
      currency.set("currency-selection.remember-last-provider", false);

      YamlConfiguration gui = new YamlConfiguration();
      gui.set("return-to-shop", false);
      gui.set("enable-sell-all", false);
      gui.set("enable-buy-gui", true);
      gui.set("enable-sell-gui", false);
      gui.set("enable-bulk-buy-gui", true);
      gui.set("enable-bulk-sell-gui", false);

      SettingsLoadResult result = SettingsLoader.load(config, currency, gui, gui, null);
      SettingsSnapshot snapshot = result.getSnapshot();

      assertEquals("tr_TR", snapshot.getLanguageSettings().getLanguageCode());
      assertFalse(snapshot.getMenuSettings().isDisableMainMenu());
      assertTrue(snapshot.getMenuSettings().isSearchEnabled());
      assertEquals(SettingsSearchMode.SMART, snapshot.getMenuSettings().getSearchMode());
      assertTrue(snapshot.getMenuSettings().isSearchOnUnknownShopCommand());
      assertEquals(12, snapshot.getMenuSettings().getSearchMaxResults());
      assertFalse(snapshot.getMenuSettings().isRecentMenuEnabled());
      assertFalse(snapshot.getMenuSettings().isReturnToShop());

      assertFalse(snapshot.getCommandSettings().isWorthCommandEnabled());
      assertEquals(Arrays.asList("sellitems", "sell"), snapshot.getCommandSettings().getSellCommandLabels());
      assertEquals(Arrays.asList("everything"), snapshot.getCommandSettings().getSellAllCommandAliases());
      assertEquals(Arrays.asList("lang", "reload"), snapshot.getCommandSettings().getDisabledHardcodedCommands());

      assertTrue(snapshot.getSafetySettings().isTransactionSafetyEnabled());
      assertFalse(snapshot.getSafetySettings().isTransactionSafetyPerPlayerLock());
      assertEquals(3210L, snapshot.getSafetySettings().getTransactionSafetyLockTimeoutMs());
      assertFalse(snapshot.getSafetySettings().isGuiSecurityCloseOnInvalidSession());
      assertFalse(snapshot.getSafetySettings().isPriceProtectionEnabled());

      assertEquals("essentials", snapshot.getEconomySettings().getDefaultCurrencyProviderId());
      assertEquals(Arrays.asList("vault", "zaminbalance", "exp_levels"), snapshot.getEconomySettings().getProviderPriority());
      assertFalse(snapshot.getEconomySettings().isCurrencySelectionEnabled());
      assertFalse(snapshot.getEconomySettings().isCurrencySelectionBeforeAmountSelector());
      assertFalse(snapshot.getEconomySettings().isCurrencySelectionRememberLastProvider());

      assertEquals(2222, snapshot.getDebugSettings().getPasteTimeoutMs());
      assertEquals(4444, snapshot.getDebugSettings().getPasteMaxChars());
      assertEquals("example", snapshot.getIntegrationSettings().getSpawnerProvider());
      assertEquals(com.zamin.zaminshop.data.DataManager.DatabaseType.MYSQL, snapshot.getDatabaseSettings().getDatabaseType());
      assertEquals("db.example.net", snapshot.getDatabaseSettings().getMysqlHost());
      assertEquals(3307, snapshot.getDatabaseSettings().getMysqlPort());
      assertEquals("zaminshop", snapshot.getDatabaseSettings().getMysqlDatabase());
      assertEquals("shop", snapshot.getDatabaseSettings().getMysqlUser());
      assertEquals("secret", snapshot.getDatabaseSettings().getMysqlPassword());
      assertEquals("shop_players", snapshot.getDatabaseSettings().getPlayersTableName());
      assertEquals("false", snapshot.getDatabaseSettings().getMysqlParameters().get("useSSL"));
      assertFalse(snapshot.getFormattingSettings().isAutoMessagePrefix());
      assertEquals(",", snapshot.getFormattingSettings().getNumberFormatDecimalSeparator());
      assertEquals(".", snapshot.getFormattingSettings().getNumberFormatGroupingSeparator());
      assertEquals(2, snapshot.getFormattingSettings().getNumberFormatMinimumIntegerDigits());
      assertEquals(16, snapshot.getFormattingSettings().getNumberFormatMaximumIntegerDigits());
      assertEquals(1, snapshot.getFormattingSettings().getNumberFormatMinimumFractionDigits());
      assertEquals(4, snapshot.getFormattingSettings().getNumberFormatMaximumFractionDigits());
      assertTrue(snapshot.getFormattingSettings().isNumberFormatHideFraction());
      assertTrue(snapshot.getFormattingSettings().isNumberFormatEnableShortScale());
      assertEquals(2500, snapshot.getFormattingSettings().getNumberFormatShortScaleLimit());
      assertEquals(1, snapshot.getFormattingSettings().getNumberFormatShortHandDecimalLimit());
      assertEquals(8, snapshot.getFormattingSettings().getNumberFormatShortHandNumberLimit());
      assertFalse(snapshot.getFormattingSettings().isCapitalizeItemNames());
      assertFalse(snapshot.getFormattingSettings().isDisplayPriceModifiersInPercents());
      assertTrue(snapshot.getLoggingSettings().isLogToConsole());
      assertTrue(snapshot.getLoggingSettings().isLogToFile());
      assertTrue(snapshot.getLoggingSettings().isTransactionAuditEnabled());
      assertTrue(snapshot.getLoggingSettings().isTransactionAuditLogSuccess());
      assertFalse(snapshot.getLoggingSettings().isTransactionAuditLogFailures());
      assertTrue(snapshot.getLoggingSettings().isTransactionAuditIncludeInventorySummary());
      assertEquals("dd/MM/yyyy", snapshot.getLoggingSettings().getDateFormat());
      assertEquals("buy-command", snapshot.getLoggingSettings().getBuyCommandFormat());
      assertEquals("sell-all", snapshot.getLoggingSettings().getSellAllFormat());
      assertEquals("simple", snapshot.getDiagnosticsSettings().getYamlErrorStyle());
      assertEquals(3, snapshot.getDiagnosticsSettings().getYamlErrorContextLines());
      assertFalse(snapshot.getDiagnosticsSettings().isYamlErrorShowFixedPreview());
      assertFalse(snapshot.getDiagnosticsSettings().isYamlErrorShowVisibleSpaces());
      assertTrue(snapshot.getItemMatchingSettings().isDefaultCompareMeta());
      assertTrue(snapshot.getItemMatchingSettings().isDefaultStripItemMeta());
      assertFalse(snapshot.getItemMatchingSettings().isDefaultCompareModel());
      assertTrue(snapshot.getItemMatchingSettings().isDefaultCompareDamage());
      assertTrue(snapshot.getItemMatchingSettings().isDefaultCompareNbt());
      assertTrue(snapshot.getItemMatchingSettings().isDefaultCompareRepairCost());
      assertFalse(snapshot.getItemMatchingSettings().isEnforceDefaultStackSize());
      assertTrue(snapshot.getItemMatchingSettings().isDisableUnsafeEnchantmentCheck());
      assertTrue(snapshot.getItemMatchingSettings().isLimitEnchantmentLevelDiff());
      assertFalse(snapshot.getItemMatchingSettings().isAllowEnchantmentLevelIncrease());
      assertEquals(5, snapshot.getItemMatchingSettings().getMaxEnchantments());

      assertFalse(snapshot.getBlockLinkSettings().isEnabled());
      assertFalse(snapshot.getBlockLinkSettings().isCancelVanillaInteraction());
      assertEquals(Arrays.asList("LEFT_CLICK", "RIGHT_CLICK"), snapshot.getBlockLinkSettings().getOpenActions());
      assertEquals("zaminshop.custom.blocklink", snapshot.getBlockLinkSettings().getPermission());
      assertEquals(15L, snapshot.getBlockLinkSettings().getLinkToolTimeoutSeconds());
   }

   @Test
   void appliesSafeDefaultsWhenListsAreMissing() {
      SettingsLoadResult result = SettingsLoader.load(new YamlConfiguration(), new YamlConfiguration(), new YamlConfiguration(), new YamlConfiguration(), null);
      SettingsSnapshot snapshot = result.getSnapshot();

      assertTrue(snapshot.getCommandSettings().isWorthCommandEnabled());
      assertEquals(Arrays.asList("worth"), snapshot.getCommandSettings().getWorthCommandLabels());
      assertTrue(snapshot.getCommandSettings().isSellCommandEnabled());
      assertEquals(Arrays.asList("sell"), snapshot.getCommandSettings().getSellCommandLabels());
      assertEquals(Arrays.asList("all", "a"), snapshot.getCommandSettings().getSellAllCommandAliases());
      assertEquals(Arrays.asList("hand", "h"), snapshot.getCommandSettings().getSellHandCommandAliases());
      assertEquals(Arrays.asList("handall", "ha"), snapshot.getCommandSettings().getSellHandAllCommandAliases());
      assertTrue(snapshot.getBlockLinkSettings().isEnabled());
      assertTrue(snapshot.getBlockLinkSettings().isCancelVanillaInteraction());
      assertEquals("en_US", snapshot.getLanguageSettings().getLanguageCode());
      assertFalse(snapshot.getEconomySettings().getProviderPriority().isEmpty());
   }

   @Test
   void usesBundledProviderPriorityWhenCurrencyConfigOmitsIt() {
      SettingsLoadResult result = SettingsLoader.load(new YamlConfiguration(), new YamlConfiguration(), new YamlConfiguration(), new YamlConfiguration(), null);

      assertEquals(Collections.singletonList("worth"), result.getSnapshot().getCommandSettings().getWorthCommandLabels());
      assertFalse(result.getSnapshot().getEconomySettings().getProviderPriority().isEmpty());
   }

   @Test
   void clampsDiagnosticMinimumsAndSafeDefaults() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("advanced.paste.timeout-ms", 10);
      config.set("advanced.paste.max-chars", 12);
      config.set("diagnostics.yaml-errors.show-context-lines", -5);

      SettingsSnapshot snapshot = SettingsLoader.load(config, new YamlConfiguration(), new YamlConfiguration(), new YamlConfiguration(), null).getSnapshot();

      assertEquals(1000, snapshot.getDiagnosticsSettings().getPasteTimeoutMs());
      assertEquals(1000, snapshot.getDiagnosticsSettings().getPasteMaxChars());
      assertEquals(0, snapshot.getDiagnosticsSettings().getYamlErrorContextLines());
   }
}
