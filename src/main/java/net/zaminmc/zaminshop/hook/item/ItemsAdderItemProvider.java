package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.EventExecutor;

public class ItemsAdderItemProvider extends ItemProvider implements Listener {
   private final ItemsAdderReflectionAdapter adapter;
   private boolean loadListenerRegistered;

   public ItemsAdderItemProvider() {
      this(new ItemsAdderReflectionAdapter());
   }

   ItemsAdderItemProvider(ItemsAdderReflectionAdapter adapter) {
      super("ItemsAdder");
      this.adapter = adapter;
      if (!adapter.isAvailable()) {
         throw new IllegalStateException(adapter.getFailureReason());
      }
      this.ready = false;
   }

   @Override
   public boolean isValidItem(ItemStack itemStack) {
      return this.adapter.isCustomItem(itemStack);
   }

   @Override
   public ItemStack loadItem(ConfigurationSection section) {
      return this.adapter.loadItem(section == null ? null : section.getString("itemsAdder"));
   }

   @Override
   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      String firstId = this.adapter.resolveId(firstItem);
      String secondId = this.adapter.resolveId(secondItem);
      return firstId == null || secondId == null || firstId.equals(secondId);
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      String itemId = this.adapter.resolveId(itemStack);
      return itemId == null || itemId.trim().isEmpty() ? null : "itemsadder-" + itemId;
   }

   @Override
   public void refresh() {
      this.registerLoadListener();
      if (!this.ready && this.adapter.isRegistryReady()) {
         this.markReady();
      }
   }

   private void registerLoadListener() {
      if (this.loadListenerRegistered) {
         return;
      }

      final Class<? extends Event> eventClass = this.adapter.getLoadEventClass();
      final ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (eventClass == null || plugin == null || !plugin.isEnabled()) {
         return;
      }

      try {
         Bukkit.getPluginManager().registerEvent(eventClass, this, EventPriority.MONITOR, new EventExecutor() {
            @Override
            public void execute(Listener listener, Event event) {
               ((ItemsAdderItemProvider)listener).markReady();
            }
         }, plugin, true);
         this.loadListenerRegistered = true;
      } catch (RuntimeException | LinkageError ignored) {
      }
   }

   private void markReady() {
      if (this.ready) {
         return;
      }

      this.ready = true;
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getItemManager() != null) {
         plugin.getItemManager().onProviderReady(this);
      }
   }
}
