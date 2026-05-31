package com.zamin.zaminshop.service.economy;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.exception.economy.EconomyProviderLoadException;
import com.zamin.zaminshop.hook.economy.EconomyCoinsEngineProvider;
import com.zamin.zaminshop.hook.economy.EconomyExpLevelProvider;
import com.zamin.zaminshop.hook.economy.EconomyExpProvider;
import com.zamin.zaminshop.hook.economy.EconomyGemsEconomyProvider;
import com.zamin.zaminshop.hook.economy.EconomyGringottsProvider;
import com.zamin.zaminshop.hook.economy.EconomyMySqlTokensProvider;
import com.zamin.zaminshop.hook.economy.EconomyPlayerPointsProvider;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.hook.economy.EconomyTokenEnchantProvider;
import com.zamin.zaminshop.hook.economy.EconomyTokenManagerProvider;
import com.zamin.zaminshop.hook.economy.EconomyVaultProvider;
import com.zamin.zaminshop.hook.economy.EconomyVotingPluginProvider;
import com.zamin.zaminshop.util.Constants;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyManager {
   private final ZaminShopPlugin main;
   private final Map<EconomyType, EconomyProvider> registeredEconomyProviders;
   private final Map<EconomyType, EconomyProvider> enabledEconomyProviders;

   public EconomyManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.registeredEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>();
      this.enabledEconomyProviders = new LinkedHashMap<EconomyType, EconomyProvider>();
   }

   public void registerCustomEconomyProvider(EconomyProvider economyProvider) {
      EconomyType economyType = EconomyType.CUSTOM;
      this.setPrefixSuffixFromSettings(economyType, economyProvider);
      this.registeredEconomyProviders.put(economyType, economyProvider);
      this.main.debug("Registered custom economy provider '" + economyProvider.getName() + "'.");
   }

   public EconomyProvider getEconomyProvider(EconomyType economyType) {
      return this.enabledEconomyProviders.containsKey(economyType) ? this.enabledEconomyProviders.get(economyType) : this.getDefaultEconomyProvider();
   }

   public EconomyProvider getDefaultEconomyProvider() {
      return this.enabledEconomyProviders.values().iterator().next();
   }

   public Map<EconomyType, EconomyProvider> getEnabledEconomyProviders() {
      return Collections.unmodifiableMap(this.enabledEconomyProviders);
   }

   public boolean setup() {
      this.registerDefaultProviders();
      return this.loadEnabledProviders();
   }

   public void registerDefaultProviders() {
      for(EconomyType economyType : Settings.economyTypes) {
         if (this.registeredEconomyProviders.containsKey(economyType) || economyType == EconomyType.CUSTOM) {
            continue;
         }

         try {
            EconomyProvider economyProvider = this.loadEconomyProvider(economyType);
            this.registeredEconomyProviders.put(economyType, economyProvider);
         } catch (EconomyProviderLoadException exception) {
            // The loader already reports unavailable providers; keep probing the configured list.
         } catch (RuntimeException | LinkageError exception) {
            this.main.warning("Skipping " + economyType.name() + " economy because its API is not available: " + exception.getClass().getSimpleName());
         }
      }
   }

   public boolean loadEnabledProviders() {
      this.enabledEconomyProviders.clear();
      for(EconomyType economyType : Settings.economyTypes) {
         EconomyProvider economyProvider = this.registeredEconomyProviders.get(economyType);
         if (economyProvider == null) {
            continue;
         }

         this.setPrefixSuffixFromSettings(economyType, economyProvider);
         this.enabledEconomyProviders.put(economyType, economyProvider);
         this.main.debug(economyProvider.getName() + " economy enabled.");
      }

      if (this.enabledEconomyProviders.isEmpty()) {
         this.disableBecauseNoEconomyLoaded();
      }
      return !this.enabledEconomyProviders.isEmpty();
   }

   private void disableBecauseNoEconomyLoaded() {
      this.main.warning("ZaminShop requires at least one enabled economy provider; plugin startup cannot continue.");
      Bukkit.getPluginManager().disablePlugin(this.main);
   }

   private EconomyProvider loadEconomyProvider(EconomyType economyType) throws EconomyProviderLoadException {
      PluginManager pluginManager = Bukkit.getServer().getPluginManager();
      EconomyProvider economyProvider = null;
      switch (economyType) {
         case EXP:
            economyProvider = new EconomyExpProvider();
            break;
         case EXP_LEVELS:
            economyProvider = new EconomyExpLevelProvider();
            break;
         case COINS_ENGINE:
            if (this.isPluginEnabled(Constants.PLUGIN_COINSENGINE)) {
               economyProvider = new EconomyCoinsEngineProvider();
            }
            break;
         case GEMS_ECONOMY:
            if (this.isPluginEnabled(Constants.PLUGIN_GEMSECONOMY)) {
               economyProvider = new EconomyGemsEconomyProvider();
            }
            break;
         case GRINGOTTS:
            if (this.isPluginEnabled(Constants.PLUGIN_GRINGOTTS)) {
               Object gringotts = pluginManager.getPlugin(Constants.PLUGIN_GRINGOTTS);
               economyProvider = new EconomyGringottsProvider(this.invokeNoArg(gringotts, "getEco"));
            }
            break;
         case MYSQL_TOKENS:
            if (this.isPluginEnabled(Constants.PLUGIN_MYSQLTOKENS)) {
               economyProvider = new EconomyMySqlTokensProvider();
            }
            break;
         case PLAYER_POINTS:
            if (this.isPluginEnabled(Constants.PLUGIN_PLAYERPOINTS)) {
               Object playerPoints = pluginManager.getPlugin(Constants.PLUGIN_PLAYERPOINTS);
               economyProvider = new EconomyPlayerPointsProvider(this.invokeNoArg(playerPoints, "getAPI"));
            }
            break;
         case TOKEN_ENCHANT:
            if (this.isPluginEnabled(Constants.PLUGIN_TOKENENCHANT)) {
               economyProvider = new EconomyTokenEnchantProvider();
            }
            break;
         case TOKEN_MANAGER:
            if (this.isPluginEnabled(Constants.PLUGIN_TOKENMANAGER)) {
               economyProvider = new EconomyTokenManagerProvider(pluginManager.getPlugin(Constants.PLUGIN_TOKENMANAGER));
            }
            break;
         case VAULT:
            if (this.isPluginEnabled(Constants.PLUGIN_VAULT)) {
               RegisteredServiceProvider<Economy> registration = Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
               if (registration != null) {
                  economyProvider = new EconomyVaultProvider(registration.getProvider());
               }
            }
            break;
         case VOTING_PLUGIN:
            if (this.isPluginEnabled(Constants.PLUGIN_VOTINGPLUGIN)) {
               economyProvider = new EconomyVotingPluginProvider();
            }
            break;
         default:
            break;
      }

      if (economyProvider == null) {
         this.main.warning("Failed to register " + economyType.name() + " economy.");
         throw new EconomyProviderLoadException();
      }

      this.main.debug(economyProvider.getName() + " economy registered.");
      this.setPrefixSuffixFromSettings(economyType, economyProvider);
      return economyProvider;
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
      String currencyPrefix = Settings.getCurrencyPrefix(economyType);
      if (currencyPrefix != null) {
         economyProvider.setCurrencyPrefix(currencyPrefix);
      }

      String currencySuffix = Settings.getCurrencySuffix(economyType);
      if (currencySuffix != null) {
         economyProvider.setCurrencySuffix(currencySuffix);
      }
   }
}
