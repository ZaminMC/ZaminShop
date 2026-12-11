package net.zaminmc.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CanonicalActionSpec {
   private final String clickType;
   private final List<String> actions;

   public CanonicalActionSpec(String clickType, List<String> actions) {
      this.clickType = clickType;
      this.actions = actions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(actions));
   }

   public String getClickType() {
      return this.clickType;
   }

   public List<String> getActions() {
      return this.actions;
   }
}
