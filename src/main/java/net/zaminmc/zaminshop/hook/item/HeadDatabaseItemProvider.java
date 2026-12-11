package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import me.arcaniax.hdb.api.DatabaseLoadEvent;
import me.arcaniax.hdb.api.HeadDatabaseAPI;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

public class HeadDatabaseItemProvider extends ItemProvider implements Listener {
   private HeadDatabaseAPI headDatabaseApi;

   public HeadDatabaseItemProvider() {
      super("HeadDatabase");
      this.headDatabaseApi = createApi();
      this.ready = false;
   }

   private HeadDatabaseAPI createApi() {
      return new HeadDatabaseAPI();
   }

   public boolean isValidItem(ItemStack itemStack) {
      return itemStack != null && this.headDatabaseApi.getItemID(itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection itemConfig) {
      String headId = itemConfig.getString("headDatabase");
      return headId == null ? null : this.headDatabaseApi.getItemHead(headId);
   }

   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      if (!this.isValidItem(configuredItem) || !this.isValidItem(playerItem)) {
         return true;
      }

      return this.headDatabaseApi.getItemID(configuredItem).equals(this.headDatabaseApi.getItemID(playerItem));
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      String itemId = itemStack == null ? null : this.headDatabaseApi.getItemID(itemStack);
      return itemId == null || itemId.trim().isEmpty() ? null : "hdb-" + itemId;
   }

   @EventHandler
   public void onDatabaseLoad(DatabaseLoadEvent event) {
      this.ready = true;
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      if (plugin != null && plugin.getItemManager() != null) {
         plugin.getItemManager().onProviderReady(this);
      }
   }

   @Override
   public void refresh() {
      if (this.ready) {
         return;
      }
      try {
         // A non-null registry result also covers the case where the load event
         // completed before ZaminShop registered its listener.
         this.ready = this.headDatabaseApi.getRandomHead() != null;
      } catch (RuntimeException | LinkageError ignored) {
      }
   }
}

