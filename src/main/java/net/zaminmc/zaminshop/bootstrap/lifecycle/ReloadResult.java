package net.zaminmc.zaminshop.bootstrap.lifecycle;

import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;

public final class ReloadResult {
   private final ReloadScope scope;
   private final boolean success;
   private final boolean runtimeActivated;
   private final boolean menuGenerationBumped;
   private final String failureMessage;
   private final Throwable failure;
   private final ShopLoadReport shopLoadReport;

   private ReloadResult(ReloadScope scope, boolean success, boolean runtimeActivated, boolean menuGenerationBumped, String failureMessage, Throwable failure, ShopLoadReport shopLoadReport) {
      this.scope = scope;
      this.success = success;
      this.runtimeActivated = runtimeActivated;
      this.menuGenerationBumped = menuGenerationBumped;
      this.failureMessage = failureMessage == null ? "" : failureMessage;
      this.failure = failure;
      this.shopLoadReport = shopLoadReport;
   }

   public static ReloadResult success(ReloadScope scope, boolean menuGenerationBumped, ShopLoadReport shopLoadReport) {
      return new ReloadResult(scope, true, true, menuGenerationBumped, "", null, shopLoadReport);
   }

   public static ReloadResult failure(ReloadScope scope, String failureMessage, Throwable failure, ShopLoadReport shopLoadReport) {
      return new ReloadResult(scope, false, false, false, failureMessage, failure, shopLoadReport);
   }

   public ReloadScope getScope() {
      return this.scope;
   }

   public boolean isSuccess() {
      return this.success;
   }

   public boolean isRuntimeActivated() {
      return this.runtimeActivated;
   }

   public boolean isMenuGenerationBumped() {
      return this.menuGenerationBumped;
   }

   public String getFailureMessage() {
      return this.failureMessage;
   }

   public Throwable getFailure() {
      return this.failure;
   }

   public ShopLoadReport getShopLoadReport() {
      return this.shopLoadReport;
   }
}
