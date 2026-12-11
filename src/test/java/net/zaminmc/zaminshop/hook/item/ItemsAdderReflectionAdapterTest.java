package net.zaminmc.zaminshop.hook.item;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class ItemsAdderReflectionAdapterTest {
   @Test
   void staysUnavailableWithoutItemsAdderClasspath() {
      ItemsAdderReflectionAdapter adapter = new ItemsAdderReflectionAdapter();

      assertFalse(adapter.isAvailable());
      assertFalse(adapter.isRegistryReady());
      assertNull(adapter.loadItem("zamin:ruby"));
      assertNull(adapter.resolveId(new ItemStack(Material.STONE)));
      assertNull(adapter.getLoadEventClass());
      assertNotNull(adapter.getFailureReason());
   }
}
