package net.zaminmc.zaminshop.exception.item;

public class MissingItemDefinitionException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public MissingItemDefinitionException() {
      super("The shop entry does not define an item.");
   }

   public MissingItemDefinitionException(String configPath) {
      super("The shop entry does not define an item at " + configPath + ".");
   }
}


