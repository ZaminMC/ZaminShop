package net.zaminmc.zaminshop.hook.item;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class QualityArmoryItemProvider extends ItemProvider {
   private static final String[] REGISTRY_FIELDS = new String[]{"gunRegister", "ammoRegister", "miscRegister", "armorRegister"};
   private final Method isCustomItem;
   private final Method getCustomItemAsItemStack;
   private final Method getCustomItem;
   private final Class<?> qaMainClass;
   private final Map<String, String> itemIdCache = new ConcurrentHashMap<String, String>();

   public QualityArmoryItemProvider() {
      super("QualityArmory");
      try {
         Class<?> apiClass = Class.forName("me.zombie_striker.qg.api.QualityArmory");
         this.qaMainClass = Class.forName("me.zombie_striker.qg.QAMain");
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
      String itemId = this.resolveItemId(itemConfig);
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

   @Override
   public String describeMaterial(ItemStack itemStack) {
      if (!this.isValidItem(itemStack)) {
         return null;
      }

      Integer customModelData = this.readCustomModelData(itemStack == null ? null : itemStack.getItemMeta());
      Material material = itemStack == null ? null : itemStack.getType();
      if (material == null || customModelData == null) {
         return null;
      }

      return "qa-" + material.name().toLowerCase(Locale.ROOT) + ":" + customModelData.intValue();
   }

   private String resolveItemId(ConfigurationSection itemConfig) {
      if (itemConfig == null) {
         return null;
      }

      String itemId = trimToNull(itemConfig.getString("qualityArmory"));
      if (itemId != null) {
         return itemId;
      }

      String material = trimToNull(itemConfig.getString("qualityArmoryMaterial"));
      Integer customModelData = parseInteger(itemConfig.get("qualityArmoryCustomModelData"));
      if (material == null || customModelData == null) {
         return null;
      }

      return this.findItemId(material, customModelData.intValue());
   }

   private String findItemId(String material, int customModelData) {
      String cacheKey = material.toUpperCase(Locale.ROOT) + ":" + customModelData;
      String cached = this.itemIdCache.get(cacheKey);
      if (cached != null) {
         return cached;
      }

      for (String registryFieldName : REGISTRY_FIELDS) {
         String resolved = this.findItemIdInRegistry(registryFieldName, material, customModelData);
         if (resolved != null) {
            this.itemIdCache.put(cacheKey, resolved);
            return resolved;
         }
      }

      return null;
   }

   private String findItemIdInRegistry(String registryFieldName, String material, int customModelData) {
      Object registry = this.readStaticField(registryFieldName);
      if (!(registry instanceof Map)) {
         return null;
      }

      for (Object value : ((Map<?, ?>)registry).values()) {
         String itemId = this.readCustomObjectName(value);
         if (itemId == null) {
            continue;
         }

         Object loaded = this.invoke(this.getCustomItemAsItemStack, itemId);
         if (!(loaded instanceof ItemStack) || !this.matches((ItemStack)loaded, material, customModelData)) {
            continue;
         }

         return itemId;
      }

      return null;
   }

   private Object readStaticField(String fieldName) {
      try {
         Field field = this.qaMainClass.getField(fieldName);
         return field.get(null);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private boolean matches(ItemStack itemStack, String material, int customModelData) {
      Material stackMaterial = itemStack == null ? null : itemStack.getType();
      if (stackMaterial == null || !stackMaterial.name().equalsIgnoreCase(material)) {
         return false;
      }

      Integer stackCustomModelData = this.readCustomModelData(itemStack.getItemMeta());
      return stackCustomModelData != null && stackCustomModelData.intValue() == customModelData;
   }

   private String customItemName(ItemStack itemStack) {
      Object customItem = this.isValidItem(itemStack) ? this.invoke(this.getCustomItem, itemStack) : null;
      return this.readCustomObjectName(customItem);
   }

   private String readCustomObjectName(Object customItem) {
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

   private Integer readCustomModelData(ItemMeta itemMeta) {
      if (itemMeta == null) {
         return null;
      }

      try {
         Method hasMethod = ItemMeta.class.getMethod("hasCustomModelData");
         Object hasValue = hasMethod.invoke(itemMeta);
         if (!(hasValue instanceof Boolean) || !((Boolean)hasValue).booleanValue()) {
            return null;
         }

         Method getMethod = ItemMeta.class.getMethod("getCustomModelData");
         Object customModelData = getMethod.invoke(itemMeta);
         return customModelData instanceof Integer ? (Integer)customModelData : null;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
         return null;
      }
   }

   private static String trimToNull(String value) {
      return value == null || value.trim().isEmpty() ? null : value.trim();
   }

   private static Integer parseInteger(Object value) {
      if (value == null) {
         return null;
      }

      if (value instanceof Number) {
         return Integer.valueOf(((Number)value).intValue());
      }

      try {
         return Integer.valueOf(String.valueOf(value).trim());
      } catch (NumberFormatException ignored) {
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

