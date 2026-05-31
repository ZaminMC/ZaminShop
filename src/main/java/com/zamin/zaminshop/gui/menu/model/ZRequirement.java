package com.zamin.zaminshop.gui.menu.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ZRequirement {
   private final Map<String, ZRequirementRule> rules;
   private final List<String> denyActions;

   public ZRequirement(Map<String, ZRequirementRule> rules, List<String> denyActions) {
      this.rules = rules == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(rules));
      this.denyActions = denyActions == null ? Collections.emptyList() : Collections.unmodifiableList(denyActions);
   }

   public Map<String, ZRequirementRule> getRules() {
      return this.rules;
   }

   public List<String> getDenyActions() {
      return this.denyActions;
   }

   public boolean isEmpty() {
      return this.rules.isEmpty();
   }
}
