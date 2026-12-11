package net.zaminmc.zaminshop.exception.item;

public class InvalidItemFlagException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidItemFlagException() {
      super("The configured item flag is not recognized by Bukkit.");
   }

   public InvalidItemFlagException(String flagName) {
      super("The configured item flag is not recognized by Bukkit: " + flagName);
   }
}


