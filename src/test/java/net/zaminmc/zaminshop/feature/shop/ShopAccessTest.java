package net.zaminmc.zaminshop.feature.shop;

import java.util.Arrays;
import java.util.Collections;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopAccessTest {
   @Test
   void allowsAccessWhenNoRequiredPermissionsAreConfigured() {
      Shop shop = new Shop("survival_shop", "Survival", 54, null, Collections.<String>emptyList(), Collections.<String>emptyList());
      shop.setRequiredPermissions(Collections.<String>emptyList());

      assertTrue(shop.hasAccess(mock(Player.class)));
   }

   @Test
   void requiresOwnerDefinedPermissionsOnly() {
      Shop shop = new Shop("survival_shop", "Survival", 54, null, Collections.<String>emptyList(), Collections.<String>emptyList());
      shop.setRequiredPermissions(Arrays.asList("zamin.custom.shop"));
      Player player = mock(Player.class);
      when(player.hasPermission("zamin.custom.shop")).thenReturn(false);

      assertFalse(shop.hasAccess(player));
   }

   @Test
   void buyPermissionCanBeMoreStrictThanViewPermission() {
      Shop shop = new Shop("survival_shop", "Survival", 54, null, Collections.<String>emptyList(), Collections.<String>emptyList());
      shop.setRequiredPermissions(Arrays.asList("zamin.custom.shop.view"));
      shop.setBuyPermissions(Arrays.asList("zamin.custom.shop.buy"));
      Player player = mock(Player.class);
      when(player.hasPermission("zamin.custom.shop.view")).thenReturn(true);
      when(player.hasPermission("zamin.custom.shop.buy")).thenReturn(false);

      assertTrue(shop.hasAccess(player));
      assertFalse(shop.hasBuyAccess(player));
   }
}
