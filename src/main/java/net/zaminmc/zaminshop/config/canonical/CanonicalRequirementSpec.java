package net.zaminmc.zaminshop.config.canonical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CanonicalRequirementSpec {
   private final List<String> permissions;

   public CanonicalRequirementSpec(List<String> permissions) {
      this.permissions = permissions == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(permissions));
   }

   public List<String> getPermissions() {
      return this.permissions;
   }
}
