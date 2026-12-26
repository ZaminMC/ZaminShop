package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.config.Settings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerLoadMonitorTest {
   private ServerLoadMonitor monitor;

   @BeforeEach
   void setUp() {
      Settings.transactionSafetyLowTpsEnabled = true;
      Settings.transactionSafetyMinimumTps = 17.0D;
      Settings.transactionSafetyTpsRecoveryThreshold = 18.5D;
      Settings.transactionSafetyTpsSmoothingFactor = 1.0D;
      this.monitor = new ServerLoadMonitor((com.tcoded.folialib.impl.PlatformScheduler)null);
   }

   @Test
   void pausesBelowThresholdAndUsesRecoveryHysteresis() {
      this.monitor.recordElapsedNanos(1_250_000_000L);
      assertTrue(this.monitor.shouldPauseTransactions());

      this.monitor.recordElapsedNanos(1_100_000_000L);
      assertTrue(this.monitor.shouldPauseTransactions());

      this.monitor.recordElapsedNanos(1_000_000_000L);
      assertFalse(this.monitor.shouldPauseTransactions());
   }

   @Test
   void disabledSafeguardNeverBlocksTransactions() {
      this.monitor.recordElapsedNanos(2_000_000_000L);
      Settings.transactionSafetyLowTpsEnabled = false;
      assertFalse(this.monitor.shouldPauseTransactions());
   }
}
