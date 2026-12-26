package net.zaminmc.zaminshop.service.modifier.permission;

import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.service.modifier.PriceModifierActionType;
import net.zaminmc.zaminshop.service.modifier.PriceModifierScope;

public class PermissionPriceModifier {
   private static final double DEFAULT_MULTIPLIER = 1.0D;

   private String id;
   private PriceModifierScope scope;
   private PriceModifierActionType actionType;
   private double multiplier;
   private String shopId;
   private String shopItemId;

   public PermissionPriceModifier(String id, PriceModifierScope scope, PriceModifierActionType type, double value) {
      this.id = id;
      this.scope = scope;
      this.actionType = type;
      this.multiplier = value;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public PriceModifierScope getScope() {
      return this.scope;
   }

   public void setScope(PriceModifierScope scope) {
      this.scope = scope;
   }

   public PriceModifierActionType getType() {
      return this.actionType;
   }

   public void setType(PriceModifierActionType type) {
      this.actionType = type;
   }

   public double getValue() {
      return this.multiplier;
   }

   public void setValue(double value) {
      this.multiplier = value;
   }

   public String getShopId() {
      return this.shopId;
   }

   public void setShopId(String shopId) {
      this.shopId = shopId;
   }

   public String getShopItemId() {
      return this.shopItemId;
   }

   public void setShopItemId(String shopItemId) {
      this.shopItemId = shopItemId;
   }

   public String formatPlaceholders(String message) {
      return message
            .replace("%buy%", this.formatFor(PriceModifierActionType.BUY))
            .replace("%sell%", this.formatFor(PriceModifierActionType.SELL));
   }

   public String toString() {
      return "PermissionPriceModifier{id='" + id
            + "', scope=" + scope
            + ", type=" + actionType
            + ", value=" + multiplier
            + ", shopId='" + shopId
            + "', shopItemId='" + shopItemId
            + "'}";
   }

   private String formatFor(PriceModifierActionType requestedAction) {
      if (this.actionType != requestedAction && this.actionType != PriceModifierActionType.BOTH) {
         return Settings.formatModifierString(DEFAULT_MULTIPLIER);
      }

      return Settings.formatModifierString(this.multiplier);
   }
}


