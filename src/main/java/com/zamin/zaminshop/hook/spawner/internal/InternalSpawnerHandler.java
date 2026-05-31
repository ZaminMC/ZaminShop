package com.zamin.zaminshop.hook.spawner.internal;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.hook.spawner.internal.provider.InternalSpawnerProvider;
import com.zamin.zaminshop.hook.spawner.internal.provider.InternalSpawnerProviderPostV1_8;
import com.zamin.zaminshop.hook.spawner.internal.provider.InternalSpawnerProviderPreV1_8;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.apache.commons.lang.WordUtils;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class InternalSpawnerHandler implements Listener {
   private InternalSpawnerProvider internalSpawnerProvider;

   public InternalSpawnerHandler(ZaminShopPlugin plugin) {
      this.initSpawnerInternalHandler();
      Bukkit.getPluginManager().registerEvents(this, plugin);
   }

   private void initSpawnerInternalHandler() {
      this.internalSpawnerProvider = createProviderForRuntime();
   }

   private InternalSpawnerProvider createProviderForRuntime() {
      return NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_8)
            ? new InternalSpawnerProviderPostV1_8()
            : new InternalSpawnerProviderPreV1_8();
   }

   public ItemStack getSpawnerItem(EntityType entityType) {
      ItemStack spawnerItem;
      try {
         spawnerItem = this.internalSpawnerProvider.getSpawnerItem(entityType);
      } catch (Exception exception) {
         return null;
      }

      return this.setSpawnerItemStackName(spawnerItem, entityType);
   }

   public EntityType getEntityType(ItemStack itemStack) {
      try {
         return this.internalSpawnerProvider.getEntityType(itemStack);
      } catch (Exception exception) {
         return null;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onBlockPlace(BlockPlaceEvent event) {
      ItemStack placedItem = event.getItemInHand();
      if (placedItem == null) {
         return;
      }

      EntityType entityType = this.getEntityType(placedItem);
      if (entityType == null || entityType == EntityType.UNKNOWN) {
         return;
      }

      Block placedBlock = event.getBlock();
      BlockState blockState = placedBlock.getState();
      CreatureSpawner spawner = (CreatureSpawner) blockState;
      spawner.setSpawnedType(entityType);
      blockState.update();
   }

   private ItemStack setSpawnerItemStackName(ItemStack spawnerItem, EntityType entityType) {
      ItemMeta itemMeta = spawnerItem.getItemMeta();
      itemMeta.setDisplayName(WordUtils.capitalizeFully(entityType.name().replace("_", " ")) + " Spawner");
      spawnerItem.setItemMeta(itemMeta);
      return spawnerItem;
   }
}


