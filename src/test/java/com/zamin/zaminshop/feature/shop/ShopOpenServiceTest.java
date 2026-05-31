package com.zamin.zaminshop.feature.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.click.GuiClickActions;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class ShopOpenServiceTest {
   @Test
   void pageNavigationKeepsOriginalBackTargetForSameShop() throws Exception {
      ShopOpenService service = new ShopOpenService(mock(ZaminShopPlugin.class), mock(ShopManager.class), mock(ShopPermissionService.class));
      Shop shop = newShop("blocks", "survival");
      ShopMenuSession source = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, shop, Collections.emptyMap(), 1);
      source.setShopPackId("survival");
      source.setPreviousMenuType(MenuSession.MenuType.MAIN);
      source.setPreviousShopPackId("survival");

      ShopMenuSession target = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, shop, Collections.emptyMap(), 2);
      invokeApplyBackTarget(service, target, source);

      assertEquals(MenuSession.MenuType.MAIN, target.getPreviousMenuType());
      assertEquals("survival", target.getPreviousShopPackId());
      assertNull(target.getPreviousShopId());
      assertEquals(0, target.getPreviousShopPage());
   }

   @Test
   void switchingToDifferentShopStoresPreviousShopPage() throws Exception {
      ShopOpenService service = new ShopOpenService(mock(ZaminShopPlugin.class), mock(ShopManager.class), mock(ShopPermissionService.class));
      Shop sourceShop = newShop("blocks", "survival");
      Shop targetShop = newShop("ores", "survival");
      ShopMenuSession source = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, sourceShop, Collections.emptyMap(), 2);
      source.setShopPackId("survival");

      ShopMenuSession target = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, targetShop, Collections.emptyMap(), 1);
      invokeApplyBackTarget(service, target, source);

      assertEquals(MenuSession.MenuType.SHOP, target.getPreviousMenuType());
      assertEquals("blocks", target.getPreviousShopId());
      assertEquals("survival", target.getPreviousShopPackId());
      assertEquals(2, target.getPreviousShopPage());
   }

   private static void invokeApplyBackTarget(ShopOpenService service, ShopMenuSession target, MenuSession source) throws Exception {
      Method method = ShopOpenService.class.getDeclaredMethod("applyBackTarget", ShopMenuSession.class, MenuSession.class);
      method.setAccessible(true);
      method.invoke(service, target, source);
   }

   private static Shop newShop(String id, String packId) {
      Shop shop = new Shop(id, id, new HashMap<>(), 54, null, new ItemStack(Material.AIR), new GuiClickActions(), Collections.emptyList(), Collections.emptyList());
      shop.setPackId(packId);
      shop.setShopItems(Collections.<ShopItem>emptyList());
      return shop;
   }
}
