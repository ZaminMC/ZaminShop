package net.zaminmc.zaminshop.gui.pagination;

import java.util.Collections;
import java.util.List;

public final class MenuPageState {
   private final int page;
   private final int maxPage;
   private final int start;
   private final int end;
   private final List<Integer> slots;

   public MenuPageState(int page, int maxPage, int start, int end, List<Integer> slots) {
      this.page = page;
      this.maxPage = maxPage;
      this.start = start;
      this.end = end;
      this.slots = slots == null ? Collections.emptyList() : Collections.unmodifiableList(slots);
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

   public boolean hasPrevious() {
      return this.page > 0;
   }

   public boolean hasNext() {
      return this.page < this.maxPage;
   }
}
