package net.zaminmc.zaminshop.feature.shop.item;

import net.zaminmc.zaminshop.feature.shop.Shop;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class ShopItemTest {
   @Test
   void itemMaxStackSizeRespectsConfiguredCap() {
      ShopItem item = new ShopItem(mock(Shop.class), "stone", ShopItemType.ITEM, new ItemStack(Material.STONE, 1), false, false, 1, 10.0D, 5.0D, 1);
      item.setItemStackSizeCappedAt(16);

      assertEquals(16, item.getMaxStackSize());
   }

   @Test
   void commandMaxStackSizeFallsBackToDefaultWhenLimitIsNotConfigured() {
      ShopItem item = new ShopItem(mock(Shop.class), "command", ShopItemType.COMMAND);
      item.setCommandsLimit(0);

      assertEquals(64, item.getMaxStackSize());
   }
}
