package net.zaminmc.zaminshop.service.notification;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import net.zaminmc.zaminshop.config.Settings;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {
   private final boolean originalEnabled = Settings.notificationThrottleEnabled;
   private final long originalCooldown = Settings.notificationThrottleDefaultCooldownMillis;

   @AfterEach
   void restoreSettings() {
      Settings.notificationThrottleEnabled = this.originalEnabled;
      Settings.notificationThrottleDefaultCooldownMillis = this.originalCooldown;
   }

   @Test
   void routineMessagesAreSuppressedWithinTheirWindow() {
      AtomicLong clock = new AtomicLong(1000L);
      NotificationService service = new NotificationService(new NotificationLimiter(clock::get));
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      Settings.notificationThrottleEnabled = true;
      Settings.notificationThrottleDefaultCooldownMillis = 2500L;

      assertTrue(service.send(player, NotificationKey.ITEM_CANNOT_SELL, "Cannot sell"));
      assertFalse(service.send(player, NotificationKey.ITEM_CANNOT_SELL, "Cannot sell"));
      verify(player, times(1)).sendMessage("Cannot sell");

      clock.set(3500L);
      assertTrue(service.send(player, NotificationKey.ITEM_CANNOT_SELL, "Cannot sell"));
      verify(player, times(2)).sendMessage("Cannot sell");
   }

   @Test
   void criticalMessagesAlwaysBypassTheLimiter() {
      NotificationService service = new NotificationService();
      Player player = mock(Player.class);

      service.sendCritical(player, "Rollback failed");
      service.sendCritical(player, "Rollback failed");

      verify(player, times(2)).sendMessage("Rollback failed");
   }

   @Test
   void disablingThrottlingDeliversEveryRoutineMessage() {
      NotificationService service = new NotificationService();
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      Settings.notificationThrottleEnabled = false;

      assertTrue(service.send(player, NotificationKey.NO_PERMISSION, "Denied"));
      assertTrue(service.send(player, NotificationKey.NO_PERMISSION, "Denied"));

      verify(player, times(2)).sendMessage("Denied");
   }
}
