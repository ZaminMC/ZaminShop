package net.zaminmc.zaminshop.hook.item;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class SlimefunItemProvider extends ItemProvider {
   public SlimefunItemProvider() {
      super("Slimefun");
   }

   public boolean isValidItem(ItemStack itemStack) {
      return itemStack != null && SlimefunItem.getByItem(itemStack) != null;
   }

   public ItemStack loadItem(ConfigurationSection itemConfig) {
      String itemId = itemConfig.getString("slimefun");
      if (itemId == null) {
         return null;
      }

      SlimefunItem slimefunItem = SlimefunItem.getById(itemId);
      return slimefunItem == null ? null : slimefunItem.getItem().clone();
   }

   public boolean compare(ItemStack configuredItem, ItemStack playerItem) {
      if (!this.isValidItem(configuredItem) || !this.isValidItem(playerItem)) {
         return true;
      }

      SlimefunItem configuredSlimefunItem = SlimefunItem.getByItem(configuredItem);
      SlimefunItem playerSlimefunItem = SlimefunItem.getByItem(playerItem);
      return configuredSlimefunItem != null
            && playerSlimefunItem != null
            && configuredSlimefunItem.getId().equals(playerSlimefunItem.getId());
   }
}


