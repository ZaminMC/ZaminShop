package net.zaminmc.zaminshop.hook.item;

import java.lang.reflect.Method;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class CustomItemsItemProvider extends ItemProvider {
   private final Method getCustomItem;
   private final Method getCustomItemId;

   public CustomItemsItemProvider() {
      super("CustomItems");
      try {
         Class<?> apiClass = Class.forName("com.jojodmo.customitems.api.CustomItemsAPI");
         this.getCustomItem = apiClass.getMethod("getCustomItem", String.class);
         this.getCustomItemId = apiClass.getMethod("getCustomItemID", ItemStack.class);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         throw new IllegalStateException("CustomItems API is not available", exception);
      }
   }

   @Override
   public boolean isValidItem(ItemStack itemStack) {
      return this.customItemId(itemStack) != null;
   }

   @Override
   public ItemStack loadItem(ConfigurationSection itemConfig) {
      String itemId = itemConfig.getString("customItems");
      Object itemStack = itemId == null ? null : this.invoke(this.getCustomItem, itemId);
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   @Override
   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      String configuredId = this.customItemId(configuredItem);
      String playerId = this.customItemId(playerItem);
      if (configuredId == null || playerId == null) {
         return true;
      }

      return configuredId.equals(playerId);
   }

   private String customItemId(ItemStack itemStack) {
      Object itemId = itemStack == null ? null : this.invoke(this.getCustomItemId, itemStack);
      return itemId instanceof String ? (String)itemId : null;
   }

   private Object invoke(Method method, Object argument) {
      try {
         return method.invoke(null, argument);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }
}


