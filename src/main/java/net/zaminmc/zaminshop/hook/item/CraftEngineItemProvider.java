package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.util.HookReflection;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class CraftEngineItemProvider extends ItemProvider {
   private static final String ITEMS_CLASS = "net.momirealms.craftengine.bukkit.api.CraftEngineItems";
   private static final String KEY_CLASS = "net.momirealms.craftengine.core.util.Key";

   public CraftEngineItemProvider() {
      super("CraftEngine");
      if (!HookReflection.isClassAvailable(ITEMS_CLASS) || !HookReflection.isClassAvailable(KEY_CLASS)) {
         throw new IllegalStateException("CraftEngine API is not available");
      }
   }

   public boolean isValidItem(ItemStack itemStack) {
      return HookReflection.invokeStatic(ITEMS_CLASS, "byItemStack", new Class[]{ItemStack.class}, itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection section) {
      String itemId = section.getString("craftEngine");
      if (itemId == null || !itemId.contains(":")) {
         return null;
      }

      String[] keyParts = itemId.split(":", 2);
      try {
         Class<?> keyClass = Class.forName(KEY_CLASS);
         Object key = HookReflection.invokeStatic(KEY_CLASS, "of", new Class[]{String.class, String.class}, keyParts[0], keyParts[1]);
         Object customItem = HookReflection.invokeStatic(ITEMS_CLASS, "byId", new Class[]{keyClass}, key);
         if (customItem == null) {
            return null;
         }

         Object itemStack = HookReflection.invoke(customItem, "buildItemStack");
         return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
      } catch (ReflectiveOperationException exception) {
         return null;
      }
   }

   public boolean compare(ItemStack firstItem, ItemStack secondItem) {
      if (!this.isValidItem(firstItem) || !this.isValidItem(secondItem)) {
         return true;
      }

      Object firstId = HookReflection.invokeStatic(ITEMS_CLASS, "getCustomItemId", new Class[]{ItemStack.class}, firstItem);
      Object secondId = HookReflection.invokeStatic(ITEMS_CLASS, "getCustomItemId", new Class[]{ItemStack.class}, secondItem);
      return firstId != null && firstId.equals(secondId);
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      Object itemId = HookReflection.invokeStatic(ITEMS_CLASS, "getCustomItemId", new Class[]{ItemStack.class}, itemStack);
      return itemId == null ? null : "craftengine-" + String.valueOf(itemId);
   }
}
