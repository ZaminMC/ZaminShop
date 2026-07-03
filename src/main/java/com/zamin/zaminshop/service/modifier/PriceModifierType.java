package com.zamin.zaminshop.service.modifier;

public enum PriceModifierType {
   BOTH,
   COMMAND,
   PERMISSION;

   public boolean isCommandBacked() {
      return this == COMMAND || this == BOTH;
   }

   public boolean isPermissionBacked() {
      return this == PERMISSION || this == BOTH;
   }
}
