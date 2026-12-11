package net.zaminmc.zaminshop.service.modifier;

import net.zaminmc.zaminshop.config.Lang;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum PriceModifierActionType {
   BUY(),
   SELL(),
   BOTH("all");

   private final List<String> aliases = new ArrayList<String>();

   PriceModifierActionType(String... aliases) {
      this.aliases.addAll(Arrays.asList(aliases));
   }

   public static PriceModifierActionType getType(String rawType) {
      String normalizedType = normalize(rawType);
      for(PriceModifierActionType actionType : values()) {
         if (normalize(actionType.name()).equals(normalizedType) || actionType.hasAlias(normalizedType)) {
            return actionType;
         }
      }
      return null;
   }

   public List<String> getAliases() {
      return Collections.unmodifiableList(this.aliases);
   }

   public boolean appliesTo(PriceModifierActionType actionType) {
      return this == BOTH || this == actionType;
   }

   public String getTranslation() {
      switch (this) {
         case BUY:
            return Lang.MSG_MODIFIER_BUY.toString();
         case SELL:
            return Lang.MSG_MODIFIER_SELL.toString();
         case BOTH:
            return Lang.MSG_MODIFIER_BOTH.toString();
         default:
            throw new IllegalStateException("Unexpected value: " + this);
      }
   }

   private boolean hasAlias(String normalizedType) {
      for(String alias : this.aliases) {
         if (normalize(alias).equals(normalizedType)) {
            return true;
         }
      }
      return false;
   }

   private static String normalize(String value) {
      return value == null ? "" : value.replace("_", "");
   }
}
