package net.zaminmc.zaminshop.service.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;

class ItemLookupServiceTest {
   @Test
   void usesCustomProviderMaterialWhenAvailable() {
      ItemManager itemManager = mock(ItemManager.class);
      ItemStack itemStack = mock(ItemStack.class);
      when(itemManager.describeMaterial(itemStack)).thenReturn("itemsadder-zaminshop:coin");
      when(itemStack.getItemMeta()).thenReturn(null);

      List<String> lines = new ItemLookupService(itemManager).format(itemStack);

      assertEquals("material: itemsadder-zaminshop:coin", lines.get(0));
   }

   @Test
   void fallsBackToVanillaMaterialName() {
      ItemManager itemManager = mock(ItemManager.class);
      ItemStack itemStack = mock(ItemStack.class);
      when(itemManager.describeMaterial(itemStack)).thenReturn(null);
      when(itemStack.getType()).thenReturn(Material.STONE);
      when(itemStack.hasItemMeta()).thenReturn(false);

      List<String> lines = new ItemLookupService(itemManager).format(itemStack);

      assertEquals("material: STONE", lines.get(0));
   }

   @Test
   void includesCustomModelDataWhenAvailable() {
      ItemManager itemManager = mock(ItemManager.class);
      ItemStack itemStack = mock(ItemStack.class);
      ItemMeta itemMeta = mock(ItemMeta.class);
      when(itemManager.describeMaterial(itemStack)).thenReturn(null);
      when(itemStack.getType()).thenReturn(Material.STONE);
      when(itemStack.hasItemMeta()).thenReturn(true);
      when(itemStack.getItemMeta()).thenReturn(itemMeta);
      when(itemMeta.hasCustomModelData()).thenReturn(true);
      when(itemMeta.getCustomModelData()).thenReturn(Integer.valueOf(123));

      List<String> lines = new ItemLookupService(itemManager).format(itemStack);

      assertEquals("material: STONE", lines.get(0));
      assertEquals("custom-model-data: 123", lines.get(1));
   }

   @Test
   void doesNotDuplicateCustomModelDataWhenMaterialDirectiveAlreadyIncludesIt() {
      ItemManager itemManager = mock(ItemManager.class);
      ItemStack itemStack = mock(ItemStack.class);
      ItemMeta itemMeta = mock(ItemMeta.class);
      when(itemManager.describeMaterial(itemStack)).thenReturn("qa-crossbow:65");
      when(itemStack.getItemMeta()).thenReturn(itemMeta);
      when(itemMeta.hasCustomModelData()).thenReturn(true);
      when(itemMeta.getCustomModelData()).thenReturn(Integer.valueOf(65));

      List<String> lines = new ItemLookupService(itemManager).format(itemStack);

      assertEquals(1, lines.size());
      assertEquals("material: qa-crossbow:65", lines.get(0));
   }
}
