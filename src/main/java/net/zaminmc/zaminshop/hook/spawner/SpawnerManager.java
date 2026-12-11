package net.zaminmc.zaminshop.hook.spawner;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.exception.api.ExternalSpawnerProviderNameConflictException;
import net.zaminmc.zaminshop.hook.spawner.external.ExternalSpawnerHandler;
import net.zaminmc.zaminshop.hook.spawner.external.provider.ExternalSpawnerProvider;
import net.zaminmc.zaminshop.hook.spawner.internal.InternalSpawnerHandler;
import net.zaminmc.zaminshop.util.Constants;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;

/**
 * Selects and owns the active spawner integration.
 *
 * <p>Setup is reload-safe: the built-in listener is registered at most once
 * and is removed when an external provider becomes active.</p>
 */
public class SpawnerManager {
   private final ZaminShopPlugin plugin;
   private InternalSpawnerHandler internalHandler;
   private final ExternalSpawnerHandler externalHandler;
   private String announcedProvider;

   public SpawnerManager(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.externalHandler = new ExternalSpawnerHandler(plugin);
   }

   public void setup() {
      if (!this.plugin.isEnabled()) {
         return;
      }

      this.printMineableSpawnersBridgeInfo();
      this.printSilkSpawnersBridgeInfo();
      this.externalHandler.setupMainProvider();
      if (this.externalHandler.isProviderSetup()) {
         this.shutdownInternalHandler();
         String providerName = this.externalHandler.getProvider().getName();
         if (!providerName.equalsIgnoreCase(this.announcedProvider)) {
            this.plugin.debug("Spawners | enabled provider " + providerName);
            this.announcedProvider = providerName;
         }
      } else if (this.internalHandler == null) {
         this.internalHandler = new InternalSpawnerHandler(this.plugin);
         this.announcedProvider = null;
      }
   }

   /**
    * Releases listeners owned by the built-in spawner implementation.
    */
   public void shutdown() {
      this.shutdownInternalHandler();
   }

   public ItemStack getSpawnerItem(EntityType entityType) {
      return this.externalHandler.isProviderSetup()
            ? this.externalHandler.getProvider().getSpawnerItem(entityType)
            : this.internalHandler.getSpawnerItem(entityType);
   }

   public EntityType getEntityType(ItemStack itemStack) {
      return this.externalHandler.isProviderSetup()
            ? this.externalHandler.getProvider().getSpawnerEntityType(itemStack)
            : this.internalHandler.getEntityType(itemStack);
   }

   public void registerExternalSpawnerProvider(ExternalSpawnerProvider provider) throws ExternalSpawnerProviderNameConflictException {
      this.externalHandler.registerExternalSpawnerProvider(provider);
   }

   public boolean isUsingExternalProvider() {
      return this.externalHandler.isProviderSetup();
   }

   public String getActiveProviderName() {
      return this.externalHandler.isProviderSetup() ? this.externalHandler.getProvider().getName() : "Built-in";
   }

   private void shutdownInternalHandler() {
      if (this.internalHandler != null) {
         this.internalHandler.shutdown();
         this.internalHandler = null;
      }
   }

   private void printMineableSpawnersBridgeInfo() {
      PluginManager pluginManager = Bukkit.getPluginManager();
      if (pluginManager.getPlugin(Constants.PLUGIN_MINEABLESPAWNERS) != null && pluginManager.getPlugin(Constants.PLUGIN_MINEABLESPAWNERS_BRIDGE) == null) {
         this.plugin.warnWithDetails(Constants.PLUGIN_MINEABLESPAWNERS + " was detected but is not hooked.", "the bridge plugin '" + Constants.PLUGIN_MINEABLESPAWNERS_BRIDGE + "' is missing.", "install the bridge addon from " + Constants.URL_MINEABLESPAWNERS_BRIDGE + ".");
      }
   }

   private void printSilkSpawnersBridgeInfo() {
      PluginManager pluginManager = Bukkit.getPluginManager();
      if (pluginManager.getPlugin(Constants.PLUGIN_SILKSPAWNERS) != null && pluginManager.getPlugin(Constants.PLUGIN_SILKSPAWNERS_BRIDGE) == null) {
         this.plugin.warnWithDetails(Constants.PLUGIN_SILKSPAWNERS + " was detected but is not hooked.", "the bridge plugin '" + Constants.PLUGIN_SILKSPAWNERS_BRIDGE + "' is missing.", "install the bridge addon from " + Constants.URL_SILKSPAWNERS_BRIDGE + ".");
      }
   }
}


