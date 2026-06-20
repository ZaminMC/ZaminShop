package com.zamin.zaminshop.bootstrap.task;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.util.Constants;

public class LoadShopsTask implements Runnable {
   private final ZaminShopPlugin main;
   private int retries;
   private boolean completed;

   public LoadShopsTask(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.retries = 0;
      this.completed = false;
   }

   @Override
   public void run() {
      if (this.completed || !this.main.isEnabled()) {
         return;
      }

      if (this.main.getItemManager().areAllProvidersReady()) {
         this.completed = true;
         this.main.loadAfterServerLoaded();
         return;
      }

      this.retries++;
      if (this.retries >= Constants.SHOPS_LOAD_TIMEOUT_SECONDS) {
         // Timeout fallback must only promote startup once even if the scheduler
         // delivers another tick before cancellation completes.
         this.completed = true;
         this.main.loadAfterServerLoaded();
      }
   }
}


