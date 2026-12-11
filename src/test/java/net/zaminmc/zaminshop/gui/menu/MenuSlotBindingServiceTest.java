package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.gui.menu.model.ZRequirement;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;

class MenuSlotBindingServiceTest {
   @Test
   void lowerPriorityValueWinsTheSlot() {
      MenuSlotBindingService service = new MenuSlotBindingService();

      assertTrue(service.canPlace(9, 50));
      service.reserve(9, 50);
      assertFalse(service.canPlace(9, 999));
      assertTrue(service.canPlace(9, 1));
   }

   @Test
   void canPlaceDoesNotReserveSlot() {
      MenuSlotBindingService service = new MenuSlotBindingService();

      assertTrue(service.canPlace(9, 50));
      assertTrue(service.canPlace(9, 999));
   }

   @Test
   void bindsConfiguredActionsAndRequirementsTogether() {
      MenuSlotBindingService service = new MenuSlotBindingService();
      MenuSession session = mock(MenuSession.class);
      Map<String, List<String>> actions = Collections.singletonMap("left", Collections.singletonList("[message] test"));
      Map<String, ZRequirement> requirements = Collections.singletonMap("click", new ZRequirement(null, 0, false, null, null));

      service.bindConfigured(session, 5, "configured:5", actions, requirements, Collections.emptyMap());

      org.mockito.Mockito.verify(session).registerAction(5, "configured:5");
      org.mockito.Mockito.verify(session).registerConfiguredClickActions(org.mockito.Mockito.eq(5), anyMap());
      org.mockito.Mockito.verify(session).registerConfiguredClickRequirements(5, requirements);
   }
}
