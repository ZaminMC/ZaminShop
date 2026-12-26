package net.zaminmc.zaminshop.config.settings;

public final class SafetySettings {
   private final boolean transactionSafetyEnabled;
   private final boolean transactionSafetyPerPlayerLock;
   private final long transactionSafetyLockTimeoutMs;
   private final boolean transactionSafetyDebugFailures;
   private final boolean transactionSafetyLowTpsEnabled;
   private final boolean guiSecurityLogSuspiciousClicks;
   private final boolean guiSecurityCloseOnInvalidSession;
   private final boolean guiSecurityStrictHolderValidation;
   private final boolean guiSecurityStrictInventoryReferenceValidation;
   private final boolean priceProtectionEnabled;
   private final boolean priceProtectionBlockUnsafeShopItems;

   public SafetySettings(
      boolean transactionSafetyEnabled,
      boolean transactionSafetyPerPlayerLock,
      long transactionSafetyLockTimeoutMs,
      boolean transactionSafetyDebugFailures,
      boolean transactionSafetyLowTpsEnabled,
      boolean guiSecurityLogSuspiciousClicks,
      boolean guiSecurityCloseOnInvalidSession,
      boolean guiSecurityStrictHolderValidation,
      boolean guiSecurityStrictInventoryReferenceValidation,
      boolean priceProtectionEnabled,
      boolean priceProtectionBlockUnsafeShopItems
   ) {
      this.transactionSafetyEnabled = transactionSafetyEnabled;
      this.transactionSafetyPerPlayerLock = transactionSafetyPerPlayerLock;
      this.transactionSafetyLockTimeoutMs = transactionSafetyLockTimeoutMs;
      this.transactionSafetyDebugFailures = transactionSafetyDebugFailures;
      this.transactionSafetyLowTpsEnabled = transactionSafetyLowTpsEnabled;
      this.guiSecurityLogSuspiciousClicks = guiSecurityLogSuspiciousClicks;
      this.guiSecurityCloseOnInvalidSession = guiSecurityCloseOnInvalidSession;
      this.guiSecurityStrictHolderValidation = guiSecurityStrictHolderValidation;
      this.guiSecurityStrictInventoryReferenceValidation = guiSecurityStrictInventoryReferenceValidation;
      this.priceProtectionEnabled = priceProtectionEnabled;
      this.priceProtectionBlockUnsafeShopItems = priceProtectionBlockUnsafeShopItems;
   }

   public boolean isTransactionSafetyEnabled() {
      return this.transactionSafetyEnabled;
   }

   public boolean isTransactionSafetyPerPlayerLock() {
      return this.transactionSafetyPerPlayerLock;
   }

   public long getTransactionSafetyLockTimeoutMs() {
      return this.transactionSafetyLockTimeoutMs;
   }

   public boolean isTransactionSafetyDebugFailures() {
      return this.transactionSafetyDebugFailures;
   }

   public boolean isTransactionSafetyLowTpsEnabled() {
      return this.transactionSafetyLowTpsEnabled;
   }

   public boolean isGuiSecurityLogSuspiciousClicks() {
      return this.guiSecurityLogSuspiciousClicks;
   }

   public boolean isGuiSecurityCloseOnInvalidSession() {
      return this.guiSecurityCloseOnInvalidSession;
   }

   public boolean isGuiSecurityStrictHolderValidation() {
      return this.guiSecurityStrictHolderValidation;
   }

   public boolean isGuiSecurityStrictInventoryReferenceValidation() {
      return this.guiSecurityStrictInventoryReferenceValidation;
   }

   public boolean isPriceProtectionEnabled() {
      return this.priceProtectionEnabled;
   }

   public boolean isPriceProtectionBlockUnsafeShopItems() {
      return this.priceProtectionBlockUnsafeShopItems;
   }
}
