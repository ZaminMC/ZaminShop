package net.zaminmc.zaminshop.service.player;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerIdentityServiceTest {
   @Test
   void usesServerAssignedUuidForPrimaryIdentity() {
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      when(player.getUniqueId()).thenReturn(playerId);

      UUID resolved = new PlayerIdentityService(mock(ZaminShopPlugin.class)).resolvePrimaryId(player);

      assertEquals(playerId, resolved);
   }

   @Test
   void lookupSetContainsOnlyServerAssignedUuid() {
      Player player = mock(Player.class);
      UUID playerId = UUID.randomUUID();
      when(player.getUniqueId()).thenReturn(playerId);

      Set<UUID> lookupIds = new PlayerIdentityService(mock(ZaminShopPlugin.class)).resolveLookupIds(player);

      assertEquals(1, lookupIds.size());
      assertTrue(lookupIds.contains(playerId));
   }
}
