package net.zaminmc.zaminshop.service.transaction;

import com.tcoded.folialib.impl.PlatformScheduler;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;

/**
 * Tracks a conservative rolling TPS estimate without depending on Paper-only APIs.
 *
 * <p>The monitor runs once per second on the platform scheduler. A delayed sample
 * lowers the estimate immediately, while recovery requires the configured higher
 * threshold. This hysteresis prevents transactions from rapidly toggling during
 * short load spikes.</p>
 */
public final class ServerLoadMonitor {
   private final PlatformScheduler scheduler;
   private WrappedTask samplingTask;
   private long previousSampleNanos;
   private volatile double recentTps = 20.0D;
   private volatile boolean transactionsPaused;

   public ServerLoadMonitor(ZaminShopPlugin plugin) {
      this(ZaminShopPlugin.scheduler());
   }

   ServerLoadMonitor(PlatformScheduler scheduler) {
      this.scheduler = scheduler;
   }

   /**
    * Starts or refreshes TPS sampling after configuration has loaded.
    */
   public synchronized void start() {
      this.stop();
      this.previousSampleNanos = System.nanoTime();
      this.recentTps = 20.0D;
      this.transactionsPaused = false;
      this.samplingTask = this.scheduler.runTimer((Runnable)this::sample, 20L, 20L);
   }

   /**
    * Stops the sampler and releases its scheduled task.
    */
   public synchronized void stop() {
      if (this.samplingTask != null) {
         this.scheduler.cancelTask(this.samplingTask);
         this.samplingTask = null;
      }
   }

   /**
    * Returns whether new transactions should be rejected due to sustained low TPS.
    *
    * @return {@code true} when the safeguard is enabled and the server is below
    *         the configured admission threshold
    */
   public boolean shouldPauseTransactions() {
      return Settings.transactionSafetyLowTpsEnabled && this.transactionsPaused;
   }

   /**
    * Returns the latest rolling TPS estimate for diagnostics and player messages.
    *
    * @return TPS clamped to the normal 0-20 range
    */
   public double getRecentTps() {
      return this.recentTps;
   }

   private void sample() {
      long now = System.nanoTime();
      long elapsed = now - this.previousSampleNanos;
      this.previousSampleNanos = now;
      this.recordElapsedNanos(elapsed);
   }

   void recordElapsedNanos(long elapsed) {
      if (elapsed <= 0L) {
         return;
      }

      double instantaneousTps = Math.min(20.0D, 20.0D * 1_000_000_000.0D / elapsed);
      double smoothing = Settings.transactionSafetyTpsSmoothingFactor;
      this.recentTps = clampTps(this.recentTps * (1.0D - smoothing) + instantaneousTps * smoothing);
      if (this.transactionsPaused) {
         if (this.recentTps >= Settings.transactionSafetyTpsRecoveryThreshold) {
            this.transactionsPaused = false;
         }
      } else if (this.recentTps < Settings.transactionSafetyMinimumTps) {
         this.transactionsPaused = true;
      }
   }

   private static double clampTps(double value) {
      if (!Double.isFinite(value)) {
         return 0.0D;
      }
      return Math.max(0.0D, Math.min(20.0D, value));
   }
}
