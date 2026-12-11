package net.zaminmc.zaminshop.config.entry;

import org.bukkit.inventory.ItemStack;

public class ItemStackSizeLimitEntry {
   private final ItemStack matchedItem;
   private final int limit;
   private final boolean comparePotion;

   public ItemStackSizeLimitEntry(ItemStack itemStack, int limit, boolean comparePotion) {
      this.matchedItem = itemStack;
      this.limit = limit;
      this.comparePotion = comparePotion;
   }

   public ItemStack getItemStack() {
      return this.matchedItem;
   }

   public int getLimit() {
      return this.limit;
   }

   public boolean isComparePotion() {
      return this.comparePotion;
   }
}


