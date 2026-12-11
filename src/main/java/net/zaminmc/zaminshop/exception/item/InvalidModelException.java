package net.zaminmc.zaminshop.exception.item;

public class InvalidModelException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidModelException() {
      super("The configured item model is invalid.");
   }

   public InvalidModelException(String modelName) {
      super("The configured item model is invalid: " + modelName);
   }
}


