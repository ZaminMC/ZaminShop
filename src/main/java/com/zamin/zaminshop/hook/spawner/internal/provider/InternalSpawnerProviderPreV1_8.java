package com.zamin.zaminshop.hook.spawner.internal.provider;

import com.zamin.zaminshop.exception.item.spawner.InvalidSpawnerEntityTypeException;
import com.zamin.zaminshop.util.EntityTypeNameResolver;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

public class InternalSpawnerProviderPreV1_8 implements InternalSpawnerProvider {
   private static final Map<EntityType, Short> ENTITY_IDS = new HashMap<>();
   private static final Map<Short, EntityType> ENTITY_TYPES = new HashMap<>();

   private static void loadEntityTypeIds() {
      register(EntityType.BAT, 65);
      register(EntityType.BLAZE, 61);
      register(EntityType.CAVE_SPIDER, 59);
      register(EntityType.CHICKEN, 93);
      register(EntityType.COW, 92);
      register(EntityType.CREEPER, 50);
      register(EntityType.ENDER_DRAGON, 63);
      register(EntityType.ENDERMAN, 58);
      register(EntityType.GHAST, 56);
      register(EntityType.GIANT, 53);
      register(EntityType.HORSE, 100);
      register(EntityType.IRON_GOLEM, 99);
      register(EntityType.MAGMA_CUBE, 62);
      register(EntityType.MUSHROOM_COW, 96);
      register(EntityType.OCELOT, 98);
      register(EntityType.PIG, 90);
      register("PIG_ZOMBIE", 57);
      register("ZOMBIFIED_PIGLIN", 57);
      register(EntityType.SHEEP, 91);
      register(EntityType.SILVERFISH, 60);
      register(EntityType.SKELETON, 51);
      register(EntityType.SLIME, 55);
      register(EntityType.SNOWMAN, 97);
      register(EntityType.SPIDER, 52);
      register(EntityType.SQUID, 94);
      register(EntityType.VILLAGER, 120);
      register(EntityType.WITCH, 66);
      register(EntityType.WITHER, 64);
      register(EntityType.WOLF, 95);
      register(EntityType.ZOMBIE, 54);
   }

   private static void register(EntityType entityType, int rawEntityId) {
      short id = (short) rawEntityId;
      ENTITY_IDS.put(entityType, id);
      ENTITY_TYPES.put(id, entityType);
   }

   private static void register(String entityTypeName, int rawEntityId) {
      EntityType entityType = EntityTypeNameResolver.resolve(entityTypeName);
      if (entityType != null) {
         register(entityType, rawEntityId);
      }
   }

   public ItemStack getSpawnerItem(EntityType entityType) {
      Short entityId = ENTITY_IDS.get(entityType);
      if (entityId == null) {
         throw new InvalidSpawnerEntityTypeException();
      }

      return new ItemStack(this.getSpawnerMaterial(), 1, entityId);
   }

   public EntityType getEntityType(ItemStack itemStack) {
      if (itemStack == null || itemStack.getType() != this.getSpawnerMaterial()) {
         return EntityType.UNKNOWN;
      }

      EntityType entityType = ENTITY_TYPES.get(itemStack.getDurability());
      return entityType == null ? EntityType.UNKNOWN : entityType;
   }

   public Material getSpawnerMaterial() {
      return Material.getMaterial("MOB_SPAWNER");
   }

   static {
      loadEntityTypeIds();
   }
}


