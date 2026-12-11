package net.zaminmc.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CanonicalMenuConfig {
   private final String id;
   private final String title;
   private final int size;
   private final List<CanonicalGuiItem> items;

   public CanonicalMenuConfig(String id, String title, int size, List<CanonicalGuiItem> items) {
      this.id = id;
      this.title = title;
      this.size = size;
      this.items = items == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(items));
   }

   public String getId() {
      return this.id;
   }

   public String getTitle() {
      return this.title;
   }

   public int getSize() {
      return this.size;
   }

   public List<CanonicalGuiItem> getItems() {
      return this.items;
   }
}
