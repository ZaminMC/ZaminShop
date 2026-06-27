package com.zamin.zaminshop.config.settings;

import java.util.Arrays;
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
      config.set("shops.directory.disable-main-menu", true);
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
      config.set("advanced.paste.enabled", false);
      config.set("advanced.paste.timeout-ms", 2222);
      config.set("advanced.paste.max-chars", 4444);
      config.set("integrations.spawner-provider", "example");
      config.set("block-links.enabled", false);
      config.set("block-links.cancel-vanilla-interaction", false);
      config.set("block-links.open-actions", Arrays.asList("LEFT_CLICK", "RIGHT_CLICK"));
      config.set("block-links.permission", "zaminshop.custom.blocklink");
      config.set("block-links.link-tool-timeout-seconds", 15L);

      YamlConfiguration currency = new YamlConfiguration();
      currency.set("default-provider", "playerpoints");
      currency.set("currency-selection.enabled", false);
      currency.set("currency-selection.open-before-amount-selector", false);
      currency.set("currency-selection.remember-last-provider", false);

      YamlConfiguration gui = new YamlConfiguration();
      gui.set("returnToShop", false);
      gui.set("enableSellAll", false);
      gui.set("enableBuyGUI", true);
      gui.set("enableSellGUI", false);
      gui.set("enableBulkBuyGUI", true);
      gui.set("enableBulkSellGUI", false);

      SettingsLoadResult result = SettingsLoader.load(config, currency, gui, gui, null);
      SettingsSnapshot snapshot = result.getSnapshot();

      assertEquals("tr_TR", snapshot.getLanguageSettings().getLanguageCode());
      assertTrue(snapshot.getMenuSettings().isDisableMainMenu());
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

      assertEquals("playerpoints", snapshot.getEconomySettings().getDefaultCurrencyProviderId());
      assertFalse(snapshot.getEconomySettings().isCurrencySelectionEnabled());
      assertFalse(snapshot.getEconomySettings().isCurrencySelectionBeforeAmountSelector());
      assertFalse(snapshot.getEconomySettings().isCurrencySelectionRememberLastProvider());

      assertFalse(snapshot.getDebugSettings().isPasteEnabled());
      assertEquals(2222, snapshot.getDebugSettings().getPasteTimeoutMs());
      assertEquals(4444, snapshot.getDebugSettings().getPasteMaxChars());
      assertEquals("example", snapshot.getIntegrationSettings().getSpawnerProvider());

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
   }
}
