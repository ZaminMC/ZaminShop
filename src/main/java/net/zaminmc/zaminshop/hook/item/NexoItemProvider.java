package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class NexoItemProvider extends ItemProvider {
   private static final String ITEMS_CLASS = "com.nexomc.nexo.api.NexoItems";

   public NexoItemProvider() {
      super("Nexo");
      if (!HookReflection.isClassAvailable(ITEMS_CLASS)) {
         throw new IllegalStateException("Nexo API is not available");
      }
   }

   public boolean isValidItem(ItemStack itemStack) {
      return HookReflection.invokeStatic(ITEMS_CLASS, "idFromItem", new Class[]{ItemStack.class}, itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection section) {
      String itemId = section.getString("nexo");
      if (itemId == null) {
         return null;
      }

      Object itemBuilder = HookReflection.invokeStatic(ITEMS_CLASS, "itemFromId", new Class[]{String.class}, itemId);
      if (itemBuilder == null) {
         return null;
      }

      Object itemStack = HookReflection.invoke(itemBuilder, "build");
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      if (!this.isValidItem(firstItem) || !this.isValidItem(secondItem)) {
         return true;
      }

      Object firstId = HookReflection.invokeStatic(ITEMS_CLASS, "idFromItem", new Class[]{ItemStack.class}, firstItem);
      Object secondId = HookReflection.invokeStatic(ITEMS_CLASS, "idFromItem", new Class[]{ItemStack.class}, secondItem);
      return firstId != null && firstId.equals(secondId);
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      Object itemId = HookReflection.invokeStatic(ITEMS_CLASS, "idFromItem", new Class[]{ItemStack.class}, itemStack);
      return itemId == null ? null : "nexo-" + String.valueOf(itemId);
   }
}
