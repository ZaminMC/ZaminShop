package com.zamin.zaminshop.config.canonical;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.platform.capability.ServerCapabilities;
import java.io.StringReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigCompatibilityValidatorTest {
   @Test
   void acceptsTransactionFailureSoundActions() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      BConfig mainConfig = mock(BConfig.class);
      BConfig guiSettings = mock(BConfig.class);
      BConfig empty = mock(BConfig.class);
      when(mainConfig.getConfig()).thenReturn(new YamlConfiguration());
      when(guiSettings.getConfig()).thenReturn(YamlConfiguration.loadConfiguration(new StringReader(
         "transaction-failure-feedback:\n"
            + "  failures:\n"
            + "    insufficient-funds:\n"
            + "      sound: INSUFFICIENT_FUNDS\n"
            + "    insufficient-items:\n"
            + "      sound: CANCEL\n"
            + "    inventory-full:\n"
            + "      sound: FULL_INVENTORY\n"
      )));
      when(empty.getConfig()).thenReturn(new YamlConfiguration());
      when(plugin.getConfigMain()).thenReturn(mainConfig);
      when(plugin.getConfigGuiSettings()).thenReturn(guiSettings);
      when(plugin.getConfigAmountSelector()).thenReturn(empty);
      when(plugin.getConfigBulkBuy()).thenReturn(empty);
      when(plugin.getConfigBulkSell()).thenReturn(empty);
      when(plugin.getConfigRecentMenu()).thenReturn(empty);
      when(plugin.getConfigFavoritesMenu()).thenReturn(empty);
      when(plugin.getConfigSearchMenu()).thenReturn(empty);
      when(plugin.getConfigSellGui()).thenReturn(empty);
      when(plugin.getConfigConfirmPurchaseMenu()).thenReturn(empty);
      when(plugin.getConfigPlayerSettingsMenu()).thenReturn(empty);
      when(plugin.getConfigAdminSettingsMenu()).thenReturn(empty);

      ServerCapabilities capabilities = new ServerCapabilities(
         "test",
         false,
         true,
         false,
         true,
         true,
         true,
         true,
         true,
         true
      );

      ConfigCompatibilityReport report = new ConfigCompatibilityValidator(plugin, capabilities).validate();
      assertFalse(report.getWarnings().stream().anyMatch(warning -> warning.getPath().contains("transaction-failure-feedback")));
      assertTrue(report.getErrors().isEmpty());
   }
}
