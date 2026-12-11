package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.config.entry.ItemStackSizeLimitEntry;
import net.zaminmc.zaminshop.exception.item.InvalidMaterialException;
import net.zaminmc.zaminshop.exception.item.ItemLoadException;
import net.zaminmc.zaminshop.platform.item.ItemRuntimeSupport;
import net.zaminmc.zaminshop.platform.item.RuntimeMaterialMatcher;
import net.zaminmc.zaminshop.util.ConfigLog;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.util.LinkedHashSet;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

final class StackSizeLimitSettingsLoader {
   private StackSizeLimitSettingsLoader() {
   }

   static Set<ItemStackSizeLimitEntry> load(FileConfiguration guiConfiguration) {
      Set<ItemStackSizeLimitEntry> stackSizeLimits = new LinkedHashSet<ItemStackSizeLimitEntry>();
      if (guiConfiguration == null) {
         return stackSizeLimits;
      }

      if (guiConfiguration.getStringList("itemsStackSizeCappedAt16") != null) {
         for (String materialName : guiConfiguration.getStringList("itemsStackSizeCappedAt16")) {
            ItemStack itemStack;
            boolean comparePotion = false;

            try {
               itemStack = ItemUtils.loadSimpleItemStack(materialName);
            } catch (InvalidMaterialException exception) {
               ConfigLog.warn("itemsStackSizeCappedAt16." + materialName, exception.getMessage());
               continue;
            }

            if (usesPotionMetaComparison(itemStack)) {
               comparePotion = true;
            }

            stackSizeLimits.add(new ItemStackSizeLimitEntry(itemStack, 16, comparePotion));
         }
      }

      ConfigurationSection stackLimitSection = guiConfiguration.getConfigurationSection("itemStackSizeCappedAt");
      if (stackLimitSection == null) {
         return stackSizeLimits;
      }

      for (String entryId : stackLimitSection.getKeys(false)) {
         boolean comparePotion = false;
         ItemStack itemStack;

         try {
            itemStack = ItemUtils.loadItemStackFromConfig(stackLimitSection, entryId);
         } catch (ItemLoadException exception) {
            ConfigLog.warnItemLoad("itemStackSizeCappedAt." + entryId, exception);
            continue;
         }

         if (usesPotionMetaComparison(itemStack)) {
            comparePotion = true;
         }

         int limit = stackLimitSection.getInt(entryId + ".size");
         if (limit > 0) {
            stackSizeLimits.add(new ItemStackSizeLimitEntry(itemStack, limit, comparePotion));
         }
      }

      return stackSizeLimits;
   }

   private static boolean usesPotionMetaComparison(ItemStack itemStack) {
      if (itemStack == null || !ItemRuntimeSupport.current().supportsPotionMeta() || !itemStack.hasItemMeta()) {
         return false;
      }
      return RuntimeMaterialMatcher.isType(itemStack, "POTION", "LINGERING_POTION", "SPLASH_POTION");
   }
}
