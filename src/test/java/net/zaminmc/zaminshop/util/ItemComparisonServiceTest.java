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
}
