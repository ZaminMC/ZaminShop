package net.zaminmc.zaminshop.gui.pagination;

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
            families.put(normalizeKey(key), SlotFamily.uniform(parseSlotTokens((List<?>)value)));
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

         List<PageWindow> windows = this.buildWindows(itemCount);
         int maxPage = windows.size() - 1;
         int page = Math.max(0, Math.min(requestedPage, maxPage));
         return windows.get(page);
      }

      private List<PageWindow> buildWindows(int itemCount) {
         int singleCapacity = capacity(this.singlePageSlots);
         if (itemCount <= singleCapacity) {
            return Collections.singletonList(new PageWindow(0, 0, 0, itemCount, this.singlePageSlots));
         }

         List<PageSlice> slices = new ArrayList<>();
         int firstCapacity = capacity(this.firstPageSlots);
         int middleCapacity = capacity(this.middlePageSlots);
         int lastCapacity = capacity(this.lastPageSlots);

         int start = 0;
         int firstCount = Math.min(firstCapacity, itemCount);
         slices.add(new PageSlice(start, start + firstCount, this.firstPageSlots));
         start += firstCount;
         int remaining = itemCount - firstCount;

         while (remaining > lastCapacity) {
            int middleCount = Math.min(middleCapacity, remaining - 1);
            slices.add(new PageSlice(start, start + middleCount, this.middlePageSlots));
            start += middleCount;
            remaining -= middleCount;
         }

         slices.add(new PageSlice(start, start + remaining, this.lastPageSlots));
         return toWindows(slices);
      }

      private static int capacity(List<Integer> slots) {
         return Math.max(1, slots.size());
      }

      private static List<PageWindow> toWindows(List<PageSlice> slices) {
         List<PageWindow> windows = new ArrayList<>(slices.size());
         int maxPage = Math.max(0, slices.size() - 1);
         for(int page = 0; page < slices.size(); ++page) {
            PageSlice slice = slices.get(page);
            windows.add(new PageWindow(page, maxPage, slice.start, slice.end, slice.slots));
         }
         return windows;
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

      private static final class PageSlice {
         private final int start;
         private final int end;
         private final List<Integer> slots;

         private PageSlice(int start, int end, List<Integer> slots) {
            this.start = start;
            this.end = end;
            this.slots = slots;
         }
      }

      private static List<Integer> readSlots(ConfigurationSection section, String path) {
         if (section == null || !section.isList(path)) {
            return Collections.emptyList();
         }
         return parseSlotTokens(section.getList(path));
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

   /** Parses {@code slot}/list tokens like "10-16" or "12" into slot numbers. */
   public static List<Integer> parseSlotTokensPublic(List<?> tokens) {
      return parseSlotTokens(tokens);
   }

   private static List<Integer> parseSlotTokens(List<?> tokens) {
      List<Integer> slots = new ArrayList<>();
      if (tokens == null) {
         return slots;
      }

      for (Object token : tokens) {
         if (token instanceof Number) {
            slots.add(((Number) token).intValue());
            continue;
         }

         if (token == null) {
            continue;
         }

         String value = String.valueOf(token).trim();
         if (value.isEmpty()) {
            continue;
         }

         int separator = value.indexOf('-');
         if (separator > 0) {
            try {
               int start = Integer.parseInt(value.substring(0, separator).trim());
               int end = Integer.parseInt(value.substring(separator + 1).trim());
               int step = start <= end ? 1 : -1;
               for (int slot = start; slot != end + step; slot += step) {
                  slots.add(slot);
               }
            } catch (NumberFormatException ignored) {
            }
         } else {
            try {
               slots.add(Integer.parseInt(value));
            } catch (NumberFormatException ignored) {
            }
         }
      }

      return slots;
   }
}
