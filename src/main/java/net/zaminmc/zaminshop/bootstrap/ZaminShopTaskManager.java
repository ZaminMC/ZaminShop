package net.zaminmc.zaminshop.bootstrap;

import net.zaminmc.zaminshop.bootstrap.task.LoadShopsTask;
import com.tcoded.folialib.wrapper.task.WrappedTask;

final class ZaminShopTaskManager {
   private final ZaminShopPlugin plugin;
   private WrappedTask loadShopsTask;
   private WrappedTask pendingVaultRefreshTask;

   ZaminShopTaskManager(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void scheduleInitialShopsLoad() {
      this.loadShopsTask = ZaminShopPlugin.scheduler().runTimer(new LoadShopsTask(this.plugin), 1L, 20L);
   }

   void cancelShopsLoadTask() {
      if (this.loadShopsTask != null) {
         ZaminShopPlugin.scheduler().cancelTask(this.loadShopsTask);
         this.loadShopsTask = null;
      }
   }

   void refreshVaultEconomyProvider() {
      if (!this.plugin.isEnabled() || this.plugin.getEconomyManager() == null) {
         return;
      }

      this.plugin.getEconomyManager().refreshVaultProviderState();
      if (this.plugin.getEconomyManager().hasPendingVaultRegistration()) {
         this.schedulePendingVaultRefresh();
      } else {
         this.cancelPendingVaultRefresh();
      }
   }

   void schedulePendingVaultRefresh() {
      if (!this.plugin.isEnabled() || this.plugin.getEconomyManager() == null || !this.plugin.getEconomyManager().hasPendingVaultRegistration()) {
         this.cancelPendingVaultRefresh();
         return;
      }

      if (this.pendingVaultRefreshTask != null) {
         return;
      }

      final int[] attempts = new int[]{0};
      this.pendingVaultRefreshTask = ZaminShopPlugin.scheduler().runTimer(() -> {
         if (!this.plugin.isEnabled() || this.plugin.getEconomyManager() == null) {
            this.cancelPendingVaultRefresh();
            return;
         }

         this.plugin.getEconomyManager().refreshVaultProviderState();
         attempts[0]++;
         if (!this.plugin.getEconomyManager().hasPendingVaultRegistration() || attempts[0] >= 10) {
            this.cancelPendingVaultRefresh();
         }
      }, 20L, 20L);
   }

   void cancelPendingVaultRefresh() {
      if (this.pendingVaultRefreshTask != null) {
         ZaminShopPlugin.scheduler().cancelTask(this.pendingVaultRefreshTask);
         this.pendingVaultRefreshTask = null;
      }
   }

   int getPendingVaultRefreshTaskCount() {
      return this.pendingVaultRefreshTask == null ? 0 : 1;
   }
}
