package net.zaminmc.zaminshop.hook.spawner.internal.provider;

import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import net.zaminmc.zaminshop.util.EntityTypeNameResolver;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NBTItem;

public class InternalSpawnerProviderPostV1_8 implements InternalSpawnerProvider {
   private static final String ZAMINSHOP_NBT_KEY = "ZaminShop";
   private static final String ENTITY_ID_KEY = "EntityId";

   public ItemStack getSpawnerItem(EntityType entityType) {
      ItemStack spawner = new ItemStack(this.getSpawnerMaterial(), 1);
      NBTItem nbtItem = new NBTItem(spawner);
      nbtItem.addCompound(ZAMINSHOP_NBT_KEY);
      NBTCompound zaminData = nbtItem.getCompound(ZAMINSHOP_NBT_KEY);
      zaminData.setString(ENTITY_ID_KEY, entityType.name().toLowerCase());
      return nbtItem.getItem();
   }

   public EntityType getEntityType(ItemStack itemStack) {
      if (itemStack == null || itemStack.getType() == Material.AIR) {
         return EntityType.UNKNOWN;
      }

      NBTItem nbtItem = new NBTItem(itemStack);
      NBTCompound data = getSpawnerData(nbtItem);
      if (data == null) {
         return EntityType.UNKNOWN;
      }

      String entityId = data.getString(ENTITY_ID_KEY);
      if (entityId == null || entityId.trim().isEmpty()) {
         return EntityType.UNKNOWN;
      }

      EntityType entityType = EntityTypeNameResolver.resolve(entityId);
      return entityType == null ? EntityType.UNKNOWN : entityType;
   }

   public Material getSpawnerMaterial() {
      String materialName = NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_13) ? "SPAWNER" : "MOB_SPAWNER";
      return Material.getMaterial(materialName);
   }

   private NBTCompound getSpawnerData(NBTItem nbtItem) {
      return nbtItem.hasKey(ZAMINSHOP_NBT_KEY) ? nbtItem.getCompound(ZAMINSHOP_NBT_KEY) : null;
   }
}


