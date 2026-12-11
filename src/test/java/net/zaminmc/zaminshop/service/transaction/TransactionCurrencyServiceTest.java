package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TransactionCurrencyServiceTest {
   @Test
   void refundUsesOriginalProviderContext() {
      ShopTransactionService transactionService = mock(ShopTransactionService.class);
      TransactionCurrencyService currencyService = new TransactionCurrencyService(transactionService);
      Player player = mock(Player.class);
      when(player.isOnline()).thenReturn(true);

      TrackingProvider original = new TrackingProvider(EconomyProviderIds.ESSENTIALS);
      TrackingProvider replacement = new TrackingProvider(EconomyProviderIds.VAULT);
      TransactionContext context = new TransactionContext("TX123456", player, null, null, 1);
      context.setCurrencyProviderId(EconomyProviderIds.ESSENTIALS);
      context.setEconomyProvider(original);
      context.setCurrencyProviderId(EconomyProviderIds.VAULT);
      context.setEconomyProvider(replacement);

      EconomyTransactionResult result = currencyService.safeRefundDeposit(context, player, 50.0D);

      assertTrue(result.isSuccess());
      assertEquals(1, original.depositCalls);
      assertEquals(0, replacement.depositCalls);
      assertEquals(EconomyProviderIds.ESSENTIALS, result.getProviderId());
      assertEquals(EconomyProviderIds.ESSENTIALS, result.getCurrencyId());
   }

   private static final class TrackingProvider extends EconomyProvider {
      private final String id;
      private int depositCalls;

      private TrackingProvider(String id) {
         this.id = id;
      }

      @Override
      public String getName() {
         return this.id;
      }

      @Override
      public String getId() {
         return this.id;
      }

      @Override
      public double getBalance(Player player) {
         return 0.0D;
      }

      @Override
      protected void depositInternal(Player player, double amount) {
         this.depositCalls++;
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
      }
   }
}
