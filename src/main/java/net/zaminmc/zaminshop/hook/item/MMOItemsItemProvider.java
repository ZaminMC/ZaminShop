package net.zaminmc.zaminshop.hook.item;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class MMOItemsItemProvider extends ItemProvider {
   private static final String MMOITEMS_CLASS = "net.Indyuce.mmoitems.MMOItems";
   private static final String PLUGIN_FIELD = "plugin";

   public MMOItemsItemProvider() {
      super("MMOItems");
      try {
         Class.forName(MMOITEMS_CLASS);
      } catch (ClassNotFoundException | LinkageError exception) {
         throw new IllegalStateException("MMOItems API is not available", exception);
      }
   }

   public boolean isValidItem(ItemStack itemStack) {
      return this.getItemId(itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection section) {
      ConfigurationSection itemSection = section.getConfigurationSection("mmoItems");
      if (itemSection == null) {
         return null;
      }

      String itemType = itemSection.getString("type");
      String itemId = itemSection.getString("id");
      if (itemType == null || itemId == null) {
         return null;
      }

      try {
         Object pluginInstance = this.getPluginInstance();
         Object typeRegistry = this.invoke(pluginInstance, "getTypes");
         Object resolvedType = this.invoke(typeRegistry, "get", new Class[]{Object.class}, itemType);
         Object loadedItem = this.invoke(pluginInstance, "getItem", new Class[]{resolvedType.getClass(), String.class}, resolvedType, itemId);
         return loadedItem instanceof ItemStack ? (ItemStack)loadedItem : null;
      } catch (ReflectiveOperationException | IllegalArgumentException exception) {
         return null;
      }
   }

   public boolean compare(ItemStack leftItem, ItemStack rightItem) {
      if (!this.isValidItem(leftItem) || !this.isValidItem(rightItem)) {
         return true;
      }

      String leftType = this.getItemType(leftItem);
      String rightType = this.getItemType(rightItem);
      return leftType != null && rightType != null && StringUtils.equals(leftType, rightType) && StringUtils.equals(this.getItemId(leftItem), this.getItemId(rightItem));
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      String itemType = this.getItemType(itemStack);
      String itemId = this.getItemId(itemStack);
      return itemType != null && itemId != null ? "mmoitems-" + itemType + ":" + itemId : null;
   }

   private String getItemId(ItemStack itemStack) {
      try {
         Class<?> mmoItemsClass = Class.forName(MMOITEMS_CLASS);
         Method getIdMethod = mmoItemsClass.getMethod("getID", ItemStack.class);
         Object itemId = getIdMethod.invoke(null, itemStack);
         return itemId instanceof String ? (String)itemId : null;
      } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException | InvocationTargetException exception) {
         return null;
      }
   }

   private String getItemType(ItemStack itemStack) {
      try {
         Object pluginInstance = this.getPluginInstance();
         Object nbtItem = this.invoke(pluginInstance, "getNBT", new Class[]{ItemStack.class}, itemStack);
         Object itemType = this.invoke(nbtItem, "getType");
         return itemType instanceof String ? (String)itemType : null;
      } catch (ReflectiveOperationException | IllegalArgumentException exception) {
         return null;
      }
   }

   private Object getPluginInstance() throws ReflectiveOperationException {
      Class<?> mmoItemsClass = Class.forName(MMOITEMS_CLASS);
      Field pluginField = mmoItemsClass.getField(PLUGIN_FIELD);
      return pluginField.get(null);
   }

   private Object invoke(Object target, String methodName, Class<?>[] parameterTypes, Object... parameters) throws ReflectiveOperationException {
      Method method = target.getClass().getMethod(methodName, parameterTypes);
      return method.invoke(target, parameters);
   }

   private Object invoke(Object target, String methodName) throws ReflectiveOperationException {
      return this.invoke(target, methodName, new Class[0]);
   }
}
