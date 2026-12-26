package net.zaminmc.zaminshop.exception.item;

public class InvalidDyeColorException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidDyeColorException() {
      super("The configured dye color is not recognized by Bukkit.");
   }

   public InvalidDyeColorException(String colorName) {
      super("The configured dye color is not recognized by Bukkit: " + colorName);
   }
}


