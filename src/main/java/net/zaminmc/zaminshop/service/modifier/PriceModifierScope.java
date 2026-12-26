package net.zaminmc.zaminshop.service.modifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum PriceModifierScope {
   ITEM(),
   SHOP(),
   GLOBAL("all");

   private final List<String> aliases = new ArrayList<String>();

   PriceModifierScope(String... aliases) {
      this.aliases.addAll(Arrays.asList(aliases));
   }

   public static PriceModifierScope getScope(String rawScope) {
      String normalizedScope = normalize(rawScope);
      for(PriceModifierScope scope : values()) {
         if (normalize(scope.name()).equals(normalizedScope) || scope.hasAlias(normalizedScope)) {
            return scope;
         }
      }
      return null;
   }

   public List<String> getAliases() {
      return Collections.unmodifiableList(this.aliases);
   }

   private boolean hasAlias(String normalizedScope) {
      for(String alias : this.aliases) {
         if (normalize(alias).equals(normalizedScope)) {
            return true;
         }
      }
      return false;
   }

   private static String normalize(String value) {
      return value == null ? "" : value.replace("_", "");
   }
}
