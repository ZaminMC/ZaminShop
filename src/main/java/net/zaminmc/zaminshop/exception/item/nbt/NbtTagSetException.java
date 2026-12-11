package net.zaminmc.zaminshop.exception.item.nbt;

import net.zaminmc.zaminshop.exception.item.ItemLoadException;

public class NbtTagSetException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public NbtTagSetException() {
      super("ZaminShop failed to apply the configured NBT tags to this item.");
   }

   public NbtTagSetException(Throwable cause) {
      super("ZaminShop failed to apply the configured NBT tags to this item.", cause);
   }
}


