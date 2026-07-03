package com.zamin.zaminshop.bootstrap.lifecycle;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.feature.shop.ShopReloadService;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.List;
import java.util.logging.Level;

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
         RuntimePreparationException preparationException = RuntimePreparationException.find(exception);
         boolean restored = this.restorePreviousRuntime(previousRuntime, hadStartupFailed, startupPhase, exception);
         this.plugin.finishLifecycleReload();
         String failureMessage = restored
            ? "Reload failed while loading new shop data. The previous runtime snapshot remains active."
            : "Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.";
         ShopLoadReport failureReport = preparationException == null ? null : preparationException.getShopLoadReport();
         if (failureReport == null && preparationException == null && previousRuntime != null && previousRuntime.getShopRuntime() != null) {
            failureReport = previousRuntime.getShopRuntime().getReport();
         }
         return ReloadResult.failure(scope, failureMessage, exception, failureReport);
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
      if (previousRuntime == null || !previousRuntime.hasRestorableShopRuntime()) {
         this.plugin.markStartupFailed(true);
         this.plugin.severe("Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.");
         this.logPreparationFailure(exception);
         return false;
      }

      try {
         this.plugin.restoreRuntimeState(previousRuntime, hadStartupFailed);
         if (startupPhase) {
            this.plugin.warning("Startup shop load failed. The previous runtime snapshot remains active.");
         } else {
            this.plugin.warning(Lang.WARN_RELOAD_RUNTIME_RESTORED.toString());
         }
         this.plugin.severe("Reload failed while loading new shop data. The previous runtime snapshot remains active.");
         this.logPreparationFailure(exception);
         return true;
      } catch (Exception restoreFailure) {
         this.plugin.getLogger().log(Level.SEVERE, "Failed to restore previous runtime snapshot", restoreFailure);
         this.plugin.markStartupFailed(true);
         this.plugin.severe("Startup failed while loading shop data. ZaminShop will remain unavailable until the error is fixed and the plugin is reloaded.");
         this.logPreparationFailure(exception);
         return false;
      }
   }

   private void logPreparationFailure(Exception exception) {
      RuntimePreparationException preparationException = RuntimePreparationException.find(exception);
      if (preparationException != null) {
         this.plugin.severe(preparationException.getMessage());
         List<String> details = preparationException.getDetails();
         for(String detail : details) {
            this.plugin.severe(" - " + detail);
         }

         Throwable cause = preparationException.getCause();
         if (cause != null) {
            this.plugin.getLogger().log(Level.SEVERE, "Root cause while preparing runtime", cause);
         }
         return;
      }

      this.plugin.getLogger().log(Level.SEVERE, "Unhandled startup exception", exception);
   }
}
