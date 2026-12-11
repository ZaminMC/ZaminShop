package net.zaminmc.zaminshop.feature.shop;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.TestBukkit;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.notification.NotificationService;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.player.PlayerManager;
import net.zaminmc.zaminshop.service.sound.SoundManager;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Ports the open-service tests onto the engine flow: the open checks
 * (page bounds, deny-direct-access, access, world block) gate the engine
 * category menu reopen. */
class ShopOpenServiceTest {
   private ZaminShopPlugin plugin;
   private ShopManager shopManager;
   private ShopPermissionService permissionService;
   private Player player;
   private PlayerData playerData;
   private Shop shop;

   @BeforeEach
   void setUp() {
      TestBukkit.install();
      this.plugin = mock(ZaminShopPlugin.class);
      this.shopManager = mock(ShopManager.class);
      this.permissionService = mock(ShopPermissionService.class);
      this.player = mock(Player.class);
      this.playerData = new PlayerData(java.util.UUID.randomUUID(), "Zamin", null);
      this.shop = mock(Shop.class);

      PlayerManager playerManager = mock(PlayerManager.class);
      when(plugin.getNotificationService()).thenReturn(mock(NotificationService.class));
      when(plugin.getSoundManager()).thenReturn(mock(SoundManager.class));
      when(plugin.getPlayerManager()).thenReturn(playerManager);
      when(plugin.hasStartupFailed()).thenReturn(false);
      when(playerManager.isPlayerLoaded(player)).thenReturn(true);
      when(playerManager.getPlayerData(player)).thenReturn(playerData);
      when(shopManager.areShopsLoaded()).thenReturn(true);
      when(shop.getPages()).thenReturn(2);
      when(shop.getName()).thenReturn("Blocks");
      when(shop.hasAccess(player)).thenReturn(true);
      when(shop.isDenyDirectAccess()).thenReturn(false);
      when(permissionService.hasWorldBypass(player)).thenReturn(true);
   }

   @Test
   void validOpenReopensTheEngineCategoryMenu() {
      new ShopOpenService(plugin, shopManager, permissionService).openShopMenu(player, shop, 2, false);

      verify(shopManager).reopenShopMenu(player, shop, 2);
      verify(plugin.getSoundManager()).playSound(player, net.zaminmc.zaminshop.service.sound.SoundAction.SHOP_OPEN);
   }

   @Test
   void pageBeyondMaxIsRejected() {
      new ShopOpenService(plugin, shopManager, permissionService).openShopMenu(player, shop, 3, false);

      verify(shopManager, never()).reopenShopMenu(any(Player.class), any(Shop.class), eq(3));
      verify(plugin.getNotificationService()).send(eq(player), eq(net.zaminmc.zaminshop.service.notification.NotificationKey.INVALID_PAGE), any(String.class));
   }

   @Test
   void denyDirectAccessIsRejected() {
      when(shop.isDenyDirectAccess()).thenReturn(true);

      new ShopOpenService(plugin, shopManager, permissionService).openShopMenu(player, shop, 1, true);

      verify(shopManager, never()).reopenShopMenu(any(Player.class), any(Shop.class), eq(1));
      verify(plugin.getNotificationService()).send(eq(player), eq(net.zaminmc.zaminshop.service.notification.NotificationKey.SHOP_ACCESS_DENIED), any(String.class));
   }

   @Test
   void missingCategoryAccessIsRejected() {
      when(shop.hasAccess(player)).thenReturn(false);

      new ShopOpenService(plugin, shopManager, permissionService).openShopMenu(player, shop, 1, true);

      verify(shopManager, never()).reopenShopMenu(any(Player.class), any(Shop.class), eq(1));
      verify(plugin.getNotificationService()).send(eq(player), eq(net.zaminmc.zaminshop.service.notification.NotificationKey.SHOP_ACCESS_DENIED), any(String.class));
   }

   @Test
   void worldBlockedCategoryIsRejected() {
      when(permissionService.hasWorldBypass(player)).thenReturn(false);
      when(permissionService.isWorldBlocked(player, shop)).thenReturn(true);

      new ShopOpenService(plugin, shopManager, permissionService).openShopMenu(player, shop, 1, false);

      verify(shopManager, never()).reopenShopMenu(any(Player.class), any(Shop.class), eq(1));
      verify(plugin.getNotificationService()).send(eq(player), eq(net.zaminmc.zaminshop.service.notification.NotificationKey.SHOP_WORLD_BLOCKED), any(String.class));
   }

   @Test
   void unknownShopIdIsRejected() {
      when(shopManager.resolveShop("nope")).thenReturn(null);

      new ShopOpenService(plugin, shopManager, permissionService).openShopMenu(player, "nope", 1, false);

      verify(shopManager, never()).reopenShopMenu(any(Player.class), any(Shop.class), eq(1));
      verify(plugin.getNotificationService()).send(eq(player), eq(net.zaminmc.zaminshop.service.notification.NotificationKey.INVALID_SHOP), any(String.class));
   }

}
