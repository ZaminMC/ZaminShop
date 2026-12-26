package net.zaminmc.zaminshop.hook.spawner.external;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.exception.api.ExternalSpawnerProviderNameConflictException;
import net.zaminmc.zaminshop.hook.spawner.external.provider.ExternalSpawnerProvider;
import org.apache.commons.lang3.StringUtils;

public class ExternalSpawnerHandler {
   private final ZaminShopPlugin plugin;
   private final List<ExternalSpawnerProvider> registeredProviders;
   private ExternalSpawnerProvider provider;

   public ExternalSpawnerHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.registeredProviders = new ArrayList<>();
   }

   public void registerExternalSpawnerProvider(ExternalSpawnerProvider provider) throws ExternalSpawnerProviderNameConflictException {
      String providerName = provider.getName();
      if (this.getSpawnerProvider(providerName).isPresent()) {
         throw new ExternalSpawnerProviderNameConflictException(providerName);
      }

      this.registeredProviders.add(provider);
      this.plugin.debug("Registered spawners support for " + providerName + ".");
   }

   public void setupMainProvider() {
      // Reloads may change or remove the selected provider. Always resolve from
      // the current configuration instead of retaining the previous selection.
      this.provider = null;
      if (this.registeredProviders.size() > 1) {
         if (StringUtils.isEmpty(Settings.spawnerProvider)) {
            this.plugin.warnWithDetails("multiple spawner providers were detected: " + this.buildRegisteredProvidersList() + ".", "no spawnerProvider value is set in config.yml.", "set spawnerProvider to one of the detected providers or keep using built-in spawner support.");
         } else {
            Optional<ExternalSpawnerProvider> configuredProvider = this.getSpawnerProvider(Settings.spawnerProvider);
            if (!configuredProvider.isPresent()) {
               this.plugin.warnWithDetails("invalid spawnerProvider '" + Settings.spawnerProvider + "'.", "available providers are " + this.buildRegisteredProvidersList() + ".", "set spawnerProvider to one of the available provider names or remove it to use built-in spawner support.");
            } else {
               this.provider = configuredProvider.get();
            }
         }
      } else if (this.registeredProviders.size() == 1) {
         this.provider = this.registeredProviders.get(0);
      }
   }

   public ExternalSpawnerProvider getProvider() {
      return this.provider;
   }

   public boolean isProviderSetup() {
      return this.provider != null;
   }

   private String buildRegisteredProvidersList() {
      StringBuilder providers = new StringBuilder();

      for (ExternalSpawnerProvider registeredProvider : this.registeredProviders) {
         providers.append(registeredProvider.getName()).append(", ");
      }

      if (providers.toString().endsWith(", ")) {
         providers = new StringBuilder(providers.substring(0, providers.length() - 2));
      }

      return providers.toString();
   }

   private Optional<ExternalSpawnerProvider> getSpawnerProvider(String providerName) {
      return this.registeredProviders.stream()
            .filter(registeredProvider -> registeredProvider.matchesName(providerName))
            .findFirst();
   }
}


