package net.zaminmc.zaminshop.gui.menu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ZRequirement {
   private final Map<String, ZRequirementRule> rules;
   private final int minimumRequirements;
   private final boolean stopAtSuccess;
   private final List<String> successActions;
   private final List<String> denyActions;

   public ZRequirement(Map<String, ZRequirementRule> rules, int minimumRequirements, boolean stopAtSuccess, List<String> successActions, List<String> denyActions) {
      this.rules = rules == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(rules));
      this.minimumRequirements = Math.max(0, minimumRequirements);
      this.stopAtSuccess = stopAtSuccess;
      this.successActions = successActions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(successActions));
      this.denyActions = denyActions == null ? Collections.emptyList() : Collections.unmodifiableList(denyActions);
   }

   public Map<String, ZRequirementRule> getRules() {
      return this.rules;
   }

   public int getMinimumRequirements() {
      return this.minimumRequirements;
   }

   public boolean isStopAtSuccess() {
      return this.stopAtSuccess;
   }

   public List<String> getSuccessActions() {
      return this.successActions;
   }

   public List<String> getDenyActions() {
      return this.denyActions;
   }

   public boolean isEmpty() {
      return this.rules.isEmpty();
   }
}
