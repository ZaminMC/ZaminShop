package net.zaminmc.zaminshop.exception.item.nbt;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;

public class MissingNbtTagValueException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public MissingNbtTagValueException() {
      super("A ZaminShop NBT tag entry is missing its value.");
   }

   public MissingNbtTagValueException(String tagKey) {
      super("A ZaminShop NBT tag entry is missing its value for key: " + tagKey);
   }
}


