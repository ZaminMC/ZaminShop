package net.zaminmc.zaminshop.hook.spawner.external.provider;

import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

public interface ExternalSpawnerProvider {
   String getName();

   ItemStack getSpawnerItem(EntityType entityType);

   EntityType getSpawnerEntityType(ItemStack itemStack);

   default boolean matchesName(String providerName) {
      return providerName != null && getName().equalsIgnoreCase(providerName);
   }
}


