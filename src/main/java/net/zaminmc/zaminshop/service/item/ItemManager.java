package net.zaminmc.zaminshop.service.item;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.hook.item.BreweryItemProvider;
import net.zaminmc.zaminshop.hook.item.CrackShotItemProvider;
import net.zaminmc.zaminshop.hook.item.CraftEngineItemProvider;
import net.zaminmc.zaminshop.hook.item.CustomItemsItemProvider;
import net.zaminmc.zaminshop.hook.item.ExecutableBlocksItemProvider;
import net.zaminmc.zaminshop.hook.item.ExecutableItemsItemProvider;
import net.zaminmc.zaminshop.hook.item.HeadDatabaseItemProvider;
import net.zaminmc.zaminshop.hook.item.ItemProvider;
import net.zaminmc.zaminshop.hook.item.ItemsAdderItemProvider;
import net.zaminmc.zaminshop.hook.item.MMOItemsItemProvider;
import net.zaminmc.zaminshop.hook.item.MythicMobsItemsItemProvider;
import net.zaminmc.zaminshop.hook.item.NexoItemProvider;
import net.zaminmc.zaminshop.hook.item.OraxenItemProvider;
import net.zaminmc.zaminshop.hook.item.QualityArmoryItemProvider;
import net.zaminmc.zaminshop.hook.item.SlimefunItemProvider;
import net.zaminmc.zaminshop.hook.item.WeaponMechanicsItemProvider;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.PluginUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;

public class ItemManager {
   private final ZaminShopPlugin main;
   private final List<ItemProvider> itemProviders;
   private final Set<String> announcedProviders;
   private final Set<String> pendingProviders;
   private final Set<String> refreshedLateProviders;

   public ItemManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.itemProviders = new ArrayList<ItemProvider>();
      this.announcedProviders = new HashSet<String>();
      this.pendingProviders = new HashSet<String>();
      this.refreshedLateProviders = new HashSet<String>();
   }

   public void registerDefaultItemProviders() {
      PluginManager pluginManager = Bukkit.getPluginManager();
      this.registerHeadDatabaseProvider(pluginManager);
      this.registerIfInstalled(Constants.PLUGIN_MMOITEMS, MMOItemsItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_CRACKSHOT, CrackShotItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_NEXO, NexoItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_ORAXEN, OraxenItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_CRAFTENGINE, CraftEngineItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_CUSTOMITEMS, CustomItemsItemProvider::new);
      this.registerBreweryProvider();
      this.registerExecutableBlocksProvider(pluginManager);
      this.registerExecutableItemsProvider(pluginManager);
      this.registerItemsAdderProvider(pluginManager);
      this.registerIfInstalled(Constants.PLUGIN_SLIMEFUN, SlimefunItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_MYTHICMOBS, MythicMobsItemsItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_QUALITYARMORY, QualityArmoryItemProvider::new);
      this.registerIfInstalled(Constants.PLUGIN_WEAPONMECHANICS, WeaponMechanicsItemProvider::new);
   }

   public void registerItemProvider(ItemProvider itemProvider) {
      this.registerItemProvider(itemProvider, true);
   }

   public void registerItemProvider(ItemProvider itemProvider, boolean logRegistration) {
      if (itemProvider == null || this.containsProvider(itemProvider.getName())) {
         return;
      }
      this.itemProviders.add(itemProvider);
      if (logRegistration) {
         this.main.debug("Items | registered provider " + itemProvider.getName());
      }
   }

   public boolean areAllProvidersReady() {
      this.refreshProviderStatuses();
      return this.itemProviders.stream().allMatch(ItemProvider::isReady);
   }

   /**
    * Refreshes optional provider state without delaying shop startup.
    */
   public void refreshProviderStatuses() {
      Iterator<ItemProvider> iterator = this.itemProviders.iterator();
      while(iterator.hasNext()) {
         ItemProvider provider = iterator.next();
         if (provider == null) {
            this.main.warning("Removing NULL item provider!");
            iterator.remove();
            continue;
         }
         this.refreshProviderStatus(provider);
      }
   }

   public ItemStack loadItem(ConfigurationSection section) {
      for(ItemProvider itemProvider : this.itemProviders) {
         this.refreshProviderStatus(itemProvider);
         if (!itemProvider.isReady()) {
            continue;
         }
         try {
            ItemStack itemStack = itemProvider.loadItem(section);
            if (itemStack != null) {
               return itemStack;
            }
         } catch (RuntimeException | LinkageError exception) {
            this.main.warning("Item provider " + itemProvider.getName() + " failed while loading an item: " + exception.getClass().getSimpleName());
         }
      }
      return null;
   }

   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      for(ItemProvider provider : this.itemProviders) {
         this.refreshProviderStatus(provider);
         if (!provider.isReady()) {
            continue;
         }
         try {
            if (provider.compare(firstItem, secondItem)) {
               return true;
            }
         } catch (RuntimeException | LinkageError exception) {
            this.main.debug("Item provider " + provider.getName() + " failed during comparison: " + exception.getClass().getSimpleName());
         }
      }
      return false;
   }

   public List<ItemProvider> getItemProviders() {
      return Collections.unmodifiableList(this.itemProviders);
   }

   public ItemProvider getCustomItemProvider(ItemStack itemStack) {
      for(ItemProvider provider : this.itemProviders) {
         this.refreshProviderStatus(provider);
         if (!provider.isReady()) {
            continue;
         }
         try {
            if (provider.isValidItem(itemStack)) {
               return provider;
            }
         } catch (RuntimeException | LinkageError exception) {
            this.main.debug("Item provider " + provider.getName() + " failed while identifying an item: " + exception.getClass().getSimpleName());
         }
      }
      return null;
   }

   public String describeMaterial(ItemStack itemStack) {
      if (itemStack == null) {
         return null;
      }

      for(ItemProvider provider : this.itemProviders) {
         this.refreshProviderStatus(provider);
         if (!provider.isReady()) {
            continue;
         }

         try {
            String material = provider.describeMaterial(itemStack);
            if (material != null && !material.trim().isEmpty()) {
               return material;
            }
         } catch (RuntimeException | LinkageError exception) {
            this.main.debug("Item provider " + provider.getName() + " failed while describing an item: " + exception.getClass().getSimpleName());
         }
      }

      return null;
   }

   /**
    * Checks whether a ready custom-item provider is available for a material directive.
    *
    * @param providerName provider display name, matched case-insensitively
    * @return {@code true} when the provider is registered and ready
    */
   public boolean hasProvider(String providerName) {
      if (providerName == null || providerName.trim().isEmpty()) {
         return false;
      }
      for(ItemProvider provider : this.itemProviders) {
         this.refreshProviderStatus(provider);
         if (provider != null && provider.isReady() && providerName.equalsIgnoreCase(provider.getName())) {
            return true;
         }
      }
      return false;
   }

   public void setup() {
      for(ItemProvider itemProvider : this.itemProviders) {
         this.refreshProviderStatus(itemProvider);
      }
   }

   /**
    * Completes activation when an external API reports that its data is ready.
    * A single controlled reload is needed when shops were already compiled
    * without items from that provider.
    *
    * @param provider provider whose external data finished loading
    */
   public void onProviderReady(ItemProvider provider) {
      if (provider == null) {
         return;
      }

      this.refreshProviderStatus(provider);
      if (!provider.isReady()
            || this.main.getConfigSnapshotVersion() <= 0L
            || !this.refreshedLateProviders.add(provider.getName())) {
         return;
      }

      ZaminShopPlugin.scheduler().runNextTick(task -> {
         if (this.main.isEnabled()) {
            this.main.information("Items", provider.getName() + " became ready; refreshing shop content");
            this.main.reloadPluginState(false);
         }
      });
   }

   private void registerHeadDatabaseProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_HEADDATABASE)) {
         return;
      }

      HeadDatabaseItemProvider provider = this.createProvider(Constants.PLUGIN_HEADDATABASE, HeadDatabaseItemProvider::new);
      if (provider == null) {
         return;
      }
      this.registerItemProvider(provider, false);
      pluginManager.registerEvents(provider, this.main);
   }

   private void registerBreweryProvider() {
      if (PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_BREWERYX)) {
         this.registerIfAvailable(Constants.PLUGIN_BREWERYX, BreweryItemProvider::new);
      }
   }

   private void registerExecutableBlocksProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_EXECUTABLEBLOCKS)
            || !PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_SCORE)) {
         return;
      }

      ExecutableBlocksItemProvider provider = this.createProvider(Constants.PLUGIN_EXECUTABLEBLOCKS, ExecutableBlocksItemProvider::new);
      if (provider == null) {
         return;
      }
      this.registerItemProvider(provider, false);
   }

   private void registerExecutableItemsProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_EXECUTABLEITEMS)
            || !PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_SCORE)) {
         return;
      }

      ExecutableItemsItemProvider provider = this.createProvider(Constants.PLUGIN_EXECUTABLEITEMS, ExecutableItemsItemProvider::new);
      if (provider == null) {
         return;
      }
      this.registerItemProvider(provider, false);
   }

   private void registerItemsAdderProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalledAndEnabled(Constants.PLUGIN_ITEMSADDER)) {
         return;
      }

      ItemsAdderItemProvider provider = this.createProvider(Constants.PLUGIN_ITEMSADDER, ItemsAdderItemProvider::new);
      if (provider == null) {
         return;
      }
      this.registerItemProvider(provider, false);
      if (provider instanceof Listener) {
         pluginManager.registerEvents((Listener)provider, this.main);
      }
   }

   private void registerIfInstalled(String pluginName, Supplier<? extends ItemProvider> providerFactory) {
      if (PluginUtils.isPluginInstalledAndEnabled(pluginName)) {
         this.registerIfAvailable(pluginName, providerFactory);
      }
   }

   private void registerIfAvailable(String pluginName, Supplier<? extends ItemProvider> providerFactory) {
      ItemProvider provider = this.createProvider(pluginName, providerFactory);
      if (provider != null) {
         this.registerItemProvider(provider, false);
      }
   }

   private <T extends ItemProvider> T createProvider(String pluginName, Supplier<T> providerFactory) {
      try {
         return providerFactory.get();
      } catch (RuntimeException | LinkageError exception) {
         String reason = exception.getMessage();
         String suffix = reason == null || reason.trim().isEmpty() ? "" : ": " + reason;
         this.main.warning("Could not hook into " + pluginName + ": item API initialization failed (" + exception.getClass().getSimpleName() + suffix + ").");
         return null;
      }
   }

   private void refreshProviderStatus(ItemProvider provider) {
      if (provider == null) {
         return;
      }

      if (!provider.isReady()) {
         provider.refresh();
      }
      String providerName = provider.getName();
      if (provider.isReady()) {
         this.pendingProviders.remove(providerName);
         if (this.announcedProviders.add(providerName)) {
            this.main.debug("Items | enabled provider " + providerName);
         }
      } else if (this.pendingProviders.add(providerName)) {
         this.main.debug("Items | " + providerName + " is installed but its API is not ready yet. ZaminShop will retry automatically.");
      }
   }

   private boolean containsProvider(String providerName) {
      for(ItemProvider provider : this.itemProviders) {
         if (provider != null && provider.getName().equalsIgnoreCase(providerName)) {
            return true;
         }
      }
      return false;
   }
}
