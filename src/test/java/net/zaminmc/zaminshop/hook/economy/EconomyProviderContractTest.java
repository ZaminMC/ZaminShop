package net.zaminmc.zaminshop.hook.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class EconomyProviderContractTest {
   private final Map<UUID, Double> balances = new HashMap<>();

   private Player player(double startingBalance) {
      Player player = org.mockito.Mockito.mock(Player.class);
      org.mockito.Mockito.when(player.getUniqueId()).thenReturn(UUID.randomUUID());
      this.balances.put(player.getUniqueId(), startingBalance);
      return player;
   }

   @Test
   void withdrawRoundsChargesUpForIntegerCurrencies() {
      EconomyProvider provider = new TestIntegerProvider(this.balances);
      Player player = this.player(10.0D);

      EconomyTransactionResult result = provider.withdraw(player, 2.5D);

      assertTrue(result.isSuccess(), result.getReason());
      assertEquals(7.0D, provider.getBalance(player), 0.0001D, "a 2.5 charge takes 3 whole units");
   }

   @Test
   void depositRoundsPayoutsDownForIntegerCurrencies() {
      EconomyProvider provider = new TestIntegerProvider(this.balances);
      Player player = this.player(10.0D);

      EconomyTransactionResult result = provider.deposit(player, 1.5D);

      assertTrue(result.isSuccess(), result.getReason());
      assertEquals(11.0D, provider.getBalance(player), 0.0001D, "a 1.5 payout grants 1 whole unit");
   }

   @Test
   void nearIntegerAmountsKeepTheirExactValue() {
      EconomyProvider provider = new TestIntegerProvider(this.balances);
      Player player = this.player(10.0D);

      provider.withdraw(player, 3.0D + 1.0E-9D);

      assertEquals(7.0D, provider.getBalance(player), 0.0001D, "float noise below the epsilon must not round up");
   }

   @Test
   void withdrawThatMovesNothingFails() {
      EconomyProvider provider = new NoOpProvider(this.balances);
      Player player = this.player(10.0D);

      EconomyTransactionResult result = provider.withdraw(player, 5.0D);

      assertFalse(result.isSuccess(), "a silently failed withdraw must not hand out items for free");
      assertEquals(10.0D, provider.getBalance(player), 0.0001D);
   }

   @Test
   void withdrawRejectsInsufficientBalance() {
      EconomyProvider provider = new TestIntegerProvider(this.balances);
      Player player = this.player(1.0D);

      EconomyTransactionResult result = provider.withdraw(player, 5.0D);

      assertFalse(result.isSuccess());
      assertEquals(1.0D, provider.getBalance(player), 0.0001D);
   }

   private static class TestIntegerProvider extends EconomyProvider {
      private final Map<UUID, Double> balances;

      private TestIntegerProvider(Map<UUID, Double> balances) {
         this.balances = balances;
      }

      @Override
      public String getName() {
         return "test";
      }

      @Override
      public double getBalance(Player player) {
         return this.balances.getOrDefault(player.getUniqueId(), 0.0D);
      }

      @Override
      protected void depositInternal(Player player, double amount) {
         this.balances.merge(player.getUniqueId(), (double) toWholeUnitAmount(amount, false), Double::sum);
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
         this.balances.merge(player.getUniqueId(), (double) -toWholeUnitAmount(amount, true), Double::sum);
      }
   }

   /** Simulates an internal API call that silently does nothing. */
   private static final class NoOpProvider extends TestIntegerProvider {
      private NoOpProvider(Map<UUID, Double> balances) {
         super(balances);
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
      }
   }
}
