package net.zaminmc.zaminshop.exception.economy;

public class EconomyProviderLoadException extends Exception {
   private static final long serialVersionUID = 1L;

   public EconomyProviderLoadException() {
      super("ZaminShop could not initialize the configured economy provider.");
   }

   public EconomyProviderLoadException(String providerName) {
      super("ZaminShop could not initialize the configured economy provider: " + providerName);
   }
}


