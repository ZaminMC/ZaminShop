package com.zamin.zaminshop.service.economy;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.exception.economy.EconomyProviderLoadException;
import com.zamin.zaminshop.hook.economy.EconomyExpLevelProvider;
import com.zamin.zaminshop.hook.economy.EconomyExpProvider;
import com.zamin.zaminshop.hook.economy.EconomyExcellentEconomyProvider;
import com.zamin.zaminshop.hook.economy.EconomyGemsEconomyProvider;
import com.zamin.zaminshop.hook.economy.EconomyMySqlTokensProvider;
import com.zamin.zaminshop.hook.economy.EconomyPlayerPointsProvider;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.hook.economy.InternalEconomyProvider;
import com.zamin.zaminshop.hook.economy.EconomyTokenEnchantProvider;
import com.zamin.zaminshop.hook.economy.EconomyTokenManagerProvider;
import com.zamin.zaminshop.hook.economy.EconomyVaultProvider;
import com.zamin.zaminshop.hook.economy.EconomyVotingPluginProvider;
import com.zamin.zaminshop.util.Constants;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyManager {
   private final ZaminShopPlugin main;
   private final Map<EconomyType, EconomyProvider> registeredEconomyProviders;
   private final Map<EconomyType, EconomyProvider> enabledEconomyProviders;
   private final Map<String, EconomyProvider> registeredProvidersById;
   private final Map<String, EconomyProvider> enabledProvidersById;
   private final Set<String> customProviderIds;
   private final Set<String> announcedProviders;
   private boolean vaultPendingRegistration;
   private boolean vaultPendingAnnouncementSent;

   public EconomyManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.registeredEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>();
      this.enabledEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>();
      this.registeredProvidersById = new LinkedHashMap<String, EconomyProvider>();
      this.enabledProvidersById = new LinkedHashMap<String, EconomyProvider>();
      this.customProviderIds = new HashSet<String>();
      this.announcedProviders = new HashSet<String>();
      this.vaultPendingRegistration = false;
      this.vaultPendingAnnouncementSent = false;
   }

   public void registerCustomEconomyProvider(EconomyProvider economyProvider) {
      this.registerCustomEconomyProvider(normalizeProviderId(economyProvider.getName()), economyProvider);
   }

   public void registerCustomEconomyProvider(String providerId, EconomyProvider economyProvider) {
      if (economyProvider == null) {
         throw new IllegalArgumentException("economyProvider cannot be null");
      }
      String normalizedId = normalizeProviderId(providerId);
      if (normalizedId.isEmpty()) {
         throw new IllegalArgumentException("providerId cannot be empty");
      }
      this.setPrefixSuffixFromSettings(normalizedId, EconomyType.CUSTOM, economyProvider);
      this.registeredProvidersById.put(normalizedId, economyProvider);
      this.registeredEconomyProviders.putIfAbsent(EconomyType.CUSTOM, economyProvider);
      this.customProviderIds.add(normalizedId);
      this.main.debug("Registered custom economy provider '" + normalizedId + "'.");
   }

   public EconomyProvider getEconomyProvider(EconomyType economyType) {
      return this.enabledEconomyProviders.containsKey(economyType) ? this.enabledEconomyProviders.get(economyType) : this.getDefaultEconomyProvider();
   }

   public EconomyProvider getEconomyProvider(String providerId) {
      return this.enabledProvidersById.get(normalizeProviderId(providerId));
   }

   public String getProviderId(EconomyProvider provider) {
      if (provider == null) {
         return "";
      }
      for(Map.Entry<String, EconomyProvider> entry : this.enabledProvidersById.entrySet()) {
         if (entry.getValue() == provider) {
            return entry.getKey();
         }
      }
      return provider.getName().toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
   }

   public String getProviderId(EconomyType type) {
      if (type == null) {
         return "";
      }
      for(Map.Entry<String, EconomyType> entry : Settings.currencyProviderTypes.entrySet()) {
         if (entry.getValue() == type && this.enabledProvidersById.containsKey(entry.getKey())) {
            return entry.getKey();
         }
      }
      return type.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
   }

   public EconomyProvider getDefaultEconomyProvider() {
      EconomyProvider configured = this.enabledProvidersById.get(normalizeProviderId(Settings.defaultCurrencyProviderId));
      return configured == null ? this.enabledProvidersById.values().iterator().next() : configured;
   }

   public Map<EconomyType, EconomyProvider> getEnabledEconomyProviders() {
      return Collections.unmodifiableMap(this.enabledEconomyProviders);
   }

   public boolean setup() {
      this.registeredEconomyProviders.entrySet().removeIf(entry -> entry.getKey() != EconomyType.CUSTOM);
      this.registeredProvidersById.entrySet().removeIf(entry -> !this.customProviderIds.contains(entry.getKey()));
      this.vaultPendingRegistration = false;
      this.registerDefaultProviders();
      return this.loadEnabledProviders();
   }

   public void registerDefaultProviders() {
      for(Map.Entry<String, EconomyType> configured : Settings.currencyProviderTypes.entrySet()) {
         String providerId = configured.getKey();
         EconomyType economyType = configured.getValue();
         if (this.registeredProvidersById.containsKey(providerId) || economyType == EconomyType.CUSTOM) {
            continue;
         }

         try {
            EconomyProvider economyProvider = this.loadEconomyProvider(economyType);
            this.setPrefixSuffixFromSettings(providerId, economyType, economyProvider);
            this.registeredProvidersById.put(providerId, economyProvider);
            this.registeredEconomyProviders.putIfAbsent(economyType, economyProvider);
         } catch (EconomyProviderLoadException exception) {
            // The loader already reports unavailable providers; keep probing the configured list.
         } catch (IllegalArgumentException exception) {
            this.main.warning("Could not enable " + economyType.name() + " economy support: " + exception.getMessage() + ".");
         } catch (RuntimeException | LinkageError exception) {
            this.main.warning("Skipping " + economyType.name() + " economy because its API is not available: " + exception.getClass().getSimpleName());
         }
      }
   }

   public boolean loadEnabledProviders() {
      this.enabledEconomyProviders.clear();
      this.enabledProvidersById.clear();
      boolean externalProviderAvailable = this.hasRegisteredExternalProvider();
      for(Map.Entry<String, EconomyType> configured : Settings.currencyProviderTypes.entrySet()) {
         String providerId = configured.getKey();
         EconomyType economyType = configured.getValue();
         if (economyType == EconomyType.INTERNAL
               && Settings.autoCurrencyProviderIds.contains(providerId)
               && externalProviderAvailable) {
            continue;
         }
         EconomyProvider economyProvider = this.registeredProvidersById.get(providerId);
         if (economyProvider == null) {
            continue;
         }

         this.setPrefixSuffixFromSettings(providerId, economyType, economyProvider);
         this.enabledProvidersById.put(providerId, economyProvider);
         this.enabledEconomyProviders.putIfAbsent(economyType, economyProvider);
         if (this.announcedProviders.add(providerId)) {
            this.main.debug("Economy | enabled " + providerId + " (" + economyProvider.getName() + ")");
         }
      }

      if (this.enabledProvidersById.isEmpty()) {
         this.disableBecauseNoEconomyLoaded();
      }
      return !this.enabledProvidersById.isEmpty();
   }

   private void disableBecauseNoEconomyLoaded() {
      this.main.warning("ZaminShop requires at least one enabled economy provider; plugin startup cannot continue.");
      Bukkit.getPluginManager().disablePlugin(this.main);
   }

   public synchronized boolean hasPendingVaultRegistration() {
      return this.vaultPendingRegistration;
   }

   public synchronized boolean refreshVaultProviderState() {
      if (!this.isVaultConfigured()) {
         return false;
      }

      boolean hadVaultProvider = this.registeredEconomyProviders.containsKey(EconomyType.VAULT);

      try {
         EconomyProvider economyProvider = this.loadEconomyProvider(EconomyType.VAULT, false);
         this.registerVaultProvider(economyProvider);
         this.loadEnabledProviders();
         if (!hadVaultProvider && this.enabledEconomyProviders.containsKey(EconomyType.VAULT)) {
            this.main.information("Economy: Vault economy service is now available.");
         }
         return !hadVaultProvider;
      } catch (EconomyProviderLoadException ignored) {
         if (!hadVaultProvider) {
            return false;
         }

         this.removeProviders(EconomyType.VAULT);
         this.loadEnabledProviders();
         this.main.warning("Economy: Vault economy service is no longer available.");
         return true;
      }
   }

   private EconomyProvider loadEconomyProvider(EconomyType economyType) throws EconomyProviderLoadException {
      return this.loadEconomyProvider(economyType, true);
   }

   private EconomyProvider loadEconomyProvider(EconomyType economyType, boolean logUnavailable) throws EconomyProviderLoadException {
      PluginManager pluginManager = Bukkit.getServer().getPluginManager();
      EconomyProvider economyProvider = null;
      String unavailableReason = null;
      switch (economyType) {
         case EXP:
            economyProvider = new EconomyExpProvider();
            break;
         case EXP_LEVELS:
            economyProvider = new EconomyExpLevelProvider();
            break;
         case EXCELLENT_ECONOMY:
            if (this.isPluginEnabled(Constants.PLUGIN_EXCELLENTECONOMY)) {
               economyProvider = new EconomyExcellentEconomyProvider(pluginManager.getPlugin(Constants.PLUGIN_EXCELLENTECONOMY));
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case GEMS_ECONOMY:
            if (this.isPluginEnabled(Constants.PLUGIN_GEMSECONOMY)) {
               economyProvider = new EconomyGemsEconomyProvider();
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case INTERNAL:
            economyProvider = new InternalEconomyProvider(
               this.main.getDataManager(),
               providerIdFor(economyType),
               Settings.currencySafetyDecimalPlaces
            );
            break;
         case ITEM:
            economyProvider = new ItemCurrencyEconomyProvider(ItemCurrencyDefinition.load(this.main.getConfigCurrency().getConfig()));
            break;
         case MYSQL_TOKENS:
            if (this.isPluginEnabled(Constants.PLUGIN_MYSQLTOKENS)) {
               economyProvider = new EconomyMySqlTokensProvider();
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case PLAYER_POINTS:
            if (this.isPluginEnabled(Constants.PLUGIN_PLAYERPOINTS)) {
               Object playerPoints = pluginManager.getPlugin(Constants.PLUGIN_PLAYERPOINTS);
               economyProvider = new EconomyPlayerPointsProvider(this.invokeNoArg(playerPoints, "getAPI"));
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case TOKEN_ENCHANT:
            if (this.isPluginEnabled(Constants.PLUGIN_TOKENENCHANT)) {
               economyProvider = new EconomyTokenEnchantProvider();
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case TOKEN_MANAGER:
            if (this.isPluginEnabled(Constants.PLUGIN_TOKENMANAGER)) {
               economyProvider = new EconomyTokenManagerProvider(pluginManager.getPlugin(Constants.PLUGIN_TOKENMANAGER));
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case VAULT:
            if (this.isPluginEnabled(Constants.PLUGIN_VAULT)) {
               RegisteredServiceProvider<Economy> registration = Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
               if (registration != null) {
                  economyProvider = new EconomyVaultProvider(registration.getProvider());
                  this.vaultPendingRegistration = false;
                  this.vaultPendingAnnouncementSent = false;
               } else {
                  this.vaultPendingRegistration = true;
                  unavailableReason = "Vault is installed but no economy service is registered yet";
               }
            } else {
               this.vaultPendingRegistration = false;
               this.vaultPendingAnnouncementSent = false;
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         case VOTING_PLUGIN:
            if (this.isPluginEnabled(Constants.PLUGIN_VOTINGPLUGIN)) {
               economyProvider = new EconomyVotingPluginProvider();
            } else {
               unavailableReason = "plugin is not installed or enabled";
            }
            break;
         default:
            break;
      }

      if (economyProvider == null) {
         if (logUnavailable) {
            this.logUnavailableEconomyProvider(economyType, unavailableReason);
         }
         throw new EconomyProviderLoadException();
      }

      return economyProvider;
   }

   private String providerIdFor(EconomyType economyType) {
      for (Map.Entry<String, EconomyType> entry : Settings.currencyProviderTypes.entrySet()) {
         if (entry.getValue() == economyType) {
            return entry.getKey();
         }
      }
      return economyType.name().toLowerCase(java.util.Locale.ROOT);
   }

   private boolean hasRegisteredExternalProvider() {
      for (Map.Entry<String, EconomyProvider> entry : this.registeredProvidersById.entrySet()) {
         EconomyType configuredType = Settings.currencyProviderTypes.get(entry.getKey());
         if (configuredType != null && configuredType != EconomyType.INTERNAL) {
            return true;
         }
      }
      return false;
   }

   private void logUnavailableEconomyProvider(EconomyType economyType, String reason) {
      String detail = reason == null || reason.trim().isEmpty() ? "the configured plugin or economy service is unavailable" : reason;
      if (economyType == EconomyType.VAULT && this.vaultPendingRegistration) {
         if (!this.vaultPendingAnnouncementSent) {
            this.main.information("Economy: Vault is installed, but its economy service is not ready yet. ZaminShop will keep checking.");
            this.vaultPendingAnnouncementSent = true;
         }
         return;
      }
      if (economyType == EconomyType.VAULT && this.canFailSoftWithoutVault()) {
         this.main.debug("Economy | skipping Vault provider: " + detail);
         return;
      }
      this.main.warning("Could not enable " + economyType.name() + " economy support: " + detail + '.');
   }

   private boolean canFailSoftWithoutVault() {
      return !this.customProviderIds.isEmpty() || Settings.autoCurrencyProviderIds.contains("internal");
   }

   private boolean isVaultConfigured() {
      for (EconomyType type : Settings.currencyProviderTypes.values()) {
         if (type == EconomyType.VAULT) {
            return true;
         }
      }
      return false;
   }

   private void registerVaultProvider(EconomyProvider economyProvider) {
      this.registeredEconomyProviders.put(EconomyType.VAULT, economyProvider);
      for (String providerId : this.getConfiguredProviderIds(EconomyType.VAULT)) {
         this.setPrefixSuffixFromSettings(providerId, EconomyType.VAULT, economyProvider);
         this.registeredProvidersById.put(providerId, economyProvider);
      }
   }

   private void removeProviders(EconomyType economyType) {
      this.registeredEconomyProviders.remove(economyType);
      for (String providerId : this.getConfiguredProviderIds(economyType)) {
         this.registeredProvidersById.remove(providerId);
         this.enabledProvidersById.remove(providerId);
      }
      this.enabledEconomyProviders.remove(economyType);
      if (economyType == EconomyType.VAULT) {
         this.vaultPendingRegistration = false;
      }
   }

   private Set<String> getConfiguredProviderIds(EconomyType economyType) {
      Set<String> providerIds = new LinkedHashSet<String>();
      for (Map.Entry<String, EconomyType> entry : Settings.currencyProviderTypes.entrySet()) {
         if (entry.getValue() == economyType) {
            providerIds.add(entry.getKey());
         }
      }
      return providerIds;
   }

   private Object invokeNoArg(Object target, String methodName) {
      if (target == null) {
         return null;
      }

      try {
         return target.getClass().getMethod(methodName).invoke(target);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private boolean isPluginEnabled(String pluginName) {
      Plugin plugin = Bukkit.getServer().getPluginManager().getPlugin(pluginName);
      return plugin != null && plugin.isEnabled();
   }

   private void setPrefixSuffixFromSettings(EconomyType economyType, EconomyProvider economyProvider) {
      this.setPrefixSuffixFromSettings(this.getProviderId(economyType), economyType, economyProvider);
   }

   private void setPrefixSuffixFromSettings(String providerId, EconomyType economyType, EconomyProvider economyProvider) {
      String currencyPrefix = Settings.getCurrencyPrefix(providerId, economyType);
      if (currencyPrefix != null) {
         economyProvider.setCurrencyPrefix(currencyPrefix);
      }

      String currencySuffix = Settings.getCurrencySuffix(providerId, economyType);
      if (currencySuffix != null) {
         economyProvider.setCurrencySuffix(currencySuffix);
      }
   }

   private boolean isBuiltInProvider(EconomyType economyType) {
      return economyType == EconomyType.EXP
            || economyType == EconomyType.EXP_LEVELS
            || economyType == EconomyType.INTERNAL
            || economyType == EconomyType.ITEM
            || economyType == EconomyType.CUSTOM;
   }

   private static String normalizeProviderId(String providerId) {
      return providerId == null ? "" : providerId.trim().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
   }
}
