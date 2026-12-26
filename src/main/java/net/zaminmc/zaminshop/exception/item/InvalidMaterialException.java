package net.zaminmc.zaminshop.exception.item;

public class InvalidMaterialException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidMaterialException() {
      super("The configured material is missing or invalid.");
   }

   public InvalidMaterialException(String message) {
      super(message);
   }
}


