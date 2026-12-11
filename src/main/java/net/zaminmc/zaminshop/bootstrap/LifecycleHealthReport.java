package net.zaminmc.zaminshop.bootstrap;

/**
 * Immutable health summary produced by lifecycle validation.
 */
public final class LifecycleHealthReport {
   private final int validationErrors;
   private final int validationWarnings;
   private final int criticalFindings;
   private final int overwatcherWarnings;

   public LifecycleHealthReport(int validationErrors, int validationWarnings, int criticalFindings, int overwatcherWarnings) {
      this.validationErrors = validationErrors;
      this.validationWarnings = validationWarnings;
      this.criticalFindings = criticalFindings;
      this.overwatcherWarnings = overwatcherWarnings;
   }

   public int getValidationErrors() {
      return this.validationErrors;
   }

   public int getValidationWarnings() {
      return this.validationWarnings;
   }

   public int getCriticalFindings() {
      return this.criticalFindings;
   }

   public int getOverwatcherWarnings() {
      return this.overwatcherWarnings;
   }

   public boolean isHealthy() {
      return this.validationErrors == 0 && this.criticalFindings == 0;
   }
}
