package com.zamin.zaminshop.gui.pagination;

import com.zamin.zaminshop.gui.menu.CustomMenuSession;
import com.zamin.zaminshop.gui.menu.FavoritesSession;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.gui.menu.RecentTransactionsSession;
import com.zamin.zaminshop.gui.menu.SearchResultsSession;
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

   public int getPage(MenuSession session) {
      if (session instanceof RecentTransactionsSession) {
         return ((RecentTransactionsSession)session).getPage();
      } else if (session instanceof SearchResultsSession) {
         return ((SearchResultsSession)session).getPage();
      } else if (session instanceof FavoritesSession) {
         return ((FavoritesSession)session).getPage();
      } else {
         return session instanceof CustomMenuSession ? ((CustomMenuSession)session).getPage() : 0;
      }
   }

   public void setPage(MenuSession session, int page) {
      if (session instanceof RecentTransactionsSession) {
         ((RecentTransactionsSession)session).setPage(page);
      } else if (session instanceof SearchResultsSession) {
         ((SearchResultsSession)session).setPage(page);
      } else if (session instanceof FavoritesSession) {
         ((FavoritesSession)session).setPage(page);
      } else if (session instanceof CustomMenuSession) {
         ((CustomMenuSession)session).setPage(page);
      }
   }
}
