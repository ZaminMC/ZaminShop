package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.player.PlayerData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Ports the pre-cutover navigation tests onto the serialized back-chain
 * target: {@code PlayerData#advanceBackTarget} records the previously open
 * menu while a transition is prepared, and the manual-close handling is
 * guarded by the feature flags and the recorded chain.
 */
class MenuNavigationServiceTest {
   @BeforeEach
   void setUp() {
      Settings.backOnCloseEnabled = true;
      Settings.backOnCloseMaxDepth = 5;
      Settings.backOnCloseDebug = false;
      Settings.debug = false;
   }

   @Test
   void prepareTransitionRecordsPreviousMenuAsBackTarget() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);

      playerData.setOpenMenuId("shop-main");
      service.prepareTransition(playerData, "category:blocks:1");

      // prepareTransition only records the chain; the new target is applied by
      // the shop manager when the engine menu actually opens.
      assertEquals("shop-main", playerData.getPreviousMenuTarget());
      assertEquals("shop-main", playerData.getOpenMenuId());
   }

   @Test
   void reopeningTheSameTargetKeepsTheChainStable() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);

      playerData.setOpenMenuId("category:blocks:1");
      playerData.setPreviousMenuTarget("shop-main");
      service.prepareTransition(playerData, "category:blocks:1");

      // Opening the same target again neither moves the chain nor clears it.
      assertEquals("shop-main", playerData.getPreviousMenuTarget());
      assertEquals("category:blocks:1", playerData.getOpenMenuId());
   }

   @Test
   void prepareTransitionWithoutCurrentMenuLeavesNoBackTarget() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);

      service.prepareTransition(playerData, "shop-main");

      assertNull(playerData.getPreviousMenuTarget());
      // No previously open menu: the chain stays empty.
      assertNull(playerData.getOpenMenuId());
   }

   @Test
   void manualCloseIsIgnoredWhenFeatureDisabled() {
      Settings.backOnCloseEnabled = false;
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);
      playerData.setPreviousMenuTarget("shop-main");

      // Must not schedule anything (no scheduler in tests) and must not touch state.
      service.handleManualClose(null, playerData, "category:blocks:1");

      assertEquals("shop-main", playerData.getPreviousMenuTarget());
   }

   @Test
   void manualCloseIsIgnoredWithoutRecordedBackTarget() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);
      playerData.setPreviousMenuTarget(null);

      service.handleManualClose(null, playerData, "category:blocks:1");

      assertNull(playerData.getPreviousMenuTarget());
   }

   @Test
   void manualCloseIsIgnoredWhenTargetMatchesClosedMenu() {
      MenuNavigationService service = new MenuNavigationService(mock(ZaminShopPlugin.class));
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);
      playerData.setPreviousMenuTarget("category:blocks:1");

      service.handleManualClose(null, playerData, "category:blocks:1");

      assertEquals("category:blocks:1", playerData.getPreviousMenuTarget());
   }

   @Test
   void resetOpenMenuClearsTrackingAndBypass() {
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);
      playerData.setOpenMenuId("category:blocks:1");
      playerData.setBypassShopAccessForCurrentMenu(true);

      playerData.resetOpenMenu();

      assertFalse(playerData.hasOpenMenu());
      assertNull(playerData.getOpenMenuId());
      assertFalse(playerData.canBypassShopAccessForCurrentMenu());
   }

   @Test
   void openMenuIdNormalizesBlankValuesToNull() {
      PlayerData playerData = new PlayerData(java.util.UUID.randomUUID(), "Abasing", null);

      playerData.setOpenMenuId("   ");
      assertNull(playerData.getOpenMenuId());

      playerData.setOpenMenuId(" category:blocks:1 ");
      assertEquals("category:blocks:1", playerData.getOpenMenuId());
      assertTrue(playerData.hasOpenMenu());
   }
}
