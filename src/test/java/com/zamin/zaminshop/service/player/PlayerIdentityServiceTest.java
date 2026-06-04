package com.zamin.zaminshop.service.player;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Settings;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerIdentityServiceTest {
   @AfterEach
   void resetIdentityMode() {
      Settings.playerIdentityMode = "AUTO";
   }

   @Test
   void usesStandardOfflineUuidCasingForPrimaryIdentity() {
      Settings.playerIdentityMode = "OFFLINE_NAME_UUID";
      Player player = mock(Player.class);
      when(player.getName()).thenReturn("Abasing");

      UUID resolved = new PlayerIdentityService(mock(ZaminShopPlugin.class)).resolvePrimaryId(player);

      assertEquals(offlineUuid("Abasing"), resolved);
   }

   @Test
   void keepsLegacyLowercaseOfflineUuidInLookupSetForMigrationSafety() {
      Settings.playerIdentityMode = "OFFLINE_NAME_UUID";
      Player player = mock(Player.class);
      when(player.getName()).thenReturn("Abasing");
      when(player.getUniqueId()).thenReturn(UUID.randomUUID());

      Set<UUID> lookupIds = new PlayerIdentityService(mock(ZaminShopPlugin.class)).resolveLookupIds(player);

      assertTrue(lookupIds.contains(offlineUuid("Abasing")));
      assertTrue(lookupIds.contains(offlineUuid("abasing")));
   }

   private static UUID offlineUuid(String playerName) {
      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
   }
}
