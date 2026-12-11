package net.zaminmc.zaminshop.service.transaction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionContextTest {
   private TransactionContext context;

   @BeforeEach
   void setUp() {
      Player player = mock(Player.class);
      when(player.getUniqueId()).thenReturn(java.util.UUID.randomUUID());
      this.context = new TransactionContext("TEST01", player, ShopManager.ShopAction.BUY, mock(ShopItem.class), 1);
   }

   @Test
   void keepsSnapshotAndPaidAmountForRollback() {
      ItemStack[] snapshot = { new ItemStack(Material.DIAMOND, 3), null, new ItemStack(Material.STICK) };

      this.context.setInventorySnapshot(snapshot);
      this.context.markMoneyPaid(12.5D);

      assertArrayEquals(snapshot, this.context.getInventorySnapshot());
      assertEquals(12.5D, this.context.getMoneyPaid(), 0.0D);
   }

   @Test
   void clearRollbackDataRemovesBothMarkers() {
      this.context.setInventorySnapshot(new ItemStack[] { new ItemStack(Material.DIAMOND) });
      this.context.markMoneyPaid(5.0D);

      this.context.clearRollbackData();

      assertNull(this.context.getInventorySnapshot());
      assertEquals(0.0D, this.context.getMoneyPaid(), 0.0D);
   }

   @Test
   void clearRollbackDataIsSafeWithoutRollbackState() {
      this.context.clearRollbackData();

      assertNull(this.context.getInventorySnapshot());
      assertEquals(0.0D, this.context.getMoneyPaid(), 0.0D);
   }

   @Test
   void originalProviderStaysFirstRegistered() {
      assertNull(this.context.getOriginalEconomyProvider());

      net.zaminmc.zaminshop.hook.economy.EconomyProvider first = mock(net.zaminmc.zaminshop.hook.economy.EconomyProvider.class);
      net.zaminmc.zaminshop.hook.economy.EconomyProvider second = mock(net.zaminmc.zaminshop.hook.economy.EconomyProvider.class);
      this.context.setEconomyProvider(first);
      this.context.setEconomyProvider(second);

      assertEquals(second, this.context.getEconomyProvider());
      assertEquals(first, this.context.getOriginalEconomyProvider());
   }
}
