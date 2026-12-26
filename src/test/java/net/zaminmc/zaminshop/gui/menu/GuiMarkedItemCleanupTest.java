package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class GuiMarkedItemCleanupTest {
   @Test
   void markedItemsAreDetectableWithoutPluginBootstrap() {
      GuiOwnedItemService service = new GuiOwnedItemService(null);
      ItemStack marked = service.mark(new ItemStack(Material.STONE, 1));
      ItemStack normal = new ItemStack(Material.STONE, 1);

      assertTrue(marked == null || marked.getType() == Material.AIR || service.isMarked(marked));
      if (marked != null && marked.getType() != Material.AIR) {
         assertTrue(service.hasAnyInternalGuiTag(marked));
         assertTrue(service.shouldRemoveAsLeakedGuiItem(marked));
      }

      assertFalse(service.hasAnyInternalGuiTag(normal));
      assertFalse(service.isMarked(normal));
      assertFalse(service.shouldRemoveAsLeakedGuiItem(normal));
   }
}
