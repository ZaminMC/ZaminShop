package com.zamin.zaminshop.bootstrap.lifecycle;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.feature.shop.ShopReloadService;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;

public final class ZaminShopLifecycle {
   private final ZaminShopPlugin plugin;

   public ZaminShopLifecycle(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public ReloadResult startup() {
      return this.reloadFull(true);
   }

   public ReloadResult reloadFull(boolean startupPhase) {
      ReloadScope scope = startupPhase ? ReloadScope.startup() : ReloadScope.full();
      if (!this.plugin.isEnabled()) {
         this.plugin.markStartupFailed(true);
         return ReloadResult.failure(scope, "Plugin is not enabled.", null, null);
      }

      this.plugin.beginLifecycleReload(startupPhase);
      RuntimeState previousRuntime = this.plugin.captureRuntimeState();
      boolean hadStartupFailed = this.plugin.hasStartupFailed();

      try {
         if (!this.plugin.prepareEconomyForReload()) {
            this.plugin.markStartupFailed(true);
            this.plugin.finishLifecycleReload();
            return ReloadResult.failure(scope, "Economy provider is not ready.", null, null);
         }

         RuntimeState preparedRuntime = this.plugin.prepareFullRuntime(previousRuntime);
         this.plugin.activatePreparedRuntime(preparedRuntime, startupPhase);
         this.plugin.markStartupFailed(false);
         this.plugin.finishLifecycleReload();
         return ReloadResult.success(scope, true, preparedRuntime.getShopRuntime() == null ? null : preparedRuntime.getShopRuntime().getReport());
      } catch (Exception exception) {
         boolean restored = this.restorePreviousRuntime(previousRuntime, hadStartupFailed, startupPhase, exception);
         this.plugin.finishLifecycleReload();
         String failureMessage = restored ? "Reload failed while loading new shop data. The previous runtime snapshot remains active." : "Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.";
         return ReloadResult.failure(scope, failureMessage, exception, previousRuntime == null || previousRuntime.getShopRuntime() == null ? null : previousRuntime.getShopRuntime().getReport());
      }
   }

   public ReloadResult reloadScoped(ReloadScope scope) {
      if (scope == null || scope.isFull()) {
         return this.reloadFull(scope != null && scope.isStartup());
      }

      try {
         ShopReloadService reloadService = this.plugin.getShopManager().getReloadService();
         if (scope.getKind() == ReloadScope.Kind.SHOP_PACK) {
            ShopReloadService.PreparedPackReload preparedReload = reloadService.prepareShopPackReload(scope.getShopPackId());
            if (preparedReload == null || preparedReload.getReport().hasErrors()) {
               return ReloadResult.failure(scope, Lang.MSG_RELOADFAILED.toString(), null, preparedReload == null ? null : preparedReload.getReport());
            }

            reloadService.activateShopPackReload(preparedReload);
            this.plugin.refreshAfterScopedReload();
            this.plugin.bumpMenuRuntimeGeneration();
            return ReloadResult.success(scope, true, preparedReload.getReport());
         }

         ShopReloadService.PreparedCategoryReload preparedReload = reloadService.prepareCategoryReload(scope.getShopPackId(), scope.getCategoryId());
         if (preparedReload == null || preparedReload.getReport().hasErrors() || preparedReload.getShop() == null) {
            return ReloadResult.failure(scope, Lang.MSG_RELOADFAILED.toString(), null, preparedReload == null ? null : preparedReload.getReport());
         }

         reloadService.activateCategoryReload(preparedReload);
         this.plugin.refreshAfterScopedReload();
         this.plugin.bumpMenuRuntimeGeneration();
         return ReloadResult.success(scope, true, preparedReload.getReport());
      } catch (Exception exception) {
         return ReloadResult.failure(scope, Lang.MSG_RELOADFAILED.toString(), exception, null);
      }
   }

   private boolean restorePreviousRuntime(RuntimeState previousRuntime, boolean hadStartupFailed, boolean startupPhase, Exception exception) {
      if (previousRuntime == null) {
         this.plugin.markStartupFailed(hadStartupFailed);
         this.plugin.severe("Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.");
         this.plugin.getLogger().log(java.util.logging.Level.SEVERE, "Unhandled startup exception", exception);
         return false;
      }

      try {
         this.plugin.restoreRuntimeState(previousRuntime, hadStartupFailed);
         this.plugin.warning(startupPhase ? Lang.WARN_RELOAD_RUNTIME_RESTORED.toString() : Lang.WARN_RELOAD_RUNTIME_RESTORED.toString());
         this.plugin.severe("Reload failed while loading new shop data. The previous runtime snapshot remains active.");
         this.plugin.getLogger().log(java.util.logging.Level.SEVERE, "Unhandled startup exception", exception);
         return true;
      } catch (Exception restoreFailure) {
         this.plugin.getLogger().log(java.util.logging.Level.SEVERE, "Failed to restore previous runtime snapshot", restoreFailure);
         this.plugin.markStartupFailed(true);
         this.plugin.severe("Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.");
         this.plugin.getLogger().log(java.util.logging.Level.SEVERE, "Unhandled startup exception", exception);
         return false;
      }
   }
}
