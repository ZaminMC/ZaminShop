package net.zaminmc.zaminshop.exception.item;

public class ItemLoadException extends RuntimeException {
   private static final long serialVersionUID = 1L;

   public ItemLoadException(String message) {
      super(message);
   }

   public ItemLoadException(String message, Throwable cause) {
      super(message, cause);
   }
}


