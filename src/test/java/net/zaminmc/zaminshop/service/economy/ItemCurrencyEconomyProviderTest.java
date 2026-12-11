package net.zaminmc.zaminshop.service.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.service.economy.ItemCurrencyDefinition.Denomination;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.Test;

class ItemCurrencyEconomyProviderTest {
   @Test
   void withdrawsLargeDenominationAndReturnsExactChange() {
      InventoryFixture fixture = new InventoryFixture();
      fixture.contents[0] = stack(Material.EMERALD_BLOCK, 1);
      ItemCurrencyEconomyProvider provider = provider();

      EconomyTransactionResult result = provider.withdraw(fixture.player, 5.0D);

      assertTrue(result.isSuccess());
      assertEquals(4.0D, provider.getBalance(fixture.player));
      assertEquals(Material.EMERALD, fixture.contents[0].getType());
      assertEquals(4, fixture.contents[0].getAmount());
   }

   @Test
   void rejectsDepositWhenExactResultCannotFit() {
      InventoryFixture fixture = new InventoryFixture();
      fixture.contents[0] = stack(Material.EMERALD, 64);
      for (int slot = 1; slot < fixture.contents.length; slot++) {
         fixture.contents[slot] = stack(Material.DIRT, 64);
      }
      ItemCurrencyEconomyProvider provider = provider();

      EconomyTransactionResult result = provider.deposit(fixture.player, 1.0D);

      assertFalse(result.isSuccess());
      assertEquals(64.0D, provider.getBalance(fixture.player));
      assertEquals(64, fixture.contents[0].getAmount());
   }

   @Test
   void ignoresSimilarMaterialWithDifferentConfiguredMetadata() {
      ItemStack configuredCoin = stack(Material.EMERALD, 1, "named-coin");

      InventoryFixture fixture = new InventoryFixture();
      fixture.contents[0] = stack(Material.EMERALD, 12);
      ItemCurrencyDefinition definition = definition(
         "Coins",
         0,
         Collections.singletonList(new Denomination("coin", 1L, configuredCoin))
      );

      assertEquals(0.0D, new ItemCurrencyEconomyProvider(definition).getBalance(fixture.player));
   }

   @Test
   void restoresInventoryWhenCommitThrows() {
      InventoryFixture fixture = new InventoryFixture();
      fixture.contents[0] = stack(Material.EMERALD_BLOCK, 1);
      AtomicBoolean failOnce = new AtomicBoolean(true);
      doAnswer(invocation -> {
         int slot = invocation.getArgument(0);
         ItemStack item = invocation.getArgument(1);
         if (slot == 1 && failOnce.getAndSet(false)) {
            throw new IllegalStateException("simulated inventory failure");
         }
         fixture.contents[slot] = item == null ? null : item.clone();
         return null;
      }).when(fixture.inventory).setItem(anyInt(), org.mockito.ArgumentMatchers.nullable(ItemStack.class));

      EconomyTransactionResult result = provider().withdraw(fixture.player, 5.0D);

      assertFalse(result.isSuccess());
      assertEquals(Material.EMERALD_BLOCK, fixture.contents[0].getType());
      assertEquals(9.0D, provider().getBalance(fixture.player));
   }

   @Test
   void rejectsAmountsBelowConfiguredAtomicUnit() {
      ItemCurrencyDefinition definition = definition(
         "Coins",
         2,
         Collections.singletonList(new Denomination("cent", 1L, stack(Material.EMERALD, 1)))
      );
      InventoryFixture fixture = new InventoryFixture();
      ItemCurrencyEconomyProvider provider = new ItemCurrencyEconomyProvider(definition);

      assertFalse(provider.deposit(fixture.player, 0.001D).isSuccess());
      assertEquals(0.0D, provider.getBalance(fixture.player));
   }

   private static ItemCurrencyEconomyProvider provider() {
      ItemCurrencyDefinition definition = definition(
         "Emeralds",
         0,
         Arrays.asList(
            new Denomination("block", 9L, stack(Material.EMERALD_BLOCK, 1)),
            new Denomination("emerald", 1L, stack(Material.EMERALD, 1))
         )
      );
      return new ItemCurrencyEconomyProvider(definition);
   }

   private static ItemCurrencyDefinition definition(String displayName, int decimalPlaces, java.util.List<Denomination> denominations) {
      java.util.List<Denomination> sorted = new java.util.ArrayList<Denomination>(denominations);
      sorted.sort(java.util.Comparator.comparingLong(Denomination::getAtomicValue).reversed());
      return new ItemCurrencyDefinition(displayName, decimalPlaces, sorted);
   }

   private static ItemStack stack(Material material, int amount) {
      return stack(material, amount, "");
   }

   private static ItemStack stack(Material material, int amount, String identity) {
      return new TestItemStack(material, amount, identity);
   }

   private static final class InventoryFixture {
      private final ItemStack[] contents = new ItemStack[36];
      private final PlayerInventory inventory = mock(PlayerInventory.class);
      private final Player player = mock(Player.class);

      private InventoryFixture() {
         when(this.player.getInventory()).thenReturn(this.inventory);
         when(this.inventory.getItem(anyInt())).thenAnswer(invocation -> {
            ItemStack item = this.contents[invocation.getArgument(0)];
            return item == null ? null : item.clone();
         });
         doAnswer(invocation -> {
            int slot = invocation.getArgument(0);
            ItemStack item = invocation.getArgument(1);
            this.contents[slot] = item == null ? null : item.clone();
            return null;
         }).when(this.inventory).setItem(anyInt(), org.mockito.ArgumentMatchers.nullable(ItemStack.class));
      }
   }

   private static final class TestItemStack extends ItemStack {
      private Material material;
      private int amount;
      private final String identity;

      private TestItemStack(Material material, int amount, String identity) {
         this.material = material;
         this.amount = amount;
         this.identity = identity;
      }

      @Override
      public Material getType() {
         return this.material;
      }

      @Override
      public void setType(Material material) {
         this.material = material;
      }

      @Override
      public int getAmount() {
         return this.amount;
      }

      @Override
      public void setAmount(int amount) {
         this.amount = amount;
      }

      @Override
      public int getMaxStackSize() {
         return 64;
      }

      @Override
      public boolean isSimilar(ItemStack other) {
         return other instanceof TestItemStack
            && this.material == other.getType()
            && this.identity.equals(((TestItemStack)other).identity);
      }

      @Override
      public TestItemStack clone() {
         return new TestItemStack(this.material, this.amount, this.identity);
      }
   }
}
