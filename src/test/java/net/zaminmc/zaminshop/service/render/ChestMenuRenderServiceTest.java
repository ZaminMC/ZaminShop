package net.zaminmc.zaminshop.service.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.service.item.ItemManager;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.Test;

class ChestMenuRenderServiceTest {
   @Test
   void rendersExampleDoubleChestIntoStaticYaml() {
      ItemStack[] contents = new ItemStack[54];
      contents[5] = item(Material.GRASS_BLOCK, 1, (short)0, null, null);
      contents[7] = item(Material.DIRT, 1, (short)0, "&CDIRT", null);
      contents[9] = item(Material.DIAMOND_SWORD, 1, (short)0, "&c&lBLADE", Arrays.asList("&fThis is a blade", "&c&lThis Blade has second line too"));

      RenderResult result = new ChestMenuRenderService(manager()).render("Example Chest", contents, 54, true);

      assertEquals(
         "menu_title: \"Example Chest\"\n"
            + "rows: 6\n"
            + "\n"
            + "items:\n"
            + "  'GRASS_BLOCK':\n"
            + "    material: GRASS_BLOCK\n"
            + "    slot: 5\n"
            + "    display-name: \"Grass Block\"\n"
            + "\n"
            + "  'DIRT':\n"
            + "    material: DIRT\n"
            + "    slot: 7\n"
            + "    display-name: \"&CDIRT\"\n"
            + "\n"
            + "  'DIAMOND_SWORD':\n"
            + "    material: DIAMOND_SWORD\n"
            + "    slot: 9\n"
            + "    display-name: \"&c&lBLADE\"\n"
            + "    lore:\n"
            + "      - \"&fThis is a blade\"\n"
            + "      - \"&c&lThis Blade has second line too\"\n",
         result.getYaml()
      );
      assertEquals(6, result.getRenderedRows());
      assertEquals(3, result.getRenderedItems());
      assertTrue(result.getWarnings().isEmpty());
      assertFalse(result.getYaml().contains("open_command"));
      assertFalse(result.getYaml().contains("register_command"));
      assertFalse(result.getYaml().contains("click_actions"));
      assertFalse(result.getYaml().contains("type:"));
   }

   @Test
   void duplicateMaterialsGetUniqueKeys() {
      ItemStack[] contents = new ItemStack[27];
      contents[0] = item(Material.STONE, 1, (short)0, null, null);
      contents[12] = item(Material.STONE, 1, (short)0, null, null);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 27, true);

      assertTrue(result.getYaml().contains("  'STONE':"));
      assertTrue(result.getYaml().contains("  'STONE_12':"));
   }

   @Test
   void singleChestUsesThreeRows() {
      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", new ItemStack[27], 27, true);

      assertTrue(result.getYaml().contains("rows: 3"));
   }

   @Test
   void doubleChestUsesSixRowsWithoutTrimMarkers() {
      ItemStack[] contents = new ItemStack[54];
      contents[0] = item(Material.STONE, 1, (short)0, null, null);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertTrue(result.getYaml().contains("rows: 6"));
   }

   @Test
   void emptyChestRendersEmptyItemsMap() {
      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", new ItemStack[27], 27, true);

      assertEquals("menu_title: \"Rendered Menu\"\nrows: 3\n\nitems: {}\n", result.getYaml());
   }

   @Test
   void singleBarrierItemStillRendersNormally() {
      ItemStack[] contents = new ItemStack[27];
      contents[13] = item(Material.BARRIER, 1, (short)0, null, null);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 27, true);

      assertTrue(result.getYaml().contains("rows: 3"));
      assertTrue(result.getYaml().contains("  'BARRIER':"));
      assertTrue(result.getYaml().contains("    slot: 13"));
   }

   @Test
   void fullBottomBarrierRowTrimsDoubleChestToFiveRows() {
      ItemStack[] contents = new ItemStack[54];
      contents[0] = item(Material.STONE, 1, (short)0, null, null);
      fillBarrierRow(contents, 45, false);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertEquals(5, result.getRenderedRows());
      assertTrue(result.getYaml().contains("rows: 5"));
      assertFalse(result.getYaml().contains("slot: 45"));
   }

   @Test
   void fullMiddleBarrierRowTrimsAndRemapsSlotsBelowIt() {
      ItemStack[] contents = new ItemStack[54];
      contents[0] = item(Material.STONE, 1, (short)0, null, null);
      fillBarrierRow(contents, 9, false);
      contents[18] = item(Material.DIRT, 1, (short)0, null, null);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertEquals(5, result.getRenderedRows());
      assertTrue(result.getYaml().contains("  'DIRT':"));
      assertTrue(result.getYaml().contains("    slot: 9"));
      assertFalse(result.getYaml().contains("    slot: 18\n"));
   }

   @Test
   void multipleBarrierRowsTrimToRemainingRows() {
      ItemStack[] contents = new ItemStack[54];
      contents[0] = item(Material.STONE, 1, (short)0, null, null);
      fillBarrierRow(contents, 9, false);
      contents[18] = item(Material.DIRT, 1, (short)0, null, null);
      fillBarrierRow(contents, 27, false);
      fillBarrierRow(contents, 36, false);
      fillBarrierRow(contents, 45, false);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertEquals(2, result.getRenderedRows());
      assertTrue(result.getYaml().contains("rows: 2"));
      assertTrue(result.getYaml().contains("    slot: 9"));
   }

   @Test
   void allBarrierRowsFallbackToOneRowEmptyMenu() {
      ItemStack[] contents = new ItemStack[54];
      fillBarrierRow(contents, 0, false);
      fillBarrierRow(contents, 9, false);
      fillBarrierRow(contents, 18, false);
      fillBarrierRow(contents, 27, false);
      fillBarrierRow(contents, 36, false);
      fillBarrierRow(contents, 45, false);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertEquals("menu_title: \"Rendered Menu\"\nrows: 1\n\nitems: {}\n", result.getYaml());
   }

   @Test
   void customBarrierRowDoesNotTrim() {
      ItemStack[] contents = new ItemStack[54];
      fillBarrierRow(contents, 45, true);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertEquals(6, result.getRenderedRows());
      assertTrue(result.getYaml().contains("  'BARRIER':"));
   }

   @Test
   void disabledBarrierTrimKeepsBarrierRows() {
      ItemStack[] contents = new ItemStack[54];
      fillBarrierRow(contents, 45, false);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, false);

      assertEquals(6, result.getRenderedRows());
      assertTrue(result.getYaml().contains("  'BARRIER':"));
      assertTrue(result.getYaml().contains("    slot: 45"));
   }

   @Test
   void trimmedOutputKeepsSlotsInsideFinalMenuBounds() {
      ItemStack[] contents = new ItemStack[54];
      fillBarrierRow(contents, 9, false);
      fillBarrierRow(contents, 27, false);
      fillBarrierRow(contents, 45, false);
      contents[36] = item(Material.STONE, 1, (short)0, null, null);

      RenderResult result = new ChestMenuRenderService(manager()).render("Rendered Menu", contents, 54, true);

      assertEquals(3, result.getRenderedRows());
      assertTrue(result.getYaml().contains("    slot: 18"));
      assertFalse(result.getYaml().contains("    slot: 36"));
   }

   @Test
   void skipsSeparateCustomModelDataWhenMaterialAlreadyEncodesIt() {
      ItemManager manager = mock(ItemManager.class);
      ItemStack[] contents = new ItemStack[27];
      ItemStack crossbow = itemWithCustomModelData(Material.CROSSBOW, 65);
      contents[0] = crossbow;
      when(manager.describeMaterial(crossbow)).thenReturn("qa-crossbow:65");

      RenderResult result = new ChestMenuRenderService(manager).render("Rendered Menu", contents, 27, true);

      assertTrue(result.getYaml().contains("    material: qa-crossbow:65"));
      assertFalse(result.getYaml().contains("custom-model-data"));
   }

   private static ItemManager manager() {
      ItemManager manager = mock(ItemManager.class);
      when(manager.describeMaterial(org.mockito.ArgumentMatchers.any(ItemStack.class))).thenReturn(null);
      return manager;
   }

   private static ItemStack item(Material material, int amount, short durability, String displayName, List<String> lore) {
      ItemStack item = mock(ItemStack.class);
      when(item.getType()).thenReturn(material);
      when(item.getAmount()).thenReturn(amount);
      when(item.getDurability()).thenReturn(durability);

      if (displayName == null && (lore == null || lore.isEmpty())) {
         when(item.getItemMeta()).thenReturn(null);
         return item;
      }

      ItemMeta meta = mock(ItemMeta.class);
      when(item.getItemMeta()).thenReturn(meta);
      when(meta.hasDisplayName()).thenReturn(displayName != null);
      when(meta.getDisplayName()).thenReturn(displayName);
      when(meta.hasLore()).thenReturn(lore != null && !lore.isEmpty());
      when(meta.getLore()).thenReturn(lore == null ? Collections.<String>emptyList() : lore);
      when(meta.getEnchants()).thenReturn(Collections.<Enchantment, Integer>emptyMap());
      when(meta.getItemFlags()).thenReturn(Collections.<org.bukkit.inventory.ItemFlag>emptySet());
      return item;
   }

   private static void fillBarrierRow(ItemStack[] contents, int startSlot, boolean customName) {
      for (int slot = startSlot; slot < startSlot + 9; slot++) {
         contents[slot] = item(Material.BARRIER, 1, (short)0, customName && slot == startSlot ? "&cMarker" : null, null);
      }
   }

   private static ItemStack itemWithCustomModelData(Material material, int customModelData) {
      ItemStack item = mock(ItemStack.class);
      ItemMeta meta = mock(ItemMeta.class);
      when(item.getType()).thenReturn(material);
      when(item.getAmount()).thenReturn(1);
      when(item.getDurability()).thenReturn((short)0);
      when(item.getItemMeta()).thenReturn(meta);
      when(meta.hasDisplayName()).thenReturn(false);
      when(meta.hasLore()).thenReturn(false);
      when(meta.getLore()).thenReturn(Collections.<String>emptyList());
      when(meta.getEnchants()).thenReturn(Collections.<Enchantment, Integer>emptyMap());
      when(meta.getItemFlags()).thenReturn(Collections.<org.bukkit.inventory.ItemFlag>emptySet());
      when(meta.hasCustomModelData()).thenReturn(true);
      when(meta.getCustomModelData()).thenReturn(Integer.valueOf(customModelData));
      return item;
   }
}
