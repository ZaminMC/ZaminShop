package net.zaminmc.zaminshop.service.modifier;

import java.util.Map;
import net.zaminmc.zaminshop.config.Settings;

public class PriceModifierEntry {
   private static final double DEFAULT_MULTIPLIER = 1.0D;

   private final Map<PriceModifierActionType, Double> multipliers;

   public PriceModifierEntry(Map<PriceModifierActionType, Double> modifiers) {
      this.multipliers = modifiers;
   }

   public double get(PriceModifierActionType actionType) {
      return this.multipliers.getOrDefault(actionType, DEFAULT_MULTIPLIER);
   }

   public void set(PriceModifierActionType actionType, double multiplier) {
      if (actionType == PriceModifierActionType.BOTH) {
         this.setBoth(multiplier);
      } else {
         this.multipliers.put(actionType, multiplier);
      }
   }

   public void reset(PriceModifierActionType actionType) {
      this.multipliers.remove(actionType);
   }

   public boolean isPrimary() {
      for (double multiplier : this.multipliers.values()) {
         if (multiplier != DEFAULT_MULTIPLIER) {
            return false;
         }
      }

      return true;
   }

   public String formatPlaceholders(String message) {
      String buyModifier = this.formatModifier(PriceModifierActionType.BUY);
      String sellModifier = this.formatModifier(PriceModifierActionType.SELL);

      return message.replace("%buy%", buyModifier).replace("%sell%", sellModifier);
   }

   private void setBoth(double multiplier) {
      this.multipliers.put(PriceModifierActionType.BUY, multiplier);
      this.multipliers.put(PriceModifierActionType.SELL, multiplier);
   }

   private String formatModifier(PriceModifierActionType actionType) {
      Double value = this.multipliers.get(actionType);
      return value == null ? "" : Settings.formatModifierString(value);
   }
}


