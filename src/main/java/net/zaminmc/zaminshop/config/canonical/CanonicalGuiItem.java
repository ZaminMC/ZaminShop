package net.zaminmc.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CanonicalGuiItem {
   private final String id;
   private final String type;
   private final CanonicalItemSpec item;
   private final List<Integer> slots;
   private final List<CanonicalActionSpec> actions;

   public CanonicalGuiItem(String id, String type, CanonicalItemSpec item, List<Integer> slots, List<CanonicalActionSpec> actions) {
      this.id = id;
      this.type = type;
      this.item = item;
      this.slots = slots == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(slots));
      this.actions = actions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(actions));
   }

   public String getId() {
      return this.id;
   }

   public String getType() {
      return this.type;
   }

   public CanonicalItemSpec getItem() {
      return this.item;
   }

   public List<Integer> getSlots() {
      return this.slots;
   }

   public List<CanonicalActionSpec> getActions() {
      return this.actions;
   }
}
