package com.zamin.zaminshop.bootstrap.task;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.util.Constants;

public class LoadShopsTask implements Runnable {
   private final ZaminShopPlugin main;
   private int retries;

   public LoadShopsTask(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.retries = 0;
   }

   @Override
   public void run() {
      if (!this.main.isEnabled()) {
         return;
      }

      if (this.main.getItemManager().areAllProvidersReady()) {
         this.main.loadAfterServerLoaded();
         return;
      }

      this.retries++;
      if (this.retries >= Constants.SHOPS_LOAD_TIMEOUT_SECONDS) {
         this.main.loadAfterServerLoaded();
      }
   }
}


