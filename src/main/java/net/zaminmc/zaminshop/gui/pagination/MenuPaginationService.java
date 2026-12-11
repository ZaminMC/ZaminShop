package net.zaminmc.zaminshop.gui.pagination;

import net.zaminmc.zaminshop.gui.menu.CustomMenuSession;
import net.zaminmc.zaminshop.gui.menu.FavoritesSession;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.gui.menu.PagedMenuSession;
import net.zaminmc.zaminshop.gui.menu.RecentTransactionsSession;
import net.zaminmc.zaminshop.gui.menu.SearchResultsSession;
import net.zaminmc.zaminshop.gui.menu.ZMenuActionParser;
import net.zaminmc.zaminshop.gui.menu.model.ZAction;
import net.zaminmc.zaminshop.gui.menu.model.ZActionType;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuItemDefinition;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class MenuPaginationService {
   public MenuPageState resolveListPage(MenuSession session, PaginationLayout layout, String familyKey, List<Integer> fallbackSlots, int itemCount) {
      PaginationLayout.PageWindow window = (layout == null ? PaginationLayout.empty() : layout).windowFor(familyKey, this.getPage(session), Math.max(0, itemCount), fallbackSlots == null ? Collections.emptyList() : fallbackSlots);
      this.setPage(session, window.getPage());
      return new MenuPageState(window.getPage(), window.getMaxPage(), window.getStart(), window.getEnd(), window.getSlots());
   }

   public MenuPageState resolveShopPage(int currentPage, int maxPages) {
      int safeMaxPages = Math.max(1, maxPages);
      int safeCurrentPage = Math.max(1, Math.min(currentPage, safeMaxPages));
      return new MenuPageState(safeCurrentPage - 1, safeMaxPages - 1, 0, 0, Collections.emptyList());
   }

   public boolean shouldRenderControl(String type, boolean showWhenUnavailable, MenuPageState pageState) {
      String normalizedType = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
      if ("PREVIOUS_PAGE".equals(normalizedType)) {
         return pageState.hasPrevious() || showWhenUnavailable;
      } else if ("NEXT_PAGE".equals(normalizedType)) {
         return pageState.hasNext() || showWhenUnavailable;
      } else {
         return true;
      }
   }

   public boolean shouldRenderControl(ZMenuItemDefinition item, boolean showWhenUnavailable, MenuPageState pageState) {
      if (item == null) {
         return true;
      }

      String navigationType = inferNavigationType(item);
      return this.shouldRenderControl(navigationType, showWhenUnavailable, pageState);
   }

   public int getPage(MenuSession session) {
      return session instanceof PagedMenuSession ? ((PagedMenuSession)session).getPage() : 0;
   }

   public void setPage(MenuSession session, int page) {
      if (session instanceof PagedMenuSession) {
         ((PagedMenuSession)session).setPage(page);
      }
   }

   private static String inferNavigationType(ZMenuItemDefinition item) {
      String type = item.getType() == null ? "" : item.getType().trim().toUpperCase(Locale.ROOT);
      if ("PREVIOUS_PAGE".equals(type) || "NEXT_PAGE".equals(type)) {
         return type;
      }

      for (List<String> actions : item.getClickActions().values()) {
         for (String rawAction : actions) {
            ZAction action = ZMenuActionParser.parse(rawAction);
            if (action.getType() == ZActionType.PREVIOUS_PAGE) {
               return "PREVIOUS_PAGE";
            }
            if (action.getType() == ZActionType.NEXT_PAGE) {
               return "NEXT_PAGE";
            }
         }
      }
      return type;
   }
}
