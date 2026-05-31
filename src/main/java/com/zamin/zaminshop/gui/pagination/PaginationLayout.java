package com.zamin.zaminshop.gui.pagination;

import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

public final class PaginationLayout {
   private final Mode mode;
   private final List<Integer> singlePageSlots;
   private final List<Integer> firstPageSlots;
   private final List<Integer> middlePageSlots;
   private final List<Integer> lastPageSlots;

   private PaginationLayout(Mode mode, List<Integer> singlePageSlots, List<Integer> firstPageSlots, List<Integer> middlePageSlots, List<Integer> lastPageSlots) {
      this.mode = mode;
      this.singlePageSlots = immutableUnique(singlePageSlots);
      this.firstPageSlots = immutableUnique(firstPageSlots);
      this.middlePageSlots = immutableUnique(middlePageSlots);
      this.lastPageSlots = immutableUnique(lastPageSlots);
   }

   public static PaginationLayout from(ConfigurationSection root, List<Integer> fallbackSlots) {
      ConfigurationSection pagination = root == null ? null : root.getConfigurationSection("pagination");
      if (pagination == null) {
         return simple(fallbackSlots);
      }

      Mode mode = Mode.from(pagination.getString("mode", "SIMPLE"));
      ConfigurationSection itemSlots = pagination.getConfigurationSection("item-slots");
      if (itemSlots == null) {
         return simple(fallbackSlots);
      }

      List<Integer> single = readSlots(itemSlots, "single-page");
      List<Integer> first = readSlots(itemSlots, "first-page");
      List<Integer> middle = readSlots(itemSlots, "middle-page");
      List<Integer> last = readSlots(itemSlots, "last-page");

      if (mode == Mode.FANCY) {
         List<Integer> fallback = !fallbackSlots.isEmpty() ? fallbackSlots : firstNonEmpty(first, middle, last, single);
         return new PaginationLayout(Mode.FANCY,
            firstNonEmpty(single, middle, first, last, fallback),
            firstNonEmpty(first, fallback),
            firstNonEmpty(middle, first, fallback),
            firstNonEmpty(last, middle, fallback));
      }

      List<Integer> simpleSlots = firstNonEmpty(single, fallbackSlots);
      return simple(simpleSlots);
   }

   public static PaginationLayout simple(List<Integer> slots) {
      List<Integer> safeSlots = slots == null ? Collections.emptyList() : slots;
      return new PaginationLayout(Mode.SIMPLE, safeSlots, safeSlots, safeSlots, safeSlots);
   }

   public List<Integer> slotsFor(int page, int maxPage) {
      if (maxPage <= 0) {
         return this.singlePageSlots;
      }
      if (page <= 0) {
         return this.firstPageSlots;
      }
      if (page >= maxPage) {
         return this.lastPageSlots;
      }
      return this.middlePageSlots;
   }

   public PageWindow windowFor(int requestedPage, int itemCount) {
      if (itemCount <= 0) {
         return new PageWindow(0, 0, 0, 0, this.singlePageSlots);
      }

      int maxPage = this.maxPage(itemCount);
      int page = Math.max(0, Math.min(requestedPage, maxPage));
      int start = this.startIndex(page, maxPage);
      List<Integer> slots = this.slotsFor(page, maxPage);
      int end = Math.min(itemCount, start + Math.max(1, slots.size()));
      return new PageWindow(page, maxPage, start, end, slots);
   }

   private int maxPage(int itemCount) {
      if (itemCount <= Math.max(1, this.singlePageSlots.size())) {
         return 0;
      }

      int remaining = itemCount - Math.max(1, this.firstPageSlots.size());
      int page = 0;
      while (remaining > Math.max(1, this.lastPageSlots.size())) {
         remaining -= Math.max(1, this.middlePageSlots.size());
         page++;
      }
      return page + 1;
   }

   private int startIndex(int page, int maxPage) {
      if (page <= 0) {
         return 0;
      }

      int start = Math.max(1, this.firstPageSlots.size());
      for(int currentPage = 1; currentPage < page; currentPage++) {
         start += Math.max(1, currentPage >= maxPage ? this.lastPageSlots.size() : this.middlePageSlots.size());
      }
      return start;
   }

   private static List<Integer> readSlots(ConfigurationSection section, String path) {
      if (section == null || !section.isList(path)) {
         return Collections.emptyList();
      }
      return ZMenuLoader.parseSlotTokens(section.getList(path));
   }

   @SafeVarargs
   private static List<Integer> firstNonEmpty(List<Integer>... choices) {
      for(List<Integer> choice : choices) {
         if (choice != null && !choice.isEmpty()) {
            return choice;
         }
      }
      return Collections.emptyList();
   }

   private static List<Integer> immutableUnique(List<Integer> slots) {
      Set<Integer> unique = new LinkedHashSet<>();
      if (slots != null) {
         unique.addAll(slots);
      }
      return Collections.unmodifiableList(new ArrayList<>(unique));
   }

   public enum Mode {
      SIMPLE,
      FANCY;

      private static Mode from(String rawMode) {
         String normalized = rawMode == null ? "SIMPLE" : rawMode.trim().toUpperCase(Locale.ROOT);
         return "FANCY".equals(normalized) ? FANCY : SIMPLE;
      }
   }

   public static final class PageWindow {
      private final int page;
      private final int maxPage;
      private final int start;
      private final int end;
      private final List<Integer> slots;

      private PageWindow(int page, int maxPage, int start, int end, List<Integer> slots) {
         this.page = page;
         this.maxPage = maxPage;
         this.start = start;
         this.end = end;
         this.slots = slots;
      }

      public int getPage() {
         return this.page;
      }

      public int getMaxPage() {
         return this.maxPage;
      }

      public int getStart() {
         return this.start;
      }

      public int getEnd() {
         return this.end;
      }

      public List<Integer> getSlots() {
         return this.slots;
      }
   }
}
