package net.zaminmc.zaminshop.exception.modifier;

public class ModifierFindAlternativeInvalidTypeException extends RuntimeException {
   private static final long serialVersionUID = 1L;

   public ModifierFindAlternativeInvalidTypeException() {
      super("ZaminShop can only compare price alternatives for BUY or SELL modifiers.");
   }
}


