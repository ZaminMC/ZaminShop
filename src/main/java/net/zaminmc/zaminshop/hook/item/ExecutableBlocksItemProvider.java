package net.zaminmc.zaminshop.hook.item;

import java.util.Optional;
import net.zaminmc.zaminshop.util.Constants;
import net.zaminmc.zaminshop.util.HookReflection;
import net.zaminmc.zaminshop.util.PluginUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class ExecutableBlocksItemProvider extends ItemProvider {
   private static final String API_CLASS = "com.ssomar.executableblocks.api.ExecutableBlocksAPI";
   private Object executableBlocksManager;

   public ExecutableBlocksItemProvider() {
      super("ExecutableBlocks");
      boolean apiCanBeRead = PluginUtils.isPluginEnabled(Constants.PLUGIN_EXECUTABLEBLOCKS);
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

      String blockId = itemConfig.getString("executableBlocks");
      if (blockId == null) {
         return null;
      }

      Object executableBlock = this.lookup(manager, blockId);
      Object itemStack = executableBlock == null ? null : HookReflection.invoke(executableBlock, "buildItem", new Class[]{Integer.TYPE, Optional.class}, 1, Optional.empty());
      return itemStack instanceof ItemStack ? (ItemStack)itemStack : null;
   }

   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      if (!this.isValidItem(configuredItem) || !this.isValidItem(playerItem)) {
         return true;
      }

      Object manager = this.manager();
      Object configuredExecutableBlock = this.lookup(manager, configuredItem);
      Object playerExecutableBlock = this.lookup(manager, playerItem);
      Object configuredId = HookReflection.invoke(configuredExecutableBlock, "getId");
      Object playerId = HookReflection.invoke(playerExecutableBlock, "getId");
      return configuredId != null && configuredId.equals(playerId);
   }

   @Override
   public String describeMaterial(ItemStack itemStack) {
      Object manager = this.manager();
      Object executableBlock = manager == null ? null : this.lookup(manager, itemStack);
      Object blockId = HookReflection.invoke(executableBlock, "getId");
      return blockId == null ? null : "executableblocks-" + String.valueOf(blockId);
   }

   private void hook() {
      Object loadedManager = HookReflection.invokeStatic(API_CLASS, "getExecutableBlocksManager", new Class[0]);
      this.executableBlocksManager = loadedManager;
      this.ready = loadedManager != null;
   }

   @Override
   public void refresh() {
      if (!this.ready && PluginUtils.isPluginEnabled(Constants.PLUGIN_EXECUTABLEBLOCKS)) {
         this.hook();
      }
   }

   private Object manager() {
      if (this.executableBlocksManager == null && PluginUtils.isPluginEnabled(Constants.PLUGIN_EXECUTABLEBLOCKS)) {
         this.hook();
      }
      return this.executableBlocksManager;
   }

   private Object lookup(Object manager, ItemStack itemStack) {
      return HookReflection.unwrapOptional(HookReflection.invoke(manager, "getExecutableBlock", new Class[]{ItemStack.class}, itemStack));
   }

   private Object lookup(Object manager, String blockId) {
      return HookReflection.unwrapOptional(HookReflection.invoke(manager, "getExecutableBlock", new Class[]{String.class}, blockId));
   }
}

