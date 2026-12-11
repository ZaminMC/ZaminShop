package net.zaminmc.zaminshop.service.modifier;

public class PriceModifier {
   private PriceModifierType priceModifierType;
   private double modifier;

   public PriceModifier(PriceModifierType priceModifierType, double modifier) {
      this.priceModifierType = priceModifierType;
      this.modifier = modifier;
   }

   public PriceModifierType getPriceModifierType() {
      return this.priceModifierType;
   }

   public void setPriceModifierType(PriceModifierType priceModifierType) {
      this.priceModifierType = priceModifierType;
   }

   public double getModifier() {
      return this.modifier;
   }

   public void setModifier(double modifier) {
      this.modifier = modifier;
   }

   public boolean isDefaultMultiplier() {
      return this.modifier == 1.0D;
   }

   public boolean isCommandModifier() {
      return this.priceModifierType != null && this.priceModifierType.isCommandBacked();
   }

   public boolean isPermissionModifier() {
      return this.priceModifierType != null && this.priceModifierType.isPermissionBacked();
   }

   public double apply(double basePrice) {
      return basePrice * this.modifier;
   }
}
