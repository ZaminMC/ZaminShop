package com.zamin.zaminshop.bootstrap.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.tcoded.folialib.impl.PlatformScheduler;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class ConfiguredMenuActionHandlerTest {
   @Test
   void parsesTrailingAmountFromMaterialAndAmountArgument() throws Exception {
      ConfiguredMenuActionHandler handler = new ConfiguredMenuActionHandler(
         mock(ZaminShopPlugin.class),
         mock(PlatformScheduler.class),
         mock(GuiTransactionFailureFeedback.class)
      );

      Method method = ConfiguredMenuActionHandler.class.getDeclaredMethod(
         "parseConfiguredAmount",
         org.bukkit.entity.Player.class,
         com.zamin.zaminshop.feature.shop.item.ShopItem.class,
         String.class,
         int.class,
         com.zamin.zaminshop.gui.menu.MenuSession.class
      );
      method.setAccessible(true);

      Integer amount = (Integer)method.invoke(handler, null, null, "qa-crossbow:65 64", 1, null);

      assertEquals(Integer.valueOf(64), amount);
   }
}
