package net.zaminmc.zaminshop.gui.menu.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ZRequirementResult {
   private final boolean passed;
   private final List<String> successActions;
   private final List<String> denyActions;

   public ZRequirementResult(boolean passed, List<String> successActions, List<String> denyActions) {
      this.passed = passed;
      this.successActions = successActions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(successActions));
      this.denyActions = denyActions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(denyActions));
   }

   public boolean passed() {
      return this.passed;
   }

   public List<String> getSuccessActions() {
      return this.successActions;
   }

   public List<String> getDenyActions() {
      return this.denyActions;
   }

   public List<String> getTriggeredActions() {
      return this.passed ? this.successActions : this.denyActions;
   }
}
