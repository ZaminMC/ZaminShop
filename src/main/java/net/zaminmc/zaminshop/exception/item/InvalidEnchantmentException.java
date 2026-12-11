package net.zaminmc.zaminshop.exception.item;

public class InvalidEnchantmentException extends ItemLoadException {
   private static final long serialVersionUID = 1L;

   public InvalidEnchantmentException() {
      super("The configured enchantment is not recognized by Bukkit.");
   }

   public InvalidEnchantmentException(String enchantmentName) {
      super("The configured enchantment is not recognized by Bukkit: " + enchantmentName);
   }
}


