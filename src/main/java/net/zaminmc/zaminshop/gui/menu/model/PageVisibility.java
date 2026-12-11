package net.zaminmc.zaminshop.gui.menu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PageVisibility {
   private static final PageVisibility ALL_PAGES = new PageVisibility(Collections.emptyList());
   private final List<PageRange> ranges;

   private PageVisibility(List<PageRange> ranges) {
      this.ranges = ranges == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(ranges));
   }

   public static PageVisibility allPages() {
      return ALL_PAGES;
   }

   public static PageVisibility exactPage(int page) {
      return page < 1 ? allPages() : new PageVisibility(Collections.singletonList(new PageRange(page, page)));
   }

   public static PageVisibility fromRanges(List<PageRange> ranges) {
      if (ranges == null || ranges.isEmpty()) {
         return allPages();
      }

      return new PageVisibility(ranges);
   }

   public boolean isVisibleOnPage(int page) {
      if (page < 1 || this.ranges.isEmpty()) {
         return true;
      }

      for(PageRange range : this.ranges) {
         if (range.includes(page)) {
            return true;
         }
      }

      return false;
   }

   public boolean isSingleExactPage() {
      return this.ranges.size() == 1 && ((PageRange)this.ranges.get(0)).isExactPage();
   }

   public int getSingleExactPage() {
      return this.isSingleExactPage() ? ((PageRange)this.ranges.get(0)).getStartPage() : 0;
   }

   public static final class PageRange {
      private final int startPage;
      private final int endPage;

      public PageRange(int startPage, int endPage) {
         this.startPage = Math.max(1, Math.min(startPage, endPage));
         this.endPage = Math.max(this.startPage, Math.max(startPage, endPage));
      }

      public int getStartPage() {
         return this.startPage;
      }

      public int getEndPage() {
         return this.endPage;
      }

      public boolean includes(int page) {
         return page >= this.startPage && page <= this.endPage;
      }

      public boolean isExactPage() {
         return this.startPage == this.endPage;
      }
   }
}
