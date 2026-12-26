package net.zaminmc.zaminshop.exception.api;

public class ExternalSpawnerProviderNameConflictException extends Exception {
   private static final long serialVersionUID = 1L;

   public ExternalSpawnerProviderNameConflictException(String providerName) {
      super("A ZaminShop spawner provider named '" + providerName + "' is already registered.");
   }
}


