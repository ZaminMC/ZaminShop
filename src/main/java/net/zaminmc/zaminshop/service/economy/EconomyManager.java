package net.zaminmc.zaminshop.service.economy;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.economy.EconomyProviderLoadException;
import net.zaminmc.zaminshop.hook.economy.EconomyExpLevelProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyExpProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyEssentialsProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyExcellentEconomyProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyGemsEconomyProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyMySqlTokensProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyPlayerPointsProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.hook.economy.InternalEconomyProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyTokenEnchantProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyTokenManagerProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyVaultProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyVaultUnlockedProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyVotingPluginProvider;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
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
   private final Map<String, String> providerStatusReasons;
   private boolean vaultPendingRegistration;
   private boolean vaultPendingAnnouncementSent;
   private String selectedProviderId;

   public EconomyManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.registeredEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>();
      this.enabledEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>();
      this.registeredProvidersById = new LinkedHashMap<String, EconomyProvider>();
      this.enabledProvidersById = new LinkedHashMap<String, EconomyProvider>();
      this.customProviderIds = new HashSet<String>();
      this.announcedProviders = new HashSet<String>();
      this.providerStatusReasons = new LinkedHashMap<String, String>();
      this.vaultPendingRegistration = false;
      this.vaultPendingAnnouncementSent = false;
      this.selectedProviderId = "";
   }

   public void registerCustomEconomyProvider(EconomyProvider economyProvider) {
      this.registerCustomEconomyProvider(EconomyProviderIds.normalize(economyProvider.getId()), economyProvider);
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
      return EconomyProviderIds.normalize(provider.getId());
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
      EconomyProvider selected = this.enabledProvidersById.get(this.selectedProviderId);
      return selected == null && !this.enabledProvidersById.isEmpty() ? this.enabledProvidersById.values().iterator().next() : selected;
   }

   public Map<EconomyType, EconomyProvider> getEnabledEconomyProviders() {
      return Collections.unmodifiableMap(this.enabledEconomyProviders);
   }

   public Map<String, String> getProviderStatusReasons() {
      return Collections.unmodifiableMap(this.providerStatusReasons);
   }

   public String getSelectedProviderId() {
      return this.selectedProviderId;
   }

   public State captureState() {
      return new State(
         this.registeredEconomyProviders,
         this.enabledEconomyProviders,
         this.registeredProvidersById,
         this.enabledProvidersById,
         this.customProviderIds,
         this.announcedProviders,
         this.providerStatusReasons,
         this.vaultPendingRegistration,
         this.vaultPendingAnnouncementSent,
         this.selectedProviderId
      );
   }

   public void restoreState(State state) {
      if (state == null) {
         return;
      }

      this.registeredEconomyProviders.clear();
      this.registeredEconomyProviders.putAll(state.registeredEconomyProviders);
      this.enabledEconomyProviders.clear();
      this.enabledEconomyProviders.putAll(state.enabledEconomyProviders);
      this.registeredProvidersById.clear();
      this.registeredProvidersById.putAll(state.registeredProvidersById);
      this.enabledProvidersById.clear();
      this.enabledProvidersById.putAll(state.enabledProvidersById);
      this.customProviderIds.clear();
      this.customProviderIds.addAll(state.customProviderIds);
      this.announcedProviders.clear();
      this.announcedProviders.addAll(state.announcedProviders);
      this.providerStatusReasons.clear();
      this.providerStatusReasons.putAll(state.providerStatusReasons);
      this.vaultPendingRegistration = state.vaultPendingRegistration;
      this.vaultPendingAnnouncementSent = state.vaultPendingAnnouncementSent;
      this.selectedProviderId = state.selectedProviderId;
   }

   public boolean isProviderEnabled(String providerId) {
      return this.enabledProvidersById.containsKey(normalizeProviderId(providerId));
   }

   public boolean setup() {
      this.registeredEconomyProviders.entrySet().removeIf(entry -> entry.getKey() != EconomyType.CUSTOM);
      this.registeredProvidersById.entrySet().removeIf(entry -> !this.customProviderIds.contains(entry.getKey()));
      this.providerStatusReasons.clear();
      this.vaultPendingRegistration = false;
      this.selectedProviderId = "";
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
         if (Settings.autoCurrencyProviderIds.contains(providerId) && !this.supportsAutoEnable(economyType)) {
            this.noteProviderState(providerId, "skipped because enabled: auto is only supported for zaminbalance");
            this.main.warning("Economy: provider '" + providerId + "' uses enabled: auto, but only zaminbalance supports auto fallback.");
            continue;
         }

         try {
            EconomyProvider economyProvider = this.loadEconomyProvider(economyType);
            this.setPrefixSuffixFromSettings(providerId, economyType, economyProvider);
            this.registeredProvidersById.put(providerId, economyProvider);
            this.registeredEconomyProviders.putIfAbsent(economyType, economyProvider);
            this.noteProviderState(providerId, "ready");
         } catch (EconomyProviderLoadException exception) {
            // The loader already reports unavailable providers; keep probing the configured list.
         } catch (IllegalArgumentException exception) {
            this.main.warning("Could not enable " + economyType.name() + " economy support: " + exception.getMessage() + ".");
         } catch (RuntimeException | LinkageError exception) {
            String detail = this.describeApiUnavailable(economyType, exception);
            this.noteProviderState(this.providerIdFor(economyType), detail);
            this.logUnavailableEconomyProvider(economyType, detail);
         }
      }
   }

   public boolean loadEnabledProviders() {
      this.enabledEconomyProviders.clear();
      this.enabledProvidersById.clear();
      this.providerStatusReasons.clear();
      this.selectedProviderId = "";
      boolean externalProviderAvailable = this.hasRegisteredExternalProvider();
      for(Map.Entry<String, EconomyType> configured : Settings.currencyProviderTypes.entrySet()) {
         String providerId = configured.getKey();
         EconomyType economyType = configured.getValue();
         if (Settings.disabledCurrencyProviderIds.contains(providerId)) {
            this.noteProviderState(providerId, "disabled in currency.yml");
            continue;
         }
         if (Settings.autoCurrencyProviderIds.contains(providerId) && !this.supportsAutoEnable(economyType)) {
            this.noteProviderState(providerId, "skipped because enabled: auto is only supported for zaminbalance");
            continue;
         }
         if (economyType == EconomyType.INTERNAL
               && Settings.autoCurrencyProviderIds.contains(providerId)
               && externalProviderAvailable) {
            this.noteProviderState(providerId, "waiting as the final fallback because another provider is available");
            continue;
         }
         EconomyProvider economyProvider = this.registeredProvidersById.get(providerId);
         if (economyProvider == null) {
            this.noteProviderState(providerId, "registered provider is unavailable");
            continue;
         }
         if (!economyProvider.isReady()) {
            this.noteProviderState(providerId, this.firstNonBlank(economyProvider.explainStatus(), "provider is not ready"));
            continue;
         }

         this.setPrefixSuffixFromSettings(providerId, economyType, economyProvider);
         this.enabledProvidersById.put(providerId, economyProvider);
         this.enabledEconomyProviders.putIfAbsent(economyType, economyProvider);
         this.noteProviderState(providerId, "enabled");
         if (this.announcedProviders.add(providerId)) {
            this.main.debug("Economy | enabled " + providerId + " (" + economyProvider.getName() + ")");
         }
      }

      this.selectedProviderId = this.selectProviderId();

      if (this.enabledProvidersById.isEmpty()) {
         this.disableBecauseNoEconomyLoaded();
      }
      return !this.enabledProvidersById.isEmpty() && !this.selectedProviderId.isEmpty();
   }

   private void disableBecauseNoEconomyLoaded() {
      this.main.warning("ZaminShop requires at least one enabled economy provider; plugin startup cannot continue.");
      Bukkit.getPluginManager().disablePlugin(this.main);
   }

   public synchronized boolean hasPendingVaultRegistration() {
      return this.vaultPendingRegistration;
   }

   /**
    * Re-probes configured economy providers whose backing plugin was not loaded
    * when ZaminShop started. Without this, an economy plugin enabling after
    * ZaminShop stays unavailable until a manual reload.
    *
    * @return true when provider registration or selection changed
    */
   public synchronized boolean refreshLateLoadedProviders() {
      boolean registeredNewProvider = false;
      for (Map.Entry<String, EconomyType> configured : Settings.currencyProviderTypes.entrySet()) {
         if (configured.getValue() == EconomyType.CUSTOM || this.registeredProvidersById.containsKey(configured.getKey())) {
            continue;
         }

         try {
            EconomyProvider economyProvider = this.loadEconomyProvider(configured.getValue(), false);
            this.setPrefixSuffixFromSettings(configured.getKey(), configured.getValue(), economyProvider);
            this.registeredProvidersById.put(configured.getKey(), economyProvider);
            this.registeredEconomyProviders.putIfAbsent(configured.getValue(), economyProvider);
            registeredNewProvider = true;
            this.main.information("Economy: provider '" + configured.getKey() + "' is now available.");
         } catch (EconomyProviderLoadException stillUnavailable) {
            // The provider's plugin is still missing; nothing to announce.
         } catch (RuntimeException | LinkageError ignored) {
            // Broken provider API; the next refresh retries.
         }
      }

      if (!registeredNewProvider) {
         return false;
      }

      return this.loadEnabledProviders();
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
         case ESSENTIALS:
            if (this.isPluginEnabled(Constants.PLUGIN_ESSENTIALS)) {
               economyProvider = new EconomyEssentialsProvider();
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
            RegisteredServiceProvider<Economy> registration = Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
            if (registration != null && registration.getProvider() != null) {
               economyProvider = new EconomyVaultProvider(registration.getProvider());
               this.vaultPendingRegistration = false;
               this.vaultPendingAnnouncementSent = false;
               break;
            }

            Object vaultUnlockedEconomy = this.findVaultUnlockedEconomyService();
            if (vaultUnlockedEconomy != null) {
               economyProvider = new EconomyVaultUnlockedProvider(vaultUnlockedEconomy);
               this.vaultPendingRegistration = false;
               this.vaultPendingAnnouncementSent = false;
               break;
            }

            if (this.isPluginEnabled(Constants.PLUGIN_VAULT)) {
               this.vaultPendingRegistration = true;
               unavailableReason = "Vault is installed but no economy service is registered yet";
            } else if (this.isPluginEnabled(Constants.PLUGIN_VAULT_UNLOCKED) || HookReflection.isClassAvailable("net.milkbowl.vault2.economy.Economy")) {
               this.vaultPendingRegistration = true;
               unavailableReason = "VaultUnlocked is installed but no economy service is registered yet";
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
         this.noteProviderState(this.providerIdFor(economyType), this.firstNonBlank(unavailableReason, "provider is unavailable"));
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
         if (configuredType != null && configuredType != EconomyType.INTERNAL && entry.getValue() != null && entry.getValue().isReady()) {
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
      if (this.canFailSoftWithoutProvider(economyType, detail)) {
         this.main.debug("Economy | skipping " + economyType.name() + " provider: " + detail);
         return;
      }
      this.main.warning("Could not enable " + economyType.name() + " economy support: " + detail + '.');
   }

   private boolean canFailSoftWithoutProvider(EconomyType economyType, String detail) {
      if (detail == null) {
         return false;
      }
      String normalizedDetail = detail.trim().toLowerCase(java.util.Locale.ROOT);
      if (!normalizedDetail.contains("plugin is not installed or enabled")
            && !normalizedDetail.contains("no economy service is registered yet")
            && !normalizedDetail.contains("api classes are unavailable")) {
         return false;
      }

      for (String providerId : Settings.currencyProviderTypes.keySet()) {
         if (Settings.disabledCurrencyProviderIds.contains(providerId)) {
            continue;
         }
         EconomyType configuredType = Settings.currencyProviderTypes.get(providerId);
         if (configuredType == economyType) {
            continue;
         }
         return true;
      }
      return false;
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

   private Object findVaultUnlockedEconomyService() {
      try {
         Class<?> serviceClass = Class.forName("net.milkbowl.vault2.economy.Economy");
         Object registration = Bukkit.getServer().getServicesManager().getRegistration(serviceClass);
         if (registration == null) {
            return null;
         }
         Object provider = HookReflection.invoke(registration, "getProvider", new Class[0]);
         return provider == null ? null : provider;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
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
      return economyType == EconomyType.ESSENTIALS
            || economyType == EconomyType.EXP
            || economyType == EconomyType.EXP_LEVELS
            || economyType == EconomyType.INTERNAL
            || economyType == EconomyType.ITEM
            || economyType == EconomyType.CUSTOM;
   }

   private static String normalizeProviderId(String providerId) {
      return EconomyProviderIds.normalize(providerId);
   }

   private boolean supportsAutoEnable(EconomyType economyType) {
      return economyType == EconomyType.INTERNAL;
   }

   private void noteProviderState(String providerId, String status) {
      String normalizedId = normalizeProviderId(providerId);
      if (!normalizedId.isEmpty() && status != null && !status.trim().isEmpty()) {
         this.providerStatusReasons.put(normalizedId, status);
      }
   }

   private String selectProviderId() {
      if (this.enabledProvidersById.isEmpty()) {
         return "";
      }

      String configuredDefault = normalizeProviderId(Settings.defaultCurrencyProviderId);
      if (!configuredDefault.isEmpty()) {
         if (Settings.disabledCurrencyProviderIds.contains(configuredDefault)) {
            this.main.warning("Economy: default-provider '" + configuredDefault + "' is disabled, so it was skipped.");
         } else if (!this.isConfiguredProvider(configuredDefault)) {
            this.main.warning("Economy: default-provider '" + configuredDefault + "' is unknown, so the priority list will be used instead.");
         } else if (this.enabledProvidersById.containsKey(configuredDefault)) {
            return configuredDefault;
         } else {
            this.main.debug("Economy | skipped default-provider '" + configuredDefault + "': " + this.firstNonBlank(this.providerStatusReasons.get(configuredDefault), "provider is not ready"));
         }
      }

      for (String providerId : Settings.currencyProviderPriority) {
         String normalizedId = normalizeProviderId(providerId);
         if (normalizedId.isEmpty() || EconomyProviderIds.ZAMIN_BALANCE.equals(normalizedId)) {
            continue;
         }
         if (Settings.disabledCurrencyProviderIds.contains(normalizedId)) {
            continue;
         }
         if (!this.isConfiguredProvider(normalizedId)) {
            this.main.warning("Economy: provider-priority contains unknown provider '" + normalizedId + "'.");
            continue;
         }
         if (this.enabledProvidersById.containsKey(normalizedId)) {
            return normalizedId;
         }
      }

      for (String providerId : this.enabledProvidersById.keySet()) {
         if (!EconomyProviderIds.ZAMIN_BALANCE.equals(providerId)) {
            return providerId;
         }
      }

      if (this.enabledProvidersById.containsKey(EconomyProviderIds.ZAMIN_BALANCE)) {
         return EconomyProviderIds.ZAMIN_BALANCE;
      }
      return "";
   }

   private boolean isConfiguredProvider(String providerId) {
      return this.customProviderIds.contains(providerId)
         || Settings.currencyProviderTypes.containsKey(providerId)
         || EconomyProviderIds.isKnown(providerId);
   }

   private String firstNonBlank(String value, String fallback) {
      return value == null || value.trim().isEmpty() ? fallback : value;
   }

   private String describeApiUnavailable(EconomyType economyType, Throwable throwable) {
      if (economyType == EconomyType.VAULT) {
         if (!this.isPluginEnabled(Constants.PLUGIN_VAULT) && !this.isPluginEnabled(Constants.PLUGIN_VAULT_UNLOCKED)) {
            return "plugin is not installed or enabled";
         }
         if (this.isPluginEnabled(Constants.PLUGIN_VAULT)) {
            return "Vault plugin was found, but Vault API classes are unavailable";
         }
         if (this.isPluginEnabled(Constants.PLUGIN_VAULT_UNLOCKED)) {
            return "VaultUnlocked plugin was found, but Vault API classes are unavailable";
         }
      } else if (economyType == EconomyType.ESSENTIALS) {
         if (!this.isPluginEnabled(Constants.PLUGIN_ESSENTIALS)) {
            return "plugin is not installed or enabled";
         }
         return "Essentials plugin was found, but its API classes are unavailable";
      }

      String exceptionName = throwable == null ? "" : throwable.getClass().getSimpleName();
      return exceptionName.isEmpty() ? "provider API classes are unavailable" : "provider API classes are unavailable (" + exceptionName + ")";
   }

   public static final class State {
      private final Map<EconomyType, EconomyProvider> registeredEconomyProviders;
      private final Map<EconomyType, EconomyProvider> enabledEconomyProviders;
      private final Map<String, EconomyProvider> registeredProvidersById;
      private final Map<String, EconomyProvider> enabledProvidersById;
      private final Set<String> customProviderIds;
      private final Set<String> announcedProviders;
      private final Map<String, String> providerStatusReasons;
      private final boolean vaultPendingRegistration;
      private final boolean vaultPendingAnnouncementSent;
      private final String selectedProviderId;

      private State(
         Map<EconomyType, EconomyProvider> registeredEconomyProviders,
         Map<EconomyType, EconomyProvider> enabledEconomyProviders,
         Map<String, EconomyProvider> registeredProvidersById,
         Map<String, EconomyProvider> enabledProvidersById,
         Set<String> customProviderIds,
         Set<String> announcedProviders,
         Map<String, String> providerStatusReasons,
         boolean vaultPendingRegistration,
         boolean vaultPendingAnnouncementSent,
         String selectedProviderId
      ) {
         this.registeredEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>(registeredEconomyProviders);
         this.enabledEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>(enabledEconomyProviders);
         this.registeredProvidersById = new LinkedHashMap<String, EconomyProvider>(registeredProvidersById);
         this.enabledProvidersById = new LinkedHashMap<String, EconomyProvider>(enabledProvidersById);
         this.customProviderIds = new HashSet<String>(customProviderIds);
         this.announcedProviders = new HashSet<String>(announcedProviders);
         this.providerStatusReasons = new LinkedHashMap<String, String>(providerStatusReasons);
         this.vaultPendingRegistration = vaultPendingRegistration;
         this.vaultPendingAnnouncementSent = vaultPendingAnnouncementSent;
         this.selectedProviderId = selectedProviderId == null ? "" : selectedProviderId;
      }
   }
}
