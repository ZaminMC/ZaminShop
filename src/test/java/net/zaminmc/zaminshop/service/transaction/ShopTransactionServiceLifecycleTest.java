package net.zaminmc.zaminshop.service.transaction;

import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.event.ShopPostTransactionEvent;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult.ShopTransactionResultType;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.currency.CurrencyService;
import net.zaminmc.zaminshop.service.economy.EconomyProviderIds;
import net.zaminmc.zaminshop.service.notification.NotificationService;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Transaction lifecycle guarantees of {@link ShopTransactionService}: one
 * completion per transaction, locked execution, offline handling, emergency
 * rollback semantics and the refund-retry path.
 */
class ShopTransactionServiceLifecycleTest {
   private ZaminShopPlugin plugin;
   private Player player;
   private ShopItem shopItem;
   private Shop shop;
   private ShopTransactionService service;
   private MockedStatic<Bukkit> bukkit;
   private PluginManager pluginManager;
   private final List<Event> firedEvents = new ArrayList<Event>();
   private PlatformScheduler previousScheduler;

   @BeforeEach
   void setUp() throws Exception {
      Settings.transactionSafetyEnabled = true;
      Settings.transactionSafetyPerPlayerLock = true;
      Settings.transactionSafetyLockTimeoutMs = 5000L;
      Settings.transactionAuditEnabled = false;
      Settings.debug = false;
      Settings.transactionSafetyDebugFailures = false;
      Settings.currencySafetyEnabled = true;
      Settings.currencySafetyRejectPricesWithTooManyDecimals = true;
      Settings.currencySafetyNormalizePlayerBalancesForChecks = true;
      Settings.currencySafetyBlockNaNInfinity = true;
      Settings.currencySafetyDecimalPlaces = 2;
      Settings.currencySafetyMinimumTransactionValue = 0.01D;
      Settings.currencySafetyMaxTransactionValue = 1.0E12D;
      Settings.numberFormatEnableShortScale = false;
      Settings.numberFormatHideFraction = false;
      Settings.numberFormatDecimalSeparator = ".";
      Settings.numberFormatGroupingSeparator = ",";
      Settings.numberFormatMinimumIntegerDigits = 1;
      Settings.numberFormatMaximumIntegerDigits = 40;
      Settings.numberFormatMinimumFractionDigits = 0;
      Settings.numberFormatMaximumFractionDigits = 2;

      this.firedEvents.clear();
      this.installInlineScheduler();

      this.plugin = mock(ZaminShopPlugin.class);
      when(this.plugin.getNotificationService()).thenReturn(mock(NotificationService.class));
      when(this.plugin.getPlaceholderContextService()).thenReturn(null);
      when(this.plugin.getServerLoadMonitor()).thenReturn(null);
      when(this.plugin.getOverwatcherService()).thenReturn(null);
      when(this.plugin.getCurrencySelectionService()).thenReturn(null);
      when(this.plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("ShopTransactionServiceLifecycleTest"));

      this.pluginManager = mock(PluginManager.class);
      doAnswer(new Answer<Void>() {
         @Override
         public Void answer(InvocationOnMock invocation) {
            ShopTransactionServiceLifecycleTest.this.firedEvents.add(invocation.getArgument(0));
            return null;
         }
      }).when(this.pluginManager).callEvent(any(Event.class));

      Server server = mock(Server.class);
      when(server.getPluginManager()).thenReturn(this.pluginManager);
      this.bukkit = Mockito.mockStatic(Bukkit.class);
      this.bukkit.when(Bukkit::getServer).thenReturn(server);
      this.bukkit.when(Bukkit::getPluginManager).thenReturn(this.pluginManager);

      this.player = mock(Player.class);
      when(this.player.getUniqueId()).thenReturn(UUID.randomUUID());
      when(this.player.getName()).thenReturn("Zamin");
      when(this.player.isOnline()).thenReturn(true);
      PlayerInventory inventory = mock(PlayerInventory.class);
      when(this.player.getInventory()).thenReturn(inventory);

      this.shop = mock(Shop.class);
      when(this.shop.getId()).thenReturn("test-shop");
      this.shopItem = mock(ShopItem.class);
      when(this.shopItem.getId()).thenReturn("test-item");
      when(this.shopItem.getShop()).thenReturn(this.shop);
      when(this.shopItem.getBuyPrice()).thenReturn(5.0D);
      when(this.shopItem.getSellPrice()).thenReturn(2.5D);

      this.service = new ShopTransactionService(this.plugin);
   }

   @AfterEach
   void tearDown() throws Exception {
      this.bukkit.close();
      Field field = ZaminShopPlugin.class.getDeclaredField("scheduler");
      field.setAccessible(true);
      field.set(null, this.previousScheduler);
      this.previousScheduler = null;
   }

   /** Runs "next tick" tasks inline so refund retries are deterministic. */
   private void installInlineScheduler() throws Exception {
      Field field = ZaminShopPlugin.class.getDeclaredField("scheduler");
      field.setAccessible(true);
      this.previousScheduler = (PlatformScheduler) field.get(null);
      PlatformScheduler scheduler = mock(PlatformScheduler.class);
      when(scheduler.runNextTick(any())).thenAnswer(new Answer<CompletableFuture<Void>>() {
         @Override
         public CompletableFuture<Void> answer(InvocationOnMock invocation) {
            ((Consumer<?>) invocation.getArgument(0)).accept(null);
            return CompletableFuture.completedFuture(null);
         }
      });
      field.set(null, scheduler);
   }

   private long postTransactionEventCount() {
      long count = 0L;
      for (Event event : this.firedEvents) {
         if (event instanceof ShopPostTransactionEvent) {
            count++;
         }
      }
      return count;
   }

   @Test
   void preEventAmountOfZeroCompletesTheTransactionExactlyOnce() {
      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1,
         (context) -> this.service.requirePositiveAmount(context, 0, "pre-transaction test amount"));

      assertNotNull(result, "the guard returns the already-completed failure result");
      assertEquals(ShopTransactionResultType.FAILURE_CANCELLED, result.getResult());
      assertEquals(1L, this.postTransactionEventCount(), "exactly one completion: no duplicate post event");
      assertEquals(TransactionState.CANCELLED, result.getState());
   }

   @Test
   void preEventAmountGuardPassesPositiveAmountsThroughUntouched() {
      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1,
         (context) -> {
            assertNull(this.service.requirePositiveAmount(context, 4, "pre-transaction test amount"), "positive amounts continue the transaction");
            return this.service.completeTransaction(context, ShopTransactionResultType.SUCCESS);
         });

      assertEquals(ShopTransactionResultType.SUCCESS, result.getResult());
      assertEquals(1L, this.postTransactionEventCount());
   }

   @Test
   void secondTransactionWhileLockIsHeldIsRejectedWithoutExecuting() {
      assertTrue(this.service.getLockService().tryLock(this.player, "held-elsewhere"));

      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1,
         (context) -> this.service.completeTransaction(context, ShopTransactionResultType.SUCCESS));

      assertEquals(ShopTransactionResultType.FAILURE_LOCKED, result.getResult());
      assertEquals(1, result.getAmount(), "the requested amount stays on the context");
      assertEquals(1L, this.postTransactionEventCount());
   }

   @Test
   void offlinePlayerTransactionIsCancelledWithoutRunningTheExecutor() {
      when(this.player.isOnline()).thenReturn(false);

      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.SELL, this.shopItem, 2,
         (context) -> {
            throw new AssertionError("executor must not run for an offline player");
         });

      assertEquals(ShopTransactionResultType.FAILURE_CANCELLED, result.getResult());
      assertEquals(1L, this.postTransactionEventCount());
   }

   @Test
   void unexpectedHandlerErrorRollsBackInventoryAndRefundsToTheOriginalProvider() {
      TrackingProvider provider = new TrackingProvider();
      provider.balances.put(this.player.getUniqueId(), 100.0D);

      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1, (context) -> {
         context.setEconomyProvider(provider);
         context.setCurrencyProviderId(EconomyProviderIds.VAULT);
         // The handler already withdrew before the crash point.
         provider.withdraw(this.player, 30.0D);
         context.setInventorySnapshot(new ItemStack[] {new ItemStack(Material.DIAMOND)});
         context.markMoneyPaid(30.0D);
         throw new IllegalStateException("delivery exploded");
      });

      assertEquals(ShopTransactionResultType.FAILURE_ECONOMY_ERROR, result.getResult());
      assertEquals(100.0D, provider.balances.get(this.player.getUniqueId()), 0.0D, "the emergency rollback refunds the charged money");
      assertEquals(1, provider.depositCalls, "one refund deposit on the original provider");
      assertEquals(1, provider.withdrawCalls);
      assertEquals(1L, this.postTransactionEventCount());
   }

   @Test
   void completedDeliveryIsNotUndoneByALaterUnexpectedError() {
      TrackingProvider provider = new TrackingProvider();
      provider.balances.put(this.player.getUniqueId(), 100.0D);

      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1, (context) -> {
         context.setEconomyProvider(provider);
         provider.withdraw(this.player, 30.0D);
         context.markMoneyPaid(30.0D);
         context.setInventorySnapshot(new ItemStack[] {new ItemStack(Material.DIAMOND)});
         // Delivery completed: handlers clear the rollback markers.
         context.clearRollbackData();
         throw new IllegalStateException("statistics recording exploded after delivery");
      });

      assertEquals(ShopTransactionResultType.FAILURE_ECONOMY_ERROR, result.getResult());
      assertEquals(70.0D, provider.balances.get(this.player.getUniqueId()), 0.0D,
         "a crash after successful delivery must not refund an already completed trade");
      assertEquals(1, provider.withdrawCalls);
      assertEquals(0, provider.depositCalls);
   }

   @Test
   void failedRefundIsRetriedOnTheNextTick() {
      TrackingProvider provider = new TrackingProvider();
      provider.balances.put(this.player.getUniqueId(), 70.0D);
      provider.failNextDeposit = true;

      TransactionContext context = new TransactionContext("RETRY01", this.player, ShopManager.ShopAction.BUY, this.shopItem, 1);
      context.setEconomyProvider(provider);
      context.setCurrencyProviderId(EconomyProviderIds.VAULT);

      this.service.refundPaidMoneyWithRetry(context, this.player, 30.0D, "unit test refund");

      assertEquals(100.0D, provider.balances.get(this.player.getUniqueId()), 0.0D,
         "the first refund attempt fails, the inline next-tick retry succeeds");
      assertEquals(2, provider.depositCalls, "exactly one failed attempt plus one successful retry");
   }

   @Test
   void refundRetryForAnOfflinePlayerLogsTheOwedAmountInsteadOfCrediting() {
      TrackingProvider provider = new TrackingProvider();
      provider.balances.put(this.player.getUniqueId(), 100.0D);
      provider.failAllDeposits = true;

      TransactionContext context = new TransactionContext("RETRY02", this.player, ShopManager.ShopAction.BUY, this.shopItem, 1);
      context.setEconomyProvider(provider);
      context.setCurrencyProviderId(EconomyProviderIds.VAULT);
      when(this.player.isOnline()).thenReturn(false);

      this.service.refundPaidMoneyWithRetry(context, this.player, 30.0D, "unit test refund");

      assertEquals(100.0D, provider.balances.get(this.player.getUniqueId()), 0.0D);
      verify(this.plugin).severe(anyString());
   }

   @Test
   void lockIsAlwaysReleasedAfterTheTransactionFinishes() {
      ShopTransactionResult failure = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1,
         (context) -> {
            throw new IllegalStateException("boom inside the executor");
         });
      assertEquals(ShopTransactionResultType.FAILURE_ECONOMY_ERROR, failure.getResult());
      assertEquals(0, this.service.getLockService().getActiveLockCount(), "the finally block releases the lock even after an abort");

      ShopTransactionResult next = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1,
         (context) -> this.service.completeTransaction(context, ShopTransactionResultType.SUCCESS));
      assertEquals(ShopTransactionResultType.SUCCESS, next.getResult(), "the player can transact again immediately");
   }

   @Test
   void invalidPriceAbortsBeforeAnyEconomyCall() {
      TrackingProvider provider = new TrackingProvider();
      ShopTransactionResult result = this.service.executeLocked(this.player, ShopManager.ShopAction.BUY, this.shopItem, 1,
         (context) -> {
            context.setEconomyProvider(provider);
            // Mirrors the handler flow: the price is normalized before any economy call.
            CurrencyService.CurrencyValue priceValue = this.service.getPricingService()
               .normalizePrice(Double.NaN, context, ShopManager.ShopAction.BUY);
            if (!priceValue.isValid()) {
               return this.service.fail(context, ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid buy price");
            }
            return this.service.completeTransaction(context, ShopTransactionResultType.SUCCESS);
         });

      assertEquals(ShopTransactionResultType.FAILURE_PRICE_INVALID, result.getResult());
      assertEquals(0, provider.depositCalls, "no money moved");
      assertEquals(0, provider.withdrawCalls, "no money moved");
      assertEquals(1L, this.postTransactionEventCount());
   }

   @Test
   void executeLockedRecordsTheResolvedCurrencyOnTheContext() {
      final String[] observed = new String[1];
      this.service.executeLocked(this.player, ShopManager.ShopAction.SELL, this.shopItem, 1, (context) -> {
         observed[0] = context.getCurrencyProviderId();
         assertNull(context.getEconomyProvider(), "runtime-less test currency resolution leaves the provider unset");
         return this.service.completeTransaction(context, ShopTransactionResultType.SUCCESS);
      });

      assertEquals("", observed[0], "the legacy runtime-less resolution reports the empty provider id");
      assertEquals(0, this.service.getLockService().getActiveLockCount(), "lock must be released after the transaction");
   }

   /** Map-backed provider to observe deposit/withdraw calls deterministically. */
   private static final class TrackingProvider extends EconomyProvider {
      private final Map<UUID, Double> balances = new HashMap<UUID, Double>();
      private boolean failNextDeposit;
      private boolean failAllDeposits;
      private int depositCalls;
      private int withdrawCalls;

      @Override
      public String getName() {
         return "tracking";
      }

      @Override
      public String getId() {
         return EconomyProviderIds.VAULT;
      }

      @Override
      public double getBalance(Player player) {
         return this.balances.getOrDefault(player.getUniqueId(), 0.0D);
      }

      @Override
      protected void depositInternal(Player player, double amount) {
         this.depositCalls++;
         if (this.failNextDeposit) {
            this.failNextDeposit = false;
            throw new IllegalStateException("transient deposit failure");
         }
         if (this.failAllDeposits) {
            throw new IllegalStateException("permanent deposit failure");
         }
         this.balances.merge(player.getUniqueId(), amount, Double::sum);
      }

      @Override
      protected void withdrawInternal(Player player, double amount) {
         this.withdrawCalls++;
         this.balances.merge(player.getUniqueId(), -amount, Double::sum);
      }
   }
}
