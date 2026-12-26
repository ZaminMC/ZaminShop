package net.zaminmc.zaminshop.exception.item.nbt;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;

public class MissingNbtTagKeyException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public MissingNbtTagKeyException() {
      super("A ZaminShop NBT tag entry is missing its key.");
   }

   public MissingNbtTagKeyException(String configPath) {
      super("A ZaminShop NBT tag entry is missing its key at " + configPath + ".");
   }
}


