package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.player.PlayerData;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MenuNavigationServiceTest {
   @BeforeEach
   void setUp() {
      Settings.backOnCloseEnabled = true;
      Settings.backOnCloseMaxDepth = 5;
      Settings.backOnCloseDebug = false;
      Settings.debug = false;
   }

   @Test
   void clearsUnusedPendingTargetAtEndOfActionChain() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      Player player = this.player("Abasing");
      MenuSession current = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      MenuSession next = new MenuSession(null, null, MenuSession.MenuType.CUSTOM, null);

      service.beginActionChain(player, current);
      service.armBackOnClose(player, current);
      service.endActionChain(player);
      service.prepareTransition(player, new PlayerData(player.getUniqueId(), "Abasing", null), next);

      assertNull(next.getBackOnCloseTarget());
   }

   @Test
   void consumesPendingTargetOnFirstOpenedMenuOnly() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      Player player = this.player("Abasing");
      PlayerData playerData = new PlayerData(player.getUniqueId(), "Abasing", null);
      MenuSession current = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      playerData.setOpenMenu(current);
      MenuSession first = new MenuSession(null, null, MenuSession.MenuType.CUSTOM, null);
      MenuSession second = new MenuSession(null, null, MenuSession.MenuType.CUSTOM, null);

      service.beginActionChain(player, current);
      service.armBackOnClose(player, current);
      service.prepareTransition(player, playerData, first);
      service.prepareTransition(player, playerData, second);
      service.endActionChain(player);

      assertNotNull(first.getBackOnCloseTarget());
      assertNull(second.getBackOnCloseTarget());
   }

   @Test
   void suppressesCurrentSessionDuringPluginDrivenTransition() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      Player player = this.player("Abasing");
      PlayerData playerData = new PlayerData(player.getUniqueId(), "Abasing", null);
      MenuSession current = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      playerData.setOpenMenu(current);

      service.prepareTransition(player, playerData, new MenuSession(null, null, MenuSession.MenuType.CUSTOM, null));

      assertTrue(current.consumeBackOnCloseSuppression());
      assertFalse(current.consumeBackOnCloseSuppression());
   }

   @Test
   void capturedTargetKeepsParentChain() {
      MenuSession main = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      main.setMenuId("shop-directory");
      MenuSession category = new MenuSession(null, null, MenuSession.MenuType.CUSTOM, null);
      category.setMenuId("building-blocks");
      category.setBackOnCloseTarget(MenuBackTarget.capture(main, 5));

      MenuBackTarget captured = MenuBackTarget.capture(category, 5);

      assertNotNull(captured);
      assertNotNull(captured.getParentBackTarget());
   }

   private Player player(String name) {
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
      when(player.getName()).thenReturn(name);
      return player;
   }
}
