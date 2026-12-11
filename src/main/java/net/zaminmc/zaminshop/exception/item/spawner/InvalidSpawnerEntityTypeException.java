package net.zaminmc.zaminshop.exception.item.spawner;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;

public class InvalidSpawnerEntityTypeException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidSpawnerEntityTypeException() {
      super("The configured spawner entity type is invalid.");
   }

   public InvalidSpawnerEntityTypeException(String entityType) {
      super("The configured spawner entity type is invalid: " + entityType);
   }
}


