package net.zaminmc.zaminshop.service.transaction;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.config.settings.SettingsSnapshot;
import org.bukkit.entity.Player;

/**
 * Prevents overlapping transactions for the same player.
 *
 * <p>The lock is deliberately independent from Bukkit scheduling. Transactions
 * may be initiated by different menu and command paths, so acquisition must be
 * atomic even when two requests arrive close together.</p>
 */
public class TransactionLockService {
   private final Map<UUID, TransactionLock> activeLocks = new ConcurrentHashMap<>();

   /**
    * Attempts to acquire the player's transaction lock.
    *
    * @param player player starting the transaction
    * @param transactionId unique transaction identifier
    * @return {@code true} when the caller owns the lock
    */
   public boolean tryLock(Player player, String transactionId) {
      SettingsSnapshot snapshot = Settings.getSnapshot();
      boolean safetyEnabled = snapshot == null ? Settings.transactionSafetyEnabled : snapshot.getSafetySettings().isTransactionSafetyEnabled();
      boolean perPlayerLock = snapshot == null ? Settings.transactionSafetyPerPlayerLock : snapshot.getSafetySettings().isTransactionSafetyPerPlayerLock();
      long lockTimeoutMs = snapshot == null ? Settings.transactionSafetyLockTimeoutMs : snapshot.getSafetySettings().getTransactionSafetyLockTimeoutMs();
      if (!safetyEnabled || !perPlayerLock) {
         return true;
      }

      UUID playerId = player.getUniqueId();
      while(true) {
         long now = System.currentTimeMillis();
         TransactionLock existingLock = this.activeLocks.get(playerId);
         if (existingLock != null) {
            if (now - existingLock.createdAt <= lockTimeoutMs) {
               return false;
            }

            // Only remove the stale entry we inspected; another caller may have
            // replaced it while this thread was checking its age.
            if (!this.activeLocks.remove(playerId, existingLock)) {
               continue;
            }
         }

         TransactionLock newLock = new TransactionLock(transactionId, now);
         if (this.activeLocks.putIfAbsent(playerId, newLock) == null) {
            return true;
         }
      }
   }

   /**
    * Releases a lock only when it is still owned by the supplied transaction.
    *
    * @param player locked player
    * @param transactionId transaction that acquired the lock
    */
   public void unlock(Player player, String transactionId) {
      SettingsSnapshot snapshot = Settings.getSnapshot();
      boolean safetyEnabled = snapshot == null ? Settings.transactionSafetyEnabled : snapshot.getSafetySettings().isTransactionSafetyEnabled();
      boolean perPlayerLock = snapshot == null ? Settings.transactionSafetyPerPlayerLock : snapshot.getSafetySettings().isTransactionSafetyPerPlayerLock();
      if (player != null && safetyEnabled && perPlayerLock) {
         UUID playerId = player.getUniqueId();
         TransactionLock existingLock = this.activeLocks.get(playerId);
         if (existingLock != null && existingLock.transactionId.equals(transactionId)) {
            this.activeLocks.remove(playerId, existingLock);
         }
      }
   }

   /**
    * Force-releases any transaction lock held for a player.
    *
    * @param player player whose lock should be cleared
    */
   public void unlock(Player player) {
      if (player != null) {
         this.activeLocks.remove(player.getUniqueId());
      }
   }

   /**
    * Clears all locks during plugin shutdown.
    */
   public void clear() {
      this.activeLocks.clear();
   }

   /**
    * Returns the number of active player locks.
    *
    * @return current active lock count
    */
   public int getActiveLockCount() {
      return this.activeLocks.size();
   }

   private static class TransactionLock {
      private final String transactionId;
      private final long createdAt;

      private TransactionLock(String transactionId, long createdAt) {
         this.transactionId = transactionId;
         this.createdAt = createdAt;
      }
   }
}
