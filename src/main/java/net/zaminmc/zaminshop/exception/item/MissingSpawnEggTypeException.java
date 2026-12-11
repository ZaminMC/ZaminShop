package net.zaminmc.zaminshop.exception.item;

public class MissingSpawnEggTypeException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public MissingSpawnEggTypeException() {
      super("The spawn egg item is missing its entity type.");
   }

   public MissingSpawnEggTypeException(String configPath) {
      super("The spawn egg item is missing its entity type at " + configPath + ".");
   }
}


