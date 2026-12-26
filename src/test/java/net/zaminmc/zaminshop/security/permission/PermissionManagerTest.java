package net.zaminmc.zaminshop.security.permission;

import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PermissionManagerTest {
   @Test
   void acceptsCanonicalPlayerWildcard() {
      CommandSender sender = mock(CommandSender.class);
      when(sender.hasPermission("zaminshop.player.*")).thenReturn(true);

      assertTrue(PermissionManager.hasPermission(sender, "zaminshop.player.sell-gui"));
      assertTrue(PermissionManager.hasPermission(sender, "zaminshop.player.shops.survival"));
   }

   @Test
   void doesNotAcceptRemovedPermissionAliases() {
      CommandSender sender = mock(CommandSender.class);
      when(sender.hasPermission("zaminshop.sellgui")).thenReturn(true);

      org.junit.jupiter.api.Assertions.assertFalse(
         PermissionManager.hasPermission(sender, "zaminshop.player.sell-gui")
      );
   }
}
