package net.zaminmc.zaminshop.service.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.config.Settings;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionLockServiceTest {
   private TransactionLockService lockService;
   private Player player;

   @BeforeEach
   void setUp() {
      Settings.transactionSafetyEnabled = true;
      Settings.transactionSafetyPerPlayerLock = true;
      Settings.transactionSafetyLockTimeoutMs = 5000L;
      this.lockService = new TransactionLockService();
      this.player = mock(Player.class);
      when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
   }

   @Test
   void rejectsSecondLockUntilOwnerReleasesIt() {
      assertTrue(this.lockService.tryLock(this.player, "first"));
      assertFalse(this.lockService.tryLock(this.player, "second"));

      this.lockService.unlock(this.player, "wrong-owner");
      assertFalse(this.lockService.tryLock(this.player, "second"));

      this.lockService.unlock(this.player, "first");
      assertTrue(this.lockService.tryLock(this.player, "second"));
   }

   @Test
   void replacesExpiredLock() throws InterruptedException {
      Settings.transactionSafetyLockTimeoutMs = 1L;
      assertTrue(this.lockService.tryLock(this.player, "first"));

      Thread.sleep(5L);

      assertTrue(this.lockService.tryLock(this.player, "second"));
      assertEquals(1, this.lockService.getActiveLockCount());
   }

   @Test
   void concurrentCallersCannotBothAcquireTheSamePlayerLock() throws InterruptedException {
      int contenders = 8;
      CountDownLatch ready = new CountDownLatch(contenders);
      CountDownLatch start = new CountDownLatch(1);
      CountDownLatch finished = new CountDownLatch(contenders);
      AtomicInteger acquired = new AtomicInteger();

      for(int index = 0; index < contenders; ++index) {
         final String transactionId = "transaction-" + index;
         Thread thread = new Thread(() -> {
            ready.countDown();
            try {
               start.await();
               if (this.lockService.tryLock(this.player, transactionId)) {
                  acquired.incrementAndGet();
               }
            } catch (InterruptedException exception) {
               Thread.currentThread().interrupt();
            } finally {
               finished.countDown();
            }
         });
         thread.start();
      }

      ready.await();
      start.countDown();
      finished.await();

      assertEquals(1, acquired.get());
      assertEquals(1, this.lockService.getActiveLockCount());
   }

   @Test
   void disabledSafetyOrPerPlayerLockAlwaysGrants() {
      Settings.transactionSafetyEnabled = false;
      assertTrue(this.lockService.tryLock(this.player, "first"));
      assertTrue(this.lockService.tryLock(this.player, "second"), "safety disabled: no locking at all");
      assertEquals(0, this.lockService.getActiveLockCount());

      Settings.transactionSafetyEnabled = true;
      Settings.transactionSafetyPerPlayerLock = false;
      assertTrue(this.lockService.tryLock(this.player, "first"));
      assertTrue(this.lockService.tryLock(this.player, "second"), "per-player lock disabled: no locking at all");
      assertEquals(0, this.lockService.getActiveLockCount());
   }

   @Test
   void forceUnlockReleasesTheLockOfThePlayer() {
      assertTrue(this.lockService.tryLock(this.player, "owned"));

      this.lockService.unlock(this.player);

      assertEquals(0, this.lockService.getActiveLockCount());
      assertTrue(this.lockService.tryLock(this.player, "next"));
   }

   @Test
   void clearReleasesEveryLockDuringShutdown() {
      Player other = mock(Player.class);
      when(other.getUniqueId()).thenReturn(UUID.randomUUID());
      assertTrue(this.lockService.tryLock(this.player, "one"));
      assertTrue(this.lockService.tryLock(other, "two"));

      this.lockService.clear();

      assertEquals(0, this.lockService.getActiveLockCount());
   }

   @Test
   void unlockWithForeignPlayerDataIsANoOp() {
      assertTrue(this.lockService.tryLock(this.player, "owned"));

      this.lockService.unlock((Player) null);

      assertEquals(1, this.lockService.getActiveLockCount());
   }
}
