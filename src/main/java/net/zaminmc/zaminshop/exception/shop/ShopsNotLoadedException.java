package net.zaminmc.zaminshop.exception.shop;

public class ShopsNotLoadedException extends RuntimeException {
   private static final long serialVersionUID = 1L;

   public ShopsNotLoadedException() {
      super("ZaminShop shop data is not available yet.");
   }

   public ShopsNotLoadedException(String operation) {
      super("ZaminShop shop data is not available for operation: " + operation);
   }
}


