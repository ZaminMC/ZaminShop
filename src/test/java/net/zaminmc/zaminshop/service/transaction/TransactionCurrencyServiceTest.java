package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

   @Test
   void depositWithoutProviderFailsWithoutTouchingAnything() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);

      EconomyTransactionResult result = currencyService.safeDeposit((EconomyProvider) null, player, 10.0D);

      assertFalse(result.isSuccess());
      assertEquals("economy provider is unavailable", result.getReason());
   }

   @Test
   void withdrawWithoutProviderFailsWithoutTouchingAnything() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);

      EconomyTransactionResult result = currencyService.safeWithdraw((EconomyProvider) null, player, 10.0D);

      assertFalse(result.isSuccess());
      assertEquals("economy provider is unavailable", result.getReason());
   }

   @Test
   void notReadyProviderFailsWithItsStatusExplanation() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);
      when(player.isOnline()).thenReturn(true);
      TrackingProvider provider = new TrackingProvider(EconomyProviderIds.VAULT);
      provider.ready = false;

      EconomyTransactionResult result = currencyService.safeWithdraw(provider, player, 10.0D);

      assertFalse(result.isSuccess());
      assertEquals("storage not ready", result.getReason(), "the provider's own status is surfaced to the audit log");
      assertEquals(0, provider.withdrawCalls);
   }

   @Test
   void offlinePlayerFailsBeforeTheProviderIsCalled() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);
      when(player.isOnline()).thenReturn(false);
      TrackingProvider provider = new TrackingProvider(EconomyProviderIds.VAULT);

      assertFalse(currencyService.safeDeposit(provider, player, 10.0D).isSuccess());
      assertFalse(currencyService.safeWithdraw(provider, player, 10.0D).isSuccess());
      assertFalse(currencyService.safeHas(provider, player, 10.0D));
      assertEquals(0, provider.depositCalls);
      assertEquals(0, provider.withdrawCalls);
   }

   @Test
   void providerExceptionsBecomeFailuresNotCrashes() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ShopTransactionService transactionService = mock(ShopTransactionService.class);
      when(transactionService.getPlugin()).thenReturn(plugin);
      TransactionCurrencyService currencyService = new TransactionCurrencyService(transactionService);
      Player player = mock(Player.class);
      when(player.isOnline()).thenReturn(true);
      TrackingProvider provider = new TrackingProvider(EconomyProviderIds.VAULT);
      provider.explode = true;
      provider.balance = 50.0D;

      EconomyTransactionResult deposit = currencyService.safeDeposit(provider, player, 10.0D);
      EconomyTransactionResult withdraw = currencyService.safeWithdraw(provider, player, 10.0D);

      assertFalse(deposit.isSuccess());
      assertEquals("deposit threw an exception", deposit.getReason(), "EconomyProvider wraps provider exceptions with a stable reason");
      assertNotNull(deposit.getError());
      assertFalse(withdraw.isSuccess());
      assertEquals("withdraw threw an exception", withdraw.getReason());

      TrackingProvider explodingHas = new TrackingProvider(EconomyProviderIds.VAULT) {
         @Override
         public boolean has(Player player, double amount) {
            throw new IllegalStateException("balance read exploded");
         }
      };
      assertFalse(currencyService.safeHas(explodingHas, player, 10.0D), "a throwing balance check must answer 'cannot afford'");
   }

   @Test
   void nullProviderResultIsTreatedAsFailure() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);
      when(player.isOnline()).thenReturn(true);
      NullResultProvider provider = new NullResultProvider();

      assertFalse(currencyService.safeDeposit(provider, player, 10.0D).isSuccess());
      assertFalse(currencyService.safeWithdraw(provider, player, 10.0D).isSuccess());
   }

   @Test
   void refundWithoutAnOriginalProviderFails() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);
      TransactionContext context = new TransactionContext("TX000000", player, null, null, 1);

      EconomyTransactionResult result = currencyService.safeRefundDeposit(context, player, 10.0D);

      assertFalse(result.isSuccess());
      assertEquals("original economy provider is unavailable", result.getReason());
   }

   @Test
   void failuresAgainstReadyProvidersAreMarkedRetryable() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player player = mock(Player.class);
      when(player.isOnline()).thenReturn(true);
      TrackingProvider provider = new TrackingProvider(EconomyProviderIds.VAULT);
      provider.explode = true;
      TransactionContext context = new TransactionContext("TX123456", player, null, null, 1);
      context.setCurrencyProviderId(EconomyProviderIds.VAULT);
      context.setEconomyProvider(provider);

      EconomyTransactionResult result = currencyService.safeDeposit(context, provider, player, 10.0D);

      provider.explode = false;
      EconomyTransactionResult success = currencyService.safeDeposit(context, provider, player, 0.0D);

      assertFalse(result.isSuccess());
      assertTrue(result.isRetryable(), "a transient failure against a ready provider can be retried");
      assertTrue(success.isSuccess());
      assertFalse(success.isRetryable(), "successes never carry the retry marker");
   }

   @Test
   void safeHasGuardsProviderReadinessAndPlayerPresence() {
      TransactionCurrencyService currencyService = new TransactionCurrencyService(mock(ShopTransactionService.class));
      Player online = mock(Player.class);
      when(online.isOnline()).thenReturn(true);
      TrackingProvider funded = new TrackingProvider(EconomyProviderIds.VAULT);
      funded.balance = 50.0D;
      TrackingProvider notReady = new TrackingProvider(EconomyProviderIds.VAULT);
      notReady.ready = false;
      notReady.balance = 50.0D;

      assertFalse(currencyService.safeHas(null, online, 10.0D));
      assertFalse(currencyService.safeHas(notReady, online, 10.0D), "an unready provider can never confirm a balance");
      assertFalse(currencyService.safeHas(funded, null, 10.0D));
      assertTrue(currencyService.safeHas(funded, online, 10.0D));
      assertFalse(currencyService.safeHas(funded, online, 51.0D));
   }

   private static final class NullResultProvider extends TrackingProvider {
      private NullResultProvider() {
         super(EconomyProviderIds.VAULT);
      }

      @Override
      protected void depositInternal(Player player, double amount) {
      }

      @Override
      public EconomyTransactionResult deposit(Player player, double amount) {
         return null;
      }

      @Override
      public EconomyTransactionResult withdraw(Player player, double amount) {
         return null;
      }
   }

   private static class TrackingProvider extends EconomyProvider {
      private final String id;
      private int depositCalls;
      private int withdrawCalls;
      private boolean ready = true;
      private boolean explode;
      private double balance;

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
      public boolean isReady() {
         return this.ready;
      }

      @Override
      public String explainStatus() {
         return this.ready ? "" : "storage not ready";
      }

      @Override
      public double getBalance(Player player) {
         return this.balance;
      }

      @Override
      protected void depositInternal(Player player, double amount) {
         this.depositCalls++;
         if (this.explode) {
            throw new IllegalStateException("provider blew up");
         }
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
         this.withdrawCalls++;
         if (this.explode) {
            throw new IllegalStateException("provider blew up");
         }
      }
   }
}
