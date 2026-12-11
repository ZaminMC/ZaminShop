package net.zaminmc.zaminshop.exception.item;

public class InvalidArmorTrimException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidArmorTrimException() {
      super("The configured armor trim material or pattern is invalid.");
   }

   public InvalidArmorTrimException(String detail) {
      super("The configured armor trim material or pattern is invalid: " + detail);
   }
}


