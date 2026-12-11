package net.zaminmc.zaminshop.hook.item;

import java.util.Optional;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import net.zaminmc.zaminshop.util.PluginUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class ExecutableItemsItemProvider extends ItemProvider {
   private static final String API_CLASS = "com.ssomar.score.api.executableitems.ExecutableItemsAPI";
   private Object executableItemsManager;

   public ExecutableItemsItemProvider() {
      super("ExecutableItems");
      boolean apiCanBeRead = PluginUtils.isPluginEnabled(Constants.PLUGIN_EXECUTABLEITEMS);
      if (apiCanBeRead) {
         this.hook();
      } else {
         this.ready = false;
      }
   }

   public boolean isValidItem(ItemStack itemStack) {
      Object manager = this.manager();
      return itemStack != null
            && manager != null
            && this.lookup(manager, itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection itemConfig) {
      Object manager = this.manager();
      if (manager == null) {
         return null;
      }

      String itemId = itemConfig.getString("executableItems");
      if (itemId == null) {
         return null;
      }

      Object executableItem = this.lookup(manager, itemId);
      Object itemStack = executableItem == null ? null : HookReflection.invoke(executableItem, "buildItem", new Class[]{Integer.TYPE, Optional.class}, 1, Optional.empty());
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      if (!this.isValidItem(configuredItem) || !this.isValidItem(playerItem)) {
         return true;
      }

      Object manager = this.manager();
      Object configuredExecutableItem = this.lookup(manager, configuredItem);
      Object playerExecutableItem = this.lookup(manager, playerItem);
      Object configuredId = HookReflection.invoke(configuredExecutableItem, "getId");
      Object playerId = HookReflection.invoke(playerExecutableItem, "getId");
      return configuredId != null && configuredId.equals(playerId);
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      Object manager = this.manager();
      Object executableItem = manager == null ? null : this.lookup(manager, itemStack);
      Object itemId = HookReflection.invoke(executableItem, "getId");
      return itemId == null ? null : "executableitems-" + String.valueOf(itemId);
   }

   private void hook() {
      Object loadedManager = HookReflection.invokeStatic(API_CLASS, "getExecutableItemsManager", new Class[0]);
      this.executableItemsManager = loadedManager;
      this.ready = loadedManager != null;
   }

   @Override
   public void refresh() {
      if (!this.ready && PluginUtils.isPluginEnabled(Constants.PLUGIN_EXECUTABLEITEMS)) {
         this.hook();
      }
   }

   private Object manager() {
      if (this.executableItemsManager == null && PluginUtils.isPluginEnabled(Constants.PLUGIN_EXECUTABLEITEMS)) {
         this.hook();
      }
      return this.executableItemsManager;
   }

   private Object lookup(Object manager, ItemStack itemStack) {
      return HookReflection.unwrapOptional(HookReflection.invoke(manager, "getExecutableItem", new Class[]{ItemStack.class}, itemStack));
   }

   private Object lookup(Object manager, String itemId) {
      return HookReflection.unwrapOptional(HookReflection.invoke(manager, "getExecutableItem", new Class[]{String.class}, itemId));
   }
}

