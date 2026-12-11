package net.zaminmc.zaminshop.feature.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import java.lang.reflect.Method;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class ShopOpenServiceTest {
   @Test
   void pageNavigationKeepsOriginalBackTargetForSameShop() throws Exception {
      ShopOpenService service = new ShopOpenService(mock(ZaminShopPlugin.class), mock(ShopManager.class), mock(ShopPermissionService.class));
      Shop shop = newShop("blocks");
      ShopMenuSession source = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, shop, Collections.emptyMap(), 1);
      source.setPreviousMenuType(MenuSession.MenuType.MAIN);
      source.setPreviousMenuId("shop-main");

      ShopMenuSession target = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, shop, Collections.emptyMap(), 2);
      invokeApplyBackTarget(service, target, source);

      assertEquals(MenuSession.MenuType.MAIN, target.getPreviousMenuType());
      assertEquals("shop-main", target.getPreviousMenuId());
      assertNull(target.getPreviousShopId());
      assertEquals(0, target.getPreviousShopPage());
   }

   @Test
   void switchingToDifferentShopStoresPreviousShopPage() throws Exception {
      ShopOpenService service = new ShopOpenService(mock(ZaminShopPlugin.class), mock(ShopManager.class), mock(ShopPermissionService.class));
      Shop sourceShop = newShop("blocks");
      Shop targetShop = newShop("ores");
      ShopMenuSession source = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, sourceShop, Collections.emptyMap(), 2);

      ShopMenuSession target = new ShopMenuSession(null, null, MenuSession.MenuType.SHOP, targetShop, Collections.emptyMap(), 1);
      invokeApplyBackTarget(service, target, source);

      assertEquals(MenuSession.MenuType.SHOP, target.getPreviousMenuType());
      assertEquals("blocks", target.getPreviousShopId());
      assertEquals(2, target.getPreviousShopPage());
   }

   private static void invokeApplyBackTarget(ShopOpenService service, ShopMenuSession target, MenuSession source) throws Exception {
      Method method = ShopOpenService.class.getDeclaredMethod("applyBackTarget", ShopMenuSession.class, MenuSession.class);
      method.setAccessible(true);
      method.invoke(service, target, source);
   }

   private static Shop newShop(String id) {
      Shop shop = new Shop(id, id, 54, null, Collections.emptyList(), Collections.emptyList());
      shop.setShopItems(Collections.<ShopItem>emptyList());
      return shop;
   }
}
