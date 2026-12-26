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

   @Test
   void originalCurrencyProviderStaysFirstRegistered() {
      assertNull(this.context.getCurrencyProviderId());

      this.context.setCurrencyProviderId("essentials");
      this.context.setCurrencyProviderId("vault");

      assertEquals("vault", this.context.getCurrencyProviderId());
      assertEquals("essentials", this.context.getOriginalCurrencyProviderId(), "refunds must return to the currency the player was charged in");
   }

   @Test
   void timelineRecordsEveryStateTransition() {
      this.context.advanceTo(TransactionState.VALIDATING);
      this.context.advanceTo(TransactionState.LOCKED);
      this.context.advanceTo(TransactionState.VALIDATING);
      assertEquals(java.util.Arrays.asList(
            TransactionState.CREATED,
            TransactionState.VALIDATING,
            TransactionState.LOCKED,
            TransactionState.VALIDATING),
         this.context.getTimeline());
      assertEquals("[CREATED, VALIDATING, LOCKED, VALIDATING]", this.context.describeTimeline());
   }
}
