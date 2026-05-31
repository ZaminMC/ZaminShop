package com.zamin.zaminshop.service.item;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.hook.item.BreweryItemProvider;
import com.zamin.zaminshop.hook.item.CrackShotItemProvider;
import com.zamin.zaminshop.hook.item.CraftEngineItemProvider;
import com.zamin.zaminshop.hook.item.CustomItemsItemProvider;
import com.zamin.zaminshop.hook.item.ExecutableBlocksItemProvider;
import com.zamin.zaminshop.hook.item.ExecutableItemsItemProvider;
import com.zamin.zaminshop.hook.item.HeadDatabaseItemProvider;
import com.zamin.zaminshop.hook.item.ItemProvider;
import com.zamin.zaminshop.hook.item.ItemsAdderItemProvider;
import com.zamin.zaminshop.hook.item.MMOItemsItemProvider;
import com.zamin.zaminshop.hook.item.MythicMobsItemsItemProvider;
import com.zamin.zaminshop.hook.item.NexoItemProvider;
import com.zamin.zaminshop.hook.item.OraxenItemProvider;
import com.zamin.zaminshop.hook.item.QualityArmoryItemProvider;
import com.zamin.zaminshop.hook.item.SlimefunItemProvider;
import com.zamin.zaminshop.hook.item.WeaponMechanicsItemProvider;
import com.zamin.zaminshop.util.Constants;
import com.zamin.zaminshop.util.PluginUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;

public class ItemManager {
   private final ZaminShopPlugin main;
   private final List<ItemProvider> itemProviders;

   public ItemManager(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.itemProviders = new ArrayList<ItemProvider>();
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
      this.itemProviders.add(itemProvider);
      if (logRegistration) {
         this.main.info("Registered item provider '" + itemProvider.getName() + "'.");
      }
   }

   public boolean areAllProvidersReady() {
      Iterator<ItemProvider> iterator = this.itemProviders.iterator();
      while(iterator.hasNext()) {
         if (iterator.next() == null) {
            this.main.warning("Removing NULL item provider!");
            iterator.remove();
         }
      }

      return this.itemProviders.stream().allMatch(ItemProvider::isReady);
   }

   public ItemStack loadItem(ConfigurationSection section) {
      for(ItemProvider itemProvider : this.itemProviders) {
         ItemStack itemStack = itemProvider.loadItem(section);
         if (itemStack != null) {
            return itemStack;
         }
      }
      return null;
   }

   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      return this.itemProviders.stream().anyMatch(provider -> provider.compare(firstItem, secondItem));
   }

   public List<ItemProvider> getItemProviders() {
      return Collections.unmodifiableList(this.itemProviders);
   }

   public ItemProvider getCustomItemProvider(ItemStack itemStack) {
      return this.itemProviders.stream().filter(provider -> provider.isValidItem(itemStack)).findFirst().orElse(null);
   }

   public void setup() {
      ListIterator<ItemProvider> iterator = this.itemProviders.listIterator();
      while(iterator.hasNext()) {
         ItemProvider itemProvider = iterator.next();
         if (itemProvider.isReady()) {
            this.main.info("Enabled item provider for " + itemProvider.getName() + ".");
         } else {
            iterator.remove();
            this.main.info("Failed to load item provider for " + itemProvider.getName() + " within the allowed time.");
         }
      }
   }

   private void registerHeadDatabaseProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalled(Constants.PLUGIN_HEADDATABASE)) {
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
      if (PluginUtils.isPluginInstalled(Constants.PLUGIN_BREWERY) || PluginUtils.isPluginInstalled(Constants.PLUGIN_BREWERYX)) {
         this.registerIfAvailable(Constants.PLUGIN_BREWERY, BreweryItemProvider::new);
      }
   }

   private void registerExecutableBlocksProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalled(Constants.PLUGIN_EXECUTABLEBLOCKS) || !PluginUtils.isPluginInstalled(Constants.PLUGIN_SCORE)) {
         return;
      }

      ExecutableBlocksItemProvider provider = this.createProvider(Constants.PLUGIN_EXECUTABLEBLOCKS, ExecutableBlocksItemProvider::new);
      if (provider == null) {
         return;
      }
      this.registerItemProvider(provider, false);
   }

   private void registerExecutableItemsProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalled(Constants.PLUGIN_EXECUTABLEITEMS) || !PluginUtils.isPluginInstalled(Constants.PLUGIN_SCORE)) {
         return;
      }

      ExecutableItemsItemProvider provider = this.createProvider(Constants.PLUGIN_EXECUTABLEITEMS, ExecutableItemsItemProvider::new);
      if (provider == null) {
         return;
      }
      this.registerItemProvider(provider, false);
   }

   private void registerItemsAdderProvider(PluginManager pluginManager) {
      if (!PluginUtils.isPluginInstalled(Constants.PLUGIN_ITEMSADDER)) {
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
      if (PluginUtils.isPluginInstalled(pluginName)) {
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
         this.main.warning("Skipping item provider for " + pluginName + " because its API is not available: " + exception.getClass().getSimpleName());
         return null;
      }
   }
}
