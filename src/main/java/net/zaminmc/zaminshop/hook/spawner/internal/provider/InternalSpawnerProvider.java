package net.zaminmc.zaminshop.hook.spawner.internal.provider;

import net.zaminmc.zaminshop.exception.item.spawner.InvalidSpawnerEntityTypeException;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

public interface InternalSpawnerProvider {
   Material getSpawnerMaterial();

   ItemStack getSpawnerItem(EntityType entityType) throws InvalidSpawnerEntityTypeException;

   EntityType getEntityType(ItemStack itemStack);

   default boolean isSpawnerItem(ItemStack itemStack) {
      return itemStack != null && itemStack.getType() == getSpawnerMaterial();
   }
}


