package net.zaminmc.zaminshop.gui.pagination;

import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuPaginationServiceTest {
   @Test
   void resolvesTwoPageListWindowsWithoutMiddlePageFallback() {
      MenuPaginationService service = new MenuPaginationService();
      PaginationLayout layout = PaginationLayout.from(new org.bukkit.configuration.file.YamlConfiguration() {{
         createSection("pagination.shop-item-slots").set("single-page", Arrays.asList("0-1"));
      }});
      CustomMenuSession session = new CustomMenuSession(null, null, "menu", null);
      session.setPage(1);

      MenuPageState state = service.resolveListPage(session, layout, "shop-item-slots", Arrays.asList(0, 1), 4);

      assertEquals(1, state.getMaxPage());
      assertEquals(1, state.getPage());
      assertTrue(state.hasPrevious());
      assertFalse(state.hasNext());
   }

   @Test
   void resolvesShopNavigationFlagsFromCurrentPage() {
      MenuPaginationService service = new MenuPaginationService();

      MenuPageState firstPage = service.resolveShopPage(1, 3);
      MenuPageState lastPage = service.resolveShopPage(3, 3);

      assertFalse(firstPage.hasPrevious());
      assertTrue(firstPage.hasNext());
      assertTrue(lastPage.hasPrevious());
      assertFalse(lastPage.hasNext());
   }
}
