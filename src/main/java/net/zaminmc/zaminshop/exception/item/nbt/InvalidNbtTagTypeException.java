package net.zaminmc.zaminshop.exception.item.nbt;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;

public class InvalidNbtTagTypeException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidNbtTagTypeException() {
      super("The configured ZaminShop NBT tag type is not supported.");
   }

   public InvalidNbtTagTypeException(String typeName) {
      super("The configured ZaminShop NBT tag type is not supported: " + typeName);
   }
}


