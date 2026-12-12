package net.zaminmc.zaminshop.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ItemComparisonServiceTest {
   @Test
   void rejectsUnexpectedPlayerMetadataWhenListingIsPlain() {
      ItemStack configured = mock(ItemStack.class);
      ItemStack playerItem = mock(ItemStack.class);
      when(configured.getType()).thenReturn(Material.STONE);
      when(playerItem.getType()).thenReturn(Material.STONE);
      when(configured.hasItemMeta()).thenReturn(false);
      when(playerItem.hasItemMeta()).thenReturn(true);
      when(playerItem.getItemMeta()).thenReturn(mock(ItemMeta.class));

      assertFalse(ItemComparisonService.compare(configured, playerItem, false, false, false, false));
   }

   @Test
   void rejectsCustomModelDataMismatchBeforeStackMerging() {
      ItemStack configured = metaItem();
      ItemStack playerItem = metaItem();
      ItemMeta configuredMeta = metaWithModelData(1234);
      ItemMeta playerMeta = metaWithModelData(5678);
      when(configured.getItemMeta()).thenReturn(configuredMeta);
      when(playerItem.getItemMeta()).thenReturn(playerMeta);

      assertFalse(ItemComparisonService.compare(configured, playerItem, false, true, true, true),
         "items differing only in custom model data must not merge or sell as the same stack");
   }

   @Test
   void rejectsItemsWhereOnlyOneCarriesCustomModelData() {
      ItemStack configured = metaItem();
      ItemStack playerItem = metaItem();
      ItemMeta configuredMeta = metaWithModelData(1234);
      ItemMeta playerMeta = metaWithModelData(null);
      when(configured.getItemMeta()).thenReturn(configuredMeta);
      when(playerItem.getItemMeta()).thenReturn(playerMeta);

      assertFalse(ItemComparisonService.compare(configured, playerItem, false, true, true, true));
   }

   private static ItemStack metaItem() {
      ItemStack item = mock(ItemStack.class);
      when(item.getType()).thenReturn(Material.STONE);
      when(item.getDurability()).thenReturn((short) 0);
      when(item.hasItemMeta()).thenReturn(true);
      return item;
   }

   private static ItemMeta metaWithModelData(Integer modelData) {
      ItemMeta meta = mock(ItemMeta.class);
      org.mockito.Mockito.when(meta.hasCustomModelData()).thenReturn(modelData != null);
      if (modelData != null) {
         org.mockito.Mockito.when(meta.getCustomModelData()).thenReturn(modelData);
      }
      return meta;
   }
}
