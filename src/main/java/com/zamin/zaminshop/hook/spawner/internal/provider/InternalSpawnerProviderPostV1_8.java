package com.zamin.zaminshop.hook.spawner.internal.provider;

import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import com.zamin.zaminshop.util.EntityTypeNameResolver;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import de.tr7zw.changeme.nbtapi.NBTCompound;
import de.tr7zw.changeme.nbtapi.NBTItem;

public class InternalSpawnerProviderPostV1_8 implements InternalSpawnerProvider {
   private static final String ZAMINSHOP_NBT_KEY = "ZaminShop";
   private static final String LEGACY_SHOPGUI_NBT_KEY = "ShopGui";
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
      if (nbtItem.hasKey(ZAMINSHOP_NBT_KEY)) {
         return nbtItem.getCompound(ZAMINSHOP_NBT_KEY);
      }
      if (nbtItem.hasKey(LEGACY_SHOPGUI_NBT_KEY)) {
         return nbtItem.getCompound(LEGACY_SHOPGUI_NBT_KEY);
      }
      return null;
   }
}


