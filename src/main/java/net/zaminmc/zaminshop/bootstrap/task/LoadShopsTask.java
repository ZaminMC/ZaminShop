package net.zaminmc.zaminshop.bootstrap.task;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;

public class LoadShopsTask implements Runnable {
   private final ZaminShopPlugin main;

   public LoadShopsTask(ZaminShopPlugin plugin) {
      this.main = plugin;
   }

   @Override
   public void run() {
      if (!this.main.isEnabled()) {
         return;
      }

      // Optional databases can take tens of seconds to populate. They activate
      // through their load events and must not hold the entire shop system back.
      this.main.getItemManager().refreshProviderStatuses();
      this.main.loadAfterServerLoaded();
   }
}


