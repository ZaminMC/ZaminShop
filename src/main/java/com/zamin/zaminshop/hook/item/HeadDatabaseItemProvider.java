package com.zamin.zaminshop.hook.item;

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
      this.waitForDatabaseLoad();
      this.headDatabaseApi = createApi();
   }

   private void waitForDatabaseLoad() {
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

   @EventHandler
   public void onDatabaseLoad(DatabaseLoadEvent event) {
      this.ready = true;
   }
}


