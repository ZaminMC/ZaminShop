package net.zaminmc.zaminshop.service.notification;

import java.util.UUID;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.util.ChatUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Central delivery service for player-facing notifications.
 *
 * <p>Routine notices use a semantic key and are throttled. Transaction
 * outcomes, rollback failures, confirmations, and other critical feedback use
 * {@link #sendCritical(CommandSender, String)} and are always delivered.</p>
 */
public final class NotificationService {
   private final NotificationLimiter limiter;

   /**
    * Creates a notification service with an in-memory limiter.
    */
   public NotificationService() {
      this(new NotificationLimiter());
   }

   NotificationService(NotificationLimiter limiter) {
      if (limiter == null) {
         throw new IllegalArgumentException("limiter cannot be null");
      }

      this.limiter = limiter;
   }

   /**
    * Sends a routine notice using the configured default cooldown.
    *
    * @param sender message recipient
    * @param key semantic message type
    * @param message rendered message text
    * @return {@code true} when the message was delivered
    */
   public boolean send(CommandSender sender, NotificationKey key, String message) {
      return this.send(sender, key, message, Settings.notificationThrottleDefaultCooldownMillis);
   }

   /**
    * Sends a routine notice with a caller-defined cooldown.
    *
    * @param sender message recipient
    * @param key semantic message type
    * @param message rendered message text
    * @param cooldownMillis cooldown duration in milliseconds
    * @return {@code true} when the message was delivered
    */
   public boolean send(CommandSender sender, NotificationKey key, String message, long cooldownMillis) {
      if (sender == null || key == null || message == null || message.isEmpty()) {
         return false;
      }

      if (!(sender instanceof Player)
            || !Settings.notificationThrottleEnabled
            || this.limiter.tryAcquire(((Player)sender).getUniqueId(), key, cooldownMillis)) {
         sender.sendMessage(this.formatMessage(message));
         return true;
      }

      return false;
   }

   /**
    * Sends important feedback without applying notification throttling.
    *
    * @param sender message recipient
    * @param message rendered message text
    */
   public void sendCritical(CommandSender sender, String message) {
      this.sendImmediate(sender, message);
   }

   /**
    * Sends a message immediately without reserving or checking a cooldown.
    *
    * @param sender message recipient
    * @param message rendered message text
    */
   public void sendImmediate(CommandSender sender, String message) {
      if (sender != null && message != null && !message.isEmpty()) {
         sender.sendMessage(this.formatMessage(message));
      }
   }

   private String formatMessage(String message) {
      if (message == null || message.isEmpty()) {
         return "";
      }

      if (Bukkit.getServer() == null) {
         return org.bukkit.ChatColor.translateAlternateColorCodes('&', message).replace("\\n", "\n");
      }

      return ChatUtils.fixColors(message);
   }

   /**
    * Removes all state associated with a player.
    *
    * @param playerId player whose cooldowns should be discarded
    */
   public void clear(UUID playerId) {
      this.limiter.clear(playerId);
   }

   /**
    * Discards every tracked notification cooldown.
    */
   public void clearAll() {
      this.limiter.clearAll();
   }
}
