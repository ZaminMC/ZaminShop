package com.zamin.zaminshop.hook.item;

import java.lang.reflect.Method;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class QualityArmoryItemProvider extends ItemProvider {
   private final Method isCustomItem;
   private final Method getCustomItemAsItemStack;
   private final Method getCustomItem;

   public QualityArmoryItemProvider() {
      super("QualityArmory");
      try {
         Class<?> apiClass = Class.forName("me.zombie_striker.qg.api.QualityArmory");
         this.isCustomItem = apiClass.getMethod("isCustomItem", ItemStack.class);
         this.getCustomItemAsItemStack = apiClass.getMethod("getCustomItemAsItemStack", String.class);
         this.getCustomItem = apiClass.getMethod("getCustomItem", ItemStack.class);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         throw new IllegalStateException("QualityArmory API is not available", exception);
      }
   }

   @Override
   public boolean isValidItem(ItemStack itemStack) {
      Object result = itemStack == null ? null : this.invoke(this.isCustomItem, itemStack);
      return Boolean.TRUE.equals(result);
   }

   @Override
   public ItemStack loadItem(ConfigurationSection itemConfig) {
      String itemId = itemConfig.getString("qualityArmory");
      Object itemStack = itemId == null ? null : this.invoke(this.getCustomItemAsItemStack, itemId);
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   @Override
   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      String configuredName = this.customItemName(configuredItem);
      String playerName = this.customItemName(playerItem);
      if (configuredName == null || playerName == null) {
         return true;
      }

      return configuredName.equals(playerName);
   }

   private String customItemName(ItemStack itemStack) {
      Object customItem = this.isValidItem(itemStack) ? this.invoke(this.getCustomItem, itemStack) : null;
      if (customItem == null) {
         return null;
      }

      try {
         Object name = customItem.getClass().getMethod("getName").invoke(customItem);
         return name instanceof String ? (String)name : null;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private Object invoke(Method method, Object argument) {
      try {
         return method.invoke(null, argument);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }
}


