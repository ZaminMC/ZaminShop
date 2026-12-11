package net.zaminmc.zaminshop.exception.item;

public class PotionLoadException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public PotionLoadException(String message) {
      super(message);
   }

   public PotionLoadException(String message, Throwable cause) {
      super(message, cause);
   }
}


