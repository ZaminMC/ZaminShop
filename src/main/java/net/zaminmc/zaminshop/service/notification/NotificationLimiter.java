package net.zaminmc.zaminshop.service.notification;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;

/**
 * Tracks notification cooldowns independently for each player and message type.
 *
 * <p>The limiter does not schedule cleanup work. Player entries are removed on
 * quit, while the remaining state is discarded when the plugin shuts down.</p>
 */
public final class NotificationLimiter {
   private final ConcurrentMap<UUID, ConcurrentMap<NotificationKey, Long>> nextAllowedByPlayer = new ConcurrentHashMap<UUID, ConcurrentMap<NotificationKey, Long>>();
   private final LongSupplier clock;

   /**
    * Creates a limiter backed by the system clock.
    */
   public NotificationLimiter() {
      this(System::currentTimeMillis);
   }

   NotificationLimiter(LongSupplier clock) {
      if (clock == null) {
         throw new IllegalArgumentException("clock cannot be null");
      }

      this.clock = clock;
   }

   /**
    * Attempts to reserve the next delivery window for a notification.
    *
    * @param playerId player receiving the notification
    * @param key semantic notification type
    * @param cooldownMillis cooldown duration in milliseconds
    * @return {@code true} when the notification may be delivered
    */
   public boolean tryAcquire(UUID playerId, NotificationKey key, long cooldownMillis) {
      if (playerId == null || key == null) {
         return false;
      }

      if (cooldownMillis <= 0L) {
         return true;
      }

      final long now = this.clock.getAsLong();
      final long nextAllowed = now > Long.MAX_VALUE - cooldownMillis ? Long.MAX_VALUE : now + cooldownMillis;
      final AtomicBoolean acquired = new AtomicBoolean(false);
      ConcurrentMap<NotificationKey, Long> playerLimits = this.nextAllowedByPlayer.computeIfAbsent(
         playerId,
         ignored -> new ConcurrentHashMap<NotificationKey, Long>()
      );
      playerLimits.compute(key, (ignored, existing) -> {
         if (existing == null || now >= existing.longValue()) {
            acquired.set(true);
            return Long.valueOf(nextAllowed);
         }

         return existing;
      });
      return acquired.get();
   }

   /**
    * Removes all notification state for one player.
    *
    * @param playerId player whose state should be discarded
    */
   public void clear(UUID playerId) {
      if (playerId != null) {
         this.nextAllowedByPlayer.remove(playerId);
      }
   }

   /**
    * Discards all tracked cooldowns.
    */
   public void clearAll() {
      this.nextAllowedByPlayer.clear();
   }

   int trackedPlayerCount() {
      return this.nextAllowedByPlayer.size();
   }
}
