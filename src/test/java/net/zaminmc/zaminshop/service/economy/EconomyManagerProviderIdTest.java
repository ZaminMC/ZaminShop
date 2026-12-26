package net.zaminmc.zaminshop.service.economy;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.util.Constants;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EconomyManagerProviderIdTest {
   @AfterEach
   void resetSettings() {
      Settings.currencyProviderTypes.clear();
      Settings.currencyPrefixes.clear();
      Settings.currencySuffixes.clear();
      Settings.autoCurrencyProviderIds.clear();
      Settings.disabledCurrencyProviderIds.clear();
      Settings.currencyProviderPriority = new java.util.ArrayList<String>();
      Settings.defaultCurrencyProviderId = EconomyProviderIds.VAULT;
   }

   @Test
   void keepsCustomProvidersDistinctByConfiguredId() {
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyProviderTypes.put("credits", EconomyType.CUSTOM);
      Settings.currencyProviderTypes.put("gems", EconomyType.CUSTOM);
      Settings.currencyPrefixes.put("credits", "");
      Settings.currencyPrefixes.put("gems", "");
      Settings.currencySuffixes.put("credits", "");
      Settings.currencySuffixes.put("gems", "");

      EconomyManager manager = new EconomyManager(mock(ZaminShopPlugin.class));
      EconomyProvider credits = new TestProvider("Credits", "credits");
      EconomyProvider gems = new TestProvider("Gems", "gems");
      manager.registerCustomEconomyProvider("credits", credits);
      manager.registerCustomEconomyProvider("gems", gems);

      manager.loadEnabledProviders();

      assertSame(credits, manager.getEconomyProvider("credits"));
      assertSame(gems, manager.getEconomyProvider("gems"));
   }

   @Test
   void skipsDisabledDefaultProviderAndFallsBackToPriority() {
      EconomyManager manager = managerWithProviders("vault", "essentials", "zaminbalance");
      Settings.defaultCurrencyProviderId = "vault";
      Settings.disabledCurrencyProviderIds = new LinkedHashSet<String>(Collections.singletonList("vault"));
      Settings.currencyProviderPriority = Arrays.asList("vault", "essentials");

      manager.loadEnabledProviders();

      assertSame(manager.getEconomyProvider("essentials"), manager.getDefaultEconomyProvider());
   }

   @Test
   void normalizesLegacyProviderAliases() {
      assertEquals(EconomyProviderIds.ZAMIN_BALANCE, EconomyProviderIds.normalize("internal"));
      assertEquals(EconomyProviderIds.ZAMIN_BALANCE, EconomyProviderIds.normalize("zamin_balance"));
      assertEquals(EconomyProviderIds.ESSENTIALS, EconomyProviderIds.normalize("essentialsx"));
      assertEquals(EconomyProviderIds.EXP_LEVELS, EconomyProviderIds.normalize("exp-levels"));
   }

   @Test
   void keepsZaminBalanceAsTheHardFinalFallback() {
      EconomyManager manager = managerWithProviders("zaminbalance", "essentials");
      Settings.defaultCurrencyProviderId = "vault";
      Settings.disabledCurrencyProviderIds = new LinkedHashSet<String>(Collections.singletonList("essentials"));
      Settings.currencyProviderPriority = Arrays.asList("vault", "essentials");

      manager.loadEnabledProviders();

      assertSame(manager.getEconomyProvider("zaminbalance"), manager.getDefaultEconomyProvider());
   }

   @Test
   void acceptsConfiguredDefaultWhenItIsReady() {
      EconomyManager manager = managerWithProviders("vault", "essentials");
      Settings.defaultCurrencyProviderId = "essentialsx";
      Settings.currencyProviderPriority = Arrays.asList("vault", "essentials");

      manager.loadEnabledProviders();

      assertSame(manager.getEconomyProvider("essentials"), manager.getDefaultEconomyProvider());
   }

   @Test
   void rejectsNonDefaultCurrenciesForEssentialsProvider() {
      EconomyProvider provider = new TestProvider("Essentials", EconomyProviderIds.ESSENTIALS) {
         @Override
         public boolean supportsCurrency(String currencyId) {
            String normalized = EconomyProviderIds.normalize(currencyId);
            return normalized.isEmpty() || EconomyProviderIds.ESSENTIALS.equals(normalized);
         }
      };

      org.junit.jupiter.api.Assertions.assertEquals(true, provider.supportsCurrency("essentials"));
      org.junit.jupiter.api.Assertions.assertEquals(false, provider.supportsCurrency("vault"));
   }

   @Test
   void supportedButUnconfiguredPriorityProvidersDoNotWarnAsUnknown() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EconomyManager manager = new EconomyManager(plugin);
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyProviderTypes.put(EconomyProviderIds.ESSENTIALS, EconomyType.CUSTOM);
      Settings.currencyPrefixes.put(EconomyProviderIds.ESSENTIALS, "");
      Settings.currencySuffixes.put(EconomyProviderIds.ESSENTIALS, "");
      manager.registerCustomEconomyProvider(EconomyProviderIds.ESSENTIALS, new TestProvider("Essentials", EconomyProviderIds.ESSENTIALS));
      Settings.currencyProviderPriority = Arrays.asList("vault", "gemseconomy", "tokenmanager", "essentials");

      manager.loadEnabledProviders();

      assertSame(manager.getEconomyProvider("essentials"), manager.getDefaultEconomyProvider());
      verify(plugin, never()).warning("Economy: provider-priority contains unknown provider '" + EconomyProviderIds.GEMS_ECONOMY + "'.");
      verify(plugin, never()).warning("Economy: provider-priority contains unknown provider '" + EconomyProviderIds.TOKEN_MANAGER + "'.");
   }

   @Test
   void typoInPriorityStillWarnsAsUnknown() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EconomyManager manager = new EconomyManager(plugin);
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyProviderTypes.put(EconomyProviderIds.ESSENTIALS, EconomyType.CUSTOM);
      Settings.currencyPrefixes.put(EconomyProviderIds.ESSENTIALS, "");
      Settings.currencySuffixes.put(EconomyProviderIds.ESSENTIALS, "");
      manager.registerCustomEconomyProvider(EconomyProviderIds.ESSENTIALS, new TestProvider("Essentials", EconomyProviderIds.ESSENTIALS));
      Settings.currencyProviderPriority = Arrays.asList("gemseconomyy", "essentials");

      manager.loadEnabledProviders();

      verify(plugin).warning("Economy: provider-priority contains unknown provider 'gemseconomyy'.");
   }

   @Test
   void missingOptionalProvidersDoNotSpamWarningsBeforeFinalFailure() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EconomyManager manager = new EconomyManager(plugin);
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyProviderTypes.put(EconomyProviderIds.VAULT, EconomyType.VAULT);
      Settings.currencyProviderTypes.put(EconomyProviderIds.ESSENTIALS, EconomyType.ESSENTIALS);
      Settings.currencyPrefixes.put(EconomyProviderIds.VAULT, "");
      Settings.currencyPrefixes.put(EconomyProviderIds.ESSENTIALS, "");
      Settings.currencySuffixes.put(EconomyProviderIds.VAULT, "");
      Settings.currencySuffixes.put(EconomyProviderIds.ESSENTIALS, "");

      Server server = mock(Server.class);
      PluginManager pluginManager = mock(PluginManager.class);
      ServicesManager servicesManager = mock(ServicesManager.class);
      when(server.getPluginManager()).thenReturn(pluginManager);
      when(server.getServicesManager()).thenReturn(servicesManager);
      when(pluginManager.getPlugin(org.mockito.ArgumentMatchers.anyString())).thenReturn(null);
      when(servicesManager.getRegistration(Economy.class)).thenReturn(null);

      try (MockedStatic<Bukkit> bukkit = org.mockito.Mockito.mockStatic(Bukkit.class)) {
         bukkit.when(Bukkit::getServer).thenReturn(server);
         bukkit.when(Bukkit::getPluginManager).thenReturn(pluginManager);

         manager.setup();
      }

      verify(plugin, never()).warning("Could not enable VAULT economy support: plugin is not installed or enabled.");
      verify(plugin, never()).warning("Could not enable ESSENTIALS economy support: plugin is not installed or enabled.");
      verify(plugin).warning("ZaminShop requires at least one enabled economy provider; plugin startup cannot continue.");
   }

   @Test
   void vaultApiUnavailableIsSoftWhenAnotherProviderExists() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      EconomyManager manager = new EconomyManager(plugin);
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyProviderTypes.put(EconomyProviderIds.VAULT, EconomyType.VAULT);
      Settings.currencyProviderTypes.put(EconomyProviderIds.ESSENTIALS, EconomyType.CUSTOM);
      Settings.currencyPrefixes.put(EconomyProviderIds.VAULT, "");
      Settings.currencyPrefixes.put(EconomyProviderIds.ESSENTIALS, "");
      Settings.currencySuffixes.put(EconomyProviderIds.VAULT, "");
      Settings.currencySuffixes.put(EconomyProviderIds.ESSENTIALS, "");
      manager.registerCustomEconomyProvider(EconomyProviderIds.ESSENTIALS, new TestProvider("Essentials", EconomyProviderIds.ESSENTIALS));

      Server server = mock(Server.class);
      PluginManager pluginManager = mock(PluginManager.class);
      ServicesManager servicesManager = mock(ServicesManager.class);
      org.bukkit.plugin.Plugin vaultPlugin = mock(org.bukkit.plugin.Plugin.class);
      when(server.getPluginManager()).thenReturn(pluginManager);
      when(server.getServicesManager()).thenReturn(servicesManager);
      when(pluginManager.getPlugin(Constants.PLUGIN_VAULT)).thenReturn(vaultPlugin);
      when(vaultPlugin.isEnabled()).thenReturn(true);
      when(servicesManager.getRegistration(Economy.class)).thenThrow(new NoClassDefFoundError("net/milkbowl/vault/economy/Economy"));

      try (MockedStatic<Bukkit> bukkit = org.mockito.Mockito.mockStatic(Bukkit.class)) {
         bukkit.when(Bukkit::getServer).thenReturn(server);
         bukkit.when(Bukkit::getPluginManager).thenReturn(pluginManager);

         manager.setup();
      }

      verify(plugin, never()).warning("Skipping VAULT economy because its API is not available: NoClassDefFoundError");
      verify(plugin, never()).warning("Could not enable VAULT economy support: Vault plugin was found, but Vault API classes are unavailable.");
   }

   private EconomyManager managerWithProviders(String... providerIds) {
      Settings.currencyProviderTypes = new LinkedHashMap<String, EconomyType>();
      Settings.currencyPrefixes.clear();
      Settings.currencySuffixes.clear();
      Settings.currencyProviderPriority = new java.util.ArrayList<String>();
      EconomyManager manager = new EconomyManager(mock(ZaminShopPlugin.class));
      for (String providerId : providerIds) {
         String normalizedId = EconomyProviderIds.normalize(providerId);
         Settings.currencyProviderTypes.put(normalizedId, typeFor(normalizedId));
         Settings.currencyPrefixes.put(normalizedId, "");
         Settings.currencySuffixes.put(normalizedId, "");
         manager.registerCustomEconomyProvider(normalizedId, new TestProvider(normalizedId, normalizedId));
      }
      return manager;
   }

   private EconomyType typeFor(String providerId) {
      if (EconomyProviderIds.ZAMIN_BALANCE.equals(providerId)) {
         return EconomyType.INTERNAL;
      }
      return EconomyType.CUSTOM;
   }

   private static class TestProvider extends EconomyProvider {
      private final String name;
      private final String id;

      private TestProvider(String name, String id) {
         this.name = name;
         this.id = id == null ? name.toLowerCase(Locale.ROOT) : id;
      }

      @Override
      public String getName() {
         return this.name;
      }

      @Override
      public String getId() {
         return this.id;
      }

      @Override
      public double getBalance(Player player) {
         return 0.0D;
      }

      @Override
      protected void depositInternal(Player player, double amount) {
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
      }
   }
}
