package net.zaminmc.zaminshop.gui.menu;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MenuSessionTest {
   @Test
   void fallsBackToGenericClickActionsWhenSpecificBindingIsMissing() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      Map<String, java.util.List<String>> actions = new HashMap<>();
      actions.put("click", Arrays.asList("[open] sell"));
      session.registerConfiguredClickActions(18, actions);

      assertEquals(Arrays.asList("[open] sell"), session.getConfiguredClickActions(18, "left"));
      assertEquals(Arrays.asList("[open] sell"), session.getConfiguredClickActions(18, "shift_right"));
   }

   @Test
   void returnsSpecificClickActionsBeforeFallback() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      Map<String, java.util.List<String>> actions = new HashMap<>();
      actions.put("click", Arrays.asList("[message] fallback"));
      actions.put("left", Collections.singletonList("[open] sell"));
      session.registerConfiguredClickActions(18, actions);

      assertEquals(Collections.singletonList("[open] sell"), session.getConfiguredClickActions(18, "left"));
      assertEquals(Arrays.asList("[message] fallback"), session.getConfiguredClickActions(18, "right"));
   }

   @Test
   void returnsNullWhenSlotHasNoConfiguredActions() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      assertNull(session.getConfiguredClickActions(99, "left"));
   }

   @Test
   void fallsBackToGenericClickRequirementWhenSpecificBindingIsMissing() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      Map<String, ZRequirement> requirements = new HashMap<>();
      ZRequirement generic = new ZRequirement(Collections.emptyMap(), 0, false, Collections.singletonList("[message] ok"), Collections.emptyList());
      requirements.put("click", generic);
      session.registerConfiguredClickRequirements(18, requirements);

      assertSame(generic, session.getConfiguredClickRequirement(18, "left"));
      assertSame(generic, session.getConfiguredClickRequirement(18, "shift_right"));
   }

   @Test
   void normalizesConfiguredSlotMetadataKeysForFlagLookups() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      Map<String, Object> metadata = new HashMap<>();
      metadata.put("shift_click_jump", true);

      session.registerConfiguredSlotMetadata(18, metadata);

      assertTrue(session.getConfiguredSlotFlag(18, "shift-click-jump"));
   }

   @Test
   void releaseRuntimeStateClearsHeavyRuntimeReferences() {
      MenuSession session = new MenuSession(null, null, MenuSession.MenuType.MAIN, null);
      session.setInventory(org.mockito.Mockito.mock(org.bukkit.inventory.Inventory.class));
      session.setOpenInventory(org.mockito.Mockito.mock(org.bukkit.inventory.Inventory.class));
      session.setPlayer(org.mockito.Mockito.mock(org.bukkit.entity.Player.class));
      session.setPlayerData(org.mockito.Mockito.mock(net.zaminmc.zaminshop.service.player.PlayerData.class));
      session.setShop(org.mockito.Mockito.mock(net.zaminmc.zaminshop.feature.shop.Shop.class));
      session.registerAction(4, "custom:4");
      session.setBackOnCloseTarget(MenuBackTarget.capture(new MenuSession(null, null, MenuSession.MenuType.MAIN, null), 1));
      session.suppressBackOnCloseForNextClose();

      session.releaseRuntimeState();

      assertNull(session.getInventory());
      assertNull(session.getOpenInventory());
      assertNull(session.getPlayer());
      assertNull(session.getPlayerData());
      assertNull(session.getShop());
      assertNull(session.getBackOnCloseTarget());
      assertFalse(session.consumeBackOnCloseSuppression());
      assertFalse(session.hasAction(4));
   }
}
