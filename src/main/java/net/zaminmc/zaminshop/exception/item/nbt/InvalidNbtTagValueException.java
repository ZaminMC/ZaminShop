package net.zaminmc.zaminshop.exception.item.nbt;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;

public class InvalidNbtTagValueException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidNbtTagValueException() {
      super("The configured ZaminShop NBT tag value cannot be parsed.");
   }

   public InvalidNbtTagValueException(String tagKey) {
      super("The configured ZaminShop NBT tag value cannot be parsed for key: " + tagKey);
   }
}


