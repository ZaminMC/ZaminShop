package net.zaminmc.zaminshop.hook.item;

import net.zaminmc.zaminshop.util.Constants;
import java.lang.reflect.Method;
import java.util.Collection;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

final class ItemsAdderReflectionAdapter {
   private static final String CUSTOM_STACK_CLASS = "dev.lone.itemsadder.api.CustomStack";
   private static final String LOAD_EVENT_CLASS = "dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent";
   private static final String[] REGISTRY_METHOD_NAMES = new String[]{"getNamespacedIdsInRegistry", "getNamespacedIDsInRegistry"};
   private static final String[] ID_METHOD_NAMES = new String[]{"getNamespacedID", "getNamespacedId"};
   private final Class<?> customStackClass;
   private final Method byItemStackMethod;
   private final Method getInstanceMethod;
   private final Method getItemStackMethod;
   private final Method getNamespacedIdMethod;
   private final Method getRegistryMethod;
   private final Class<? extends Event> loadEventClass;
   private final String failureReason;

   ItemsAdderReflectionAdapter() {
      Class<?> customStackType = null;
      Method byItemStack = null;
      Method getInstance = null;
      Method getItemStack = null;
      Method getNamespacedId = null;
      Method getRegistry = null;
      Class<? extends Event> loadEventType = null;
      String detectedFailure = "";

      try {
         customStackType = loadClass(CUSTOM_STACK_CLASS);
         byItemStack = customStackType.getMethod("byItemStack", ItemStack.class);
         getInstance = customStackType.getMethod("getInstance", String.class);
         getItemStack = customStackType.getMethod("getItemStack");
         getNamespacedId = findMethod(customStackType, ID_METHOD_NAMES);
         getRegistry = findMethod(customStackType, REGISTRY_METHOD_NAMES);
         loadEventType = loadEventClass();
      } catch (ReflectiveOperationException | LinkageError error) {
         detectedFailure = describeFailure(error);
      }

      this.customStackClass = customStackType;
      this.byItemStackMethod = byItemStack;
      this.getInstanceMethod = getInstance;
      this.getItemStackMethod = getItemStack;
      this.getNamespacedIdMethod = getNamespacedId;
      this.getRegistryMethod = getRegistry;
      this.loadEventClass = loadEventType;
      this.failureReason = detectedFailure;
   }

   boolean isAvailable() {
      return this.customStackClass != null
         && this.byItemStackMethod != null
         && this.getInstanceMethod != null
         && this.getItemStackMethod != null
         && this.getNamespacedIdMethod != null
         && this.getRegistryMethod != null;
   }

   String getFailureReason() {
      return this.failureReason.isEmpty() ? "ItemsAdder API is not available" : this.failureReason;
   }

   boolean isRegistryReady() {
      Object registry = this.invokeStatic(this.getRegistryMethod);
      if (registry == null) {
         return false;
      }
      return !(registry instanceof Collection) || !((Collection<?>)registry).isEmpty();
   }

   boolean isCustomItem(ItemStack itemStack) {
      return this.findCustomStack(itemStack) != null;
   }

   ItemStack loadItem(String itemId) {
      if (itemId == null || itemId.trim().isEmpty()) {
         return null;
      }

      Object customStack = this.invokeStatic(this.getInstanceMethod, itemId);
      Object itemStack = this.invoke(customStack, this.getItemStackMethod);
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   String resolveId(ItemStack itemStack) {
      Object customStack = this.findCustomStack(itemStack);
      Object itemId = this.invoke(customStack, this.getNamespacedIdMethod);
      return itemId == null ? null : String.valueOf(itemId);
   }

   Class<? extends Event> getLoadEventClass() {
      return this.loadEventClass;
   }

   private Object findCustomStack(ItemStack itemStack) {
      if (!this.isAvailable() || itemStack == null) {
         return null;
      }
      return this.invokeStatic(this.byItemStackMethod, itemStack);
   }

   private Object invokeStatic(Method method, Object... args) {
      if (method == null) {
         return null;
      }
      try {
         return method.invoke(null, args);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
         return null;
      }
   }

   private Object invoke(Object target, Method method, Object... args) {
      if (target == null || method == null) {
         return null;
      }
      try {
         return method.invoke(target, args);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
         return null;
      }
   }

   private static Method findMethod(Class<?> owner, String[] candidates, Class<?>... parameterTypes) throws NoSuchMethodException {
      for (String candidate : candidates) {
         try {
            return owner.getMethod(candidate, parameterTypes);
         } catch (NoSuchMethodException ignored) {
         }
      }
      throw new NoSuchMethodException(owner.getName());
   }

   private static Class<?> loadClass(String className) throws ClassNotFoundException {
      try {
         return Class.forName(className);
      } catch (ClassNotFoundException exception) {
         if (Bukkit.getServer() == null) {
            throw exception;
         }
         Plugin plugin = Bukkit.getPluginManager().getPlugin(Constants.PLUGIN_ITEMSADDER);
         if (plugin == null) {
            throw exception;
         }
         return Class.forName(className, true, plugin.getClass().getClassLoader());
      }
   }

   @SuppressWarnings("unchecked")
   private static Class<? extends Event> loadEventClass() {
      try {
         Class<?> eventType = loadClass(LOAD_EVENT_CLASS);
         return Event.class.isAssignableFrom(eventType) ? (Class<? extends Event>)eventType : null;
      } catch (ReflectiveOperationException | LinkageError error) {
         return null;
      }
   }

   private static String describeFailure(Throwable error) {
      String message = error.getMessage();
      if (message == null || message.trim().isEmpty()) {
         return "ItemsAdder API is not available (" + error.getClass().getSimpleName() + ")";
      }
      return "ItemsAdder API is not available (" + error.getClass().getSimpleName() + ": " + message + ")";
   }
}
