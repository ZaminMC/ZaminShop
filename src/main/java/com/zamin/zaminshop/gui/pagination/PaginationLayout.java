package com.zamin.zaminshop.gui.pagination;

import com.zamin.zaminshop.gui.menu.ZMenuLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemorySection;

public final class PaginationLayout {
   private final Map<String, SlotFamily> families;

   private PaginationLayout(Map<String, SlotFamily> families) {
      this.families = families == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(families));
   }

   public static PaginationLayout from(ConfigurationSection root) {
      ConfigurationSection pagination = root == null ? null : root.getConfigurationSection("pagination");
      if (pagination == null) {
         return empty();
      }

      Map<String, SlotFamily> families = new LinkedHashMap<>();
      for(String key : pagination.getKeys(false)) {
         Object value = pagination.get(key);
         if (value instanceof MemorySection) {
            families.put(normalizeKey(key), SlotFamily.fromSection((ConfigurationSection)value));
         } else if (value instanceof List) {
            families.put(normalizeKey(key), SlotFamily.uniform(ZMenuLoader.parseSlotTokens((List<?>)value)));
         }
      }

      return new PaginationLayout(families);
   }

   public static PaginationLayout empty() {
      return new PaginationLayout(Collections.emptyMap());
   }

   public PageWindow windowFor(String familyKey, int requestedPage, int itemCount, List<Integer> fallbackSlots) {
      SlotFamily family = this.resolveFamily(familyKey, fallbackSlots);
      return family.windowFor(requestedPage, itemCount);
   }

   public boolean hasFamily(String familyKey) {
      return this.families.containsKey(normalizeKey(familyKey));
   }

   private SlotFamily resolveFamily(String familyKey, List<Integer> fallbackSlots) {
      SlotFamily family = this.families.get(normalizeKey(familyKey));
      if (family != null) {
         return family;
      }
      return SlotFamily.uniform(fallbackSlots == null ? Collections.emptyList() : fallbackSlots);
   }

   private static String normalizeKey(String key) {
      return key == null ? "" : key.trim().toLowerCase();
   }

   private static List<Integer> immutableUnique(List<Integer> slots) {
      Set<Integer> unique = new LinkedHashSet<>();
      if (slots != null) {
         unique.addAll(slots);
      }
      return Collections.unmodifiableList(new ArrayList<>(unique));
   }

   private static final class SlotFamily {
      private final List<Integer> singlePageSlots;
      private final List<Integer> firstPageSlots;
      private final List<Integer> middlePageSlots;
      private final List<Integer> lastPageSlots;

      private SlotFamily(List<Integer> singlePageSlots, List<Integer> firstPageSlots, List<Integer> middlePageSlots, List<Integer> lastPageSlots) {
         this.singlePageSlots = immutableUnique(singlePageSlots);
         this.firstPageSlots = immutableUnique(firstPageSlots);
         this.middlePageSlots = immutableUnique(middlePageSlots);
         this.lastPageSlots = immutableUnique(lastPageSlots);
      }

      private static SlotFamily uniform(List<Integer> slots) {
         List<Integer> safeSlots = slots == null ? Collections.emptyList() : slots;
         return new SlotFamily(safeSlots, safeSlots, safeSlots, safeSlots);
      }

      private static SlotFamily fromSection(ConfigurationSection section) {
         if (section == null) {
            return uniform(Collections.emptyList());
         }

         List<Integer> single = readSlots(section, "single-page");
         List<Integer> first = readSlots(section, "first-page");
         List<Integer> middle = readSlots(section, "middle-page");
         List<Integer> last = readSlots(section, "last-page");
         List<Integer> fallback = firstNonEmpty(single, first, middle, last);
         return new SlotFamily(firstNonEmpty(single, fallback), firstNonEmpty(first, fallback), firstNonEmpty(middle, first, fallback), firstNonEmpty(last, middle, fallback));
      }

      private PageWindow windowFor(int requestedPage, int itemCount) {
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

      private List<Integer> slotsFor(int page, int maxPage) {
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
