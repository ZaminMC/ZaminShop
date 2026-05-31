package com.zamin.zaminshop.service.transaction;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.zamin.zaminshop.config.Settings;
import org.bukkit.entity.Player;

public class TransactionLockService {
   private final Map<UUID, TransactionLock> activeLocks = new ConcurrentHashMap<>();

   public boolean tryLock(Player player, String transactionId) {
      if (!Settings.transactionSafetyEnabled || !Settings.transactionSafetyPerPlayerLock) {
         return true;
      } else {
         UUID playerId = player.getUniqueId();
         long now = System.currentTimeMillis();
         TransactionLock existingLock = (TransactionLock)this.activeLocks.get(playerId);
         if (existingLock != null && now - existingLock.createdAt > Settings.transactionSafetyLockTimeoutMs) {
            this.activeLocks.remove(playerId, existingLock);
            existingLock = null;
         }

         if (existingLock != null) {
            return false;
         } else {
            this.activeLocks.put(playerId, new TransactionLock(transactionId, now));
            return true;
         }
      }
   }

   public void unlock(Player player, String transactionId) {
      if (player != null && Settings.transactionSafetyEnabled && Settings.transactionSafetyPerPlayerLock) {
         UUID playerId = player.getUniqueId();
         TransactionLock existingLock = (TransactionLock)this.activeLocks.get(playerId);
         if (existingLock != null && existingLock.transactionId.equals(transactionId)) {
            this.activeLocks.remove(playerId, existingLock);
         }
      }
   }

   public void unlock(Player player) {
      if (player != null) {
         this.activeLocks.remove(player.getUniqueId());
      }
   }

   public void clear() {
      this.activeLocks.clear();
   }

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
