package com.zamin.zaminshop.hook.item;

import com.zamin.zaminshop.util.HookReflection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class ItemsAdderItemProvider extends ItemProvider {
   private static final String CUSTOM_STACK_CLASS = "dev.lone.itemsadder.api.CustomStack";

   public ItemsAdderItemProvider() {
      super("ItemsAdder");
      this.ready = true;
   }

   public boolean isValidItem(ItemStack itemStack) {
      return HookReflection.invokeStatic(CUSTOM_STACK_CLASS, "byItemStack", new Class[]{ItemStack.class}, itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection section) {
      String itemId = section.getString("itemsAdder");
      if (itemId == null) {
         return null;
      }

      Object customStack = HookReflection.invokeStatic(CUSTOM_STACK_CLASS, "getInstance", new Class[]{String.class}, itemId);
      if (customStack == null) {
         return null;
      }

      Object itemStack = HookReflection.invoke(customStack, "getItemStack");
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      if (!this.isValidItem(firstItem) || !this.isValidItem(secondItem)) {
         return true;
      }

      Object firstStack = HookReflection.invokeStatic(CUSTOM_STACK_CLASS, "byItemStack", new Class[]{ItemStack.class}, firstItem);
      Object secondStack = HookReflection.invokeStatic(CUSTOM_STACK_CLASS, "byItemStack", new Class[]{ItemStack.class}, secondItem);
      if (firstStack == null || secondStack == null) {
         return true;
      }

      String firstId = (String)HookReflection.invoke(firstStack, "getNamespacedID");
      String secondId = (String)HookReflection.invoke(secondStack, "getNamespacedID");
      return firstId != null && firstId.equals(secondId);
   }
}
