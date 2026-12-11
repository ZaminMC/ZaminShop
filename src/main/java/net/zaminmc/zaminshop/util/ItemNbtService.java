package net.zaminmc.zaminshop.util;

import net.zaminmc.zaminshop.platform.nbt.NbtTagLoader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import de.tr7zw.changeme.nbtapi.NBTItem;

public final class ItemNbtService {
   private ItemNbtService() {
   }

   public static ItemStack applyConfiguredNbt(ConfigurationSection itemConfig, ItemStack itemStack) {
      ConfigurationSection nbtConfig = itemConfig.getConfigurationSection("nbt");
      if (nbtConfig == null) {
         return itemStack;
      }

      if (usesLegacyNbtApi()) {
         NBTItem nbtItem = new NBTItem(itemStack);
         NbtTagLoader.loadNbt(nbtItem, null, nbtConfig);
         return nbtItem.getItem();
      }

      NbtTagLoader.loadNbtSincev1_20_5(itemStack, nbtConfig);
      return itemStack;
   }

   public static ItemStack storeDynamicSkullOwner(ItemStack itemStack, String skullOwnerTemplate) {
      try {
         NBTItem nbtItem = new NBTItem(itemStack);
         nbtItem.setString(Constants.NBT_KEY_DYNAMIC_SKULL_OWNER, skullOwnerTemplate);
         return nbtItem.getItem();
      } catch (Exception ignored) {
         return itemStack;
      }
   }

   private static boolean usesLegacyNbtApi() {
      return !NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_21)
            && (!NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_20) || !NmsUtils.isNmsReleaseVersionAtLeast(4));
   }
}
