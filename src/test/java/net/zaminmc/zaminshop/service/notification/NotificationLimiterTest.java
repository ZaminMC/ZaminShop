package net.zaminmc.zaminshop.service.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class NotificationLimiterTest {

   @Test
   void limitsOnlyTheSamePlayerAndMessageType() {
      AtomicLong clock = new AtomicLong(1000L);
      NotificationLimiter limiter = new NotificationLimiter(clock::get);
      UUID firstPlayer = UUID.randomUUID();
      UUID secondPlayer = UUID.randomUUID();

      assertTrue(limiter.tryAcquire(firstPlayer, NotificationKey.ITEM_CANNOT_SELL, 2500L));
      assertFalse(limiter.tryAcquire(firstPlayer, NotificationKey.ITEM_CANNOT_SELL, 2500L));
      assertTrue(limiter.tryAcquire(firstPlayer, NotificationKey.ITEM_CANNOT_BUY, 2500L));
      assertTrue(limiter.tryAcquire(secondPlayer, NotificationKey.ITEM_CANNOT_SELL, 2500L));

      clock.set(3500L);
      assertTrue(limiter.tryAcquire(firstPlayer, NotificationKey.ITEM_CANNOT_SELL, 2500L));
   }

   @Test
   void clearRemovesPlayerState() {
      NotificationLimiter limiter = new NotificationLimiter(() -> 1000L);
      UUID playerId = UUID.randomUUID();

      assertTrue(limiter.tryAcquire(playerId, NotificationKey.NO_PERMISSION, 2500L));
      assertEquals(1, limiter.trackedPlayerCount());

      limiter.clear(playerId);

      assertEquals(0, limiter.trackedPlayerCount());
      assertTrue(limiter.tryAcquire(playerId, NotificationKey.NO_PERMISSION, 2500L));
   }

   @Test
   void onlyOneConcurrentAttemptAcquiresTheWindow() throws Exception {
      NotificationLimiter limiter = new NotificationLimiter(() -> 1000L);
      UUID playerId = UUID.randomUUID();
      ExecutorService executor = Executors.newFixedThreadPool(8);
      CountDownLatch ready = new CountDownLatch(8);
      CountDownLatch start = new CountDownLatch(1);
      AtomicInteger acquired = new AtomicInteger();

      try {
         for(int index = 0; index < 8; index++) {
            executor.submit(() -> {
               ready.countDown();
               start.await();
               if (limiter.tryAcquire(playerId, NotificationKey.INVALID_COMMAND, 2500L)) {
                  acquired.incrementAndGet();
               }
               return null;
            });
         }

         assertTrue(ready.await(5L, TimeUnit.SECONDS));
         start.countDown();
         executor.shutdown();
         assertTrue(executor.awaitTermination(5L, TimeUnit.SECONDS));
         assertEquals(1, acquired.get());
      } finally {
         executor.shutdownNow();
      }
   }

   @Test
   void zeroCooldownDoesNotRetainPlayerState() {
      NotificationLimiter limiter = new NotificationLimiter(() -> 1000L);
      UUID playerId = UUID.randomUUID();

      assertTrue(limiter.tryAcquire(playerId, NotificationKey.INVENTORY_FULL, 0L));
      assertTrue(limiter.tryAcquire(playerId, NotificationKey.INVENTORY_FULL, 0L));
      assertEquals(0, limiter.trackedPlayerCount());
   }
}
