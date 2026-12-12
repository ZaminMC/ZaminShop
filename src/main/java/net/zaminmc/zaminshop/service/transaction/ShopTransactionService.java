package net.zaminmc.zaminshop.service.transaction;

import java.util.UUID;
import java.util.logging.Level;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.event.ShopPostTransactionEvent;
import net.zaminmc.zaminshop.event.ShopPreTransactionEvent;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import com.tcoded.folialib.impl.PlatformScheduler;
import net.zaminmc.zaminshop.service.currency.CurrencyService;
import net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue;
import net.zaminmc.zaminshop.service.currency.CurrencyResolutionService;
import net.zaminmc.zaminshop.service.currency.CurrencyResolutionService.ResolvedCurrency;
import net.zaminmc.zaminshop.security.permission.PermissionManager;
import net.zaminmc.zaminshop.service.limit.SellLimitCheckResult;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.suspicious.SuspiciousCheckResult;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopTransactionService {
   private final ZaminShopPlugin main;
   private final PlatformScheduler scheduler;
   private final TransactionLockService lockService;
   private final TransactionAuditLogger auditLogger;
   private final CurrencyResolutionService currencyResolver;
   private final TransactionPricingService pricingService;
   private final TransactionCurrencyService currencyService;
   private final TransactionInventoryService inventoryService;
   private final TransactionValidationService validationService;
   private final TransactionAuditService auditService;
   private final BuyTransactionHandler buyTransactionHandler;
   private final SellTransactionHandler sellTransactionHandler;
   private final SellAllTransactionHandler sellAllTransactionHandler;
   private final CommandPurchaseHandler commandPurchaseHandler;
   private final PermissionPurchaseHandler permissionPurchaseHandler;
   private final EnchantPurchaseHandler enchantPurchaseHandler;

   public ShopTransactionService(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
      this.lockService = new TransactionLockService();
      this.auditLogger = new TransactionAuditLogger(plugin);
      this.currencyResolver = new CurrencyResolutionService(plugin);
      this.pricingService = new TransactionPricingService(this, this.currencyResolver);
      this.currencyService = new TransactionCurrencyService(this);
      this.inventoryService = new TransactionInventoryService();
      this.validationService = new TransactionValidationService(this);
      this.auditService = new TransactionAuditService(this);
      this.buyTransactionHandler = new BuyTransactionHandler(this);
      this.sellTransactionHandler = new SellTransactionHandler(this);
      this.sellAllTransactionHandler = new SellAllTransactionHandler(this);
      this.commandPurchaseHandler = new CommandPurchaseHandler(this);
      this.permissionPurchaseHandler = new PermissionPurchaseHandler(this);
      this.enchantPurchaseHandler = new EnchantPurchaseHandler(this);
   }

   public TransactionLockService getLockService() {
      return this.lockService;
   }

   ZaminShopPlugin getPlugin() {
      return this.main;
   }

   TransactionPricingService getPricingService() {
      return this.pricingService;
   }

   public ShopTransactionResult handleItemBuy(Player player, ShopItem shopItem, int amount, boolean notifyPlayer) {
      return this.handleItemBuy(player, shopItem, amount, notifyPlayer, true);
   }

   /**
    * Executes an item purchase with independent success and routine failure
    * notification policies.
    *
    * @param player transaction owner
    * @param shopItem item definition
    * @param amount requested quantity
    * @param notifySuccess whether successful purchase feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @return completed transaction result
    */
   public ShopTransactionResult handleItemBuy(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.buyTransactionHandler.handle(player, shopItem, amount, notifySuccess, notifyFailure);
   }

   public ShopTransactionResult handleItemSell(Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      return this.handleItemSell(player, shopItem, amount, notifyPlayer, true, logTransaction);
   }

   /**
    * Executes an item sale with independent success and routine failure
    * notification policies.
    *
    * @param player transaction owner
    * @param shopItem item definition
    * @param amount requested quantity
    * @param notifySuccess whether successful sale feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @param logTransaction whether the sale is written to the transaction log
    * @return completed transaction result
    */
   public ShopTransactionResult handleItemSell(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      return this.sellTransactionHandler.handle(player, shopItem, amount, notifySuccess, notifyFailure, logTransaction);
   }

   public ShopTransactionResult handleItemSellFromContainer(Player player, ShopItem shopItem, ItemStack sourceStack, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      return this.sellTransactionHandler.handleContainerStack(player, shopItem, sourceStack, amount, notifySuccess, notifyFailure, logTransaction);
   }

   public ShopTransactionResult handleItemSellHand(Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      return this.executeLocked(player, ShopManager.ShopAction.SELL, shopItem, amount, (context) -> this.doHandleItemSellHand(context, player, shopItem, amount, notifyPlayer, logTransaction));
   }

   public ShopTransactionResult handleItemSellAll(Player player, ShopItem shopItem, boolean notifyPlayer) {
      return this.handleItemSellAll(player, shopItem, notifyPlayer, true);
   }

   /**
    * Executes a sell-all transaction with separate success and routine failure
    * notification policies for GUI feedback callers.
    *
    * @param player transaction owner
    * @param shopItem item definition
    * @param notifySuccess whether successful sale feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @return completed transaction result
    */
   public ShopTransactionResult handleItemSellAll(Player player, ShopItem shopItem, boolean notifySuccess, boolean notifyFailure) {
      return this.sellAllTransactionHandler.handle(player, shopItem, notifySuccess, notifyFailure);
   }

   public ShopTransactionResult handleCommandBuy(Player player, ShopItem shopItem, int amount, boolean notifyPlayer) {
      return this.handleCommandBuy(player, shopItem, amount, notifyPlayer, true);
   }

   /**
    * Executes a command purchase with independent success and routine failure
    * notification policies.
    *
    * @param player transaction owner
    * @param shopItem command item definition
    * @param amount requested quantity
    * @param notifySuccess whether successful purchase feedback is sent
    * @param notifyFailure whether routine failure feedback is sent
    * @return completed transaction result
    */
   public ShopTransactionResult handleCommandBuy(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.commandPurchaseHandler.handle(player, shopItem, amount, notifySuccess, notifyFailure);
   }

   public ShopTransactionResult handleEnchantmentBuy(Player player, ShopItem shopItem) {
      return this.enchantPurchaseHandler.handle(player, shopItem);
   }

   public ShopTransactionResult handlePermissionBuy(Player player, ShopItem shopItem) {
      return this.permissionPurchaseHandler.handle(player, shopItem);
   }

   String formatShopItemName(ShopItem shopItem, ItemStack fallback, Player player) {
      if (shopItem != null) {
         ItemStack referenceItem = shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder();
         if (referenceItem != null) {
            return ItemUtils.formatItemName(referenceItem, player);
         }
      }

      return ItemUtils.formatItemName(fallback, player);
   }

   String transactionLogMessage(String key, Object... replacements) {
      return this.main.getLanguageManager().get("LOG.TRANSACTION." + key, replacements);
   }

   String messagePrefix() {
      return this.main.getLanguageManager() == null ? Lang.PREFIX.getDefaultValue() : this.main.getLanguageManager().getPrefix();
   }

   ShopTransactionResult executeLocked(Player player, ShopManager.ShopAction action, ShopItem shopItem, int amount, TransactionExecutor executor) {
      String transactionId = this.nextTransactionId();
      TransactionContext context = new TransactionContext(transactionId, player, action, shopItem, amount);
      this.auditService.updatePlaceholderContext(context);
      if (player == null || !player.isOnline()) {
         context.setFailureReason("player is offline");
         context.advanceTo(TransactionState.CANCELLED);
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      } else if (!this.lockService.tryLock(player, transactionId)) {
         if (Settings.transactionSafetyDebugFailures) {
            this.main.warning(Lang.WARN_TRANSACTION_LOCK_BLOCKED.format("%player%", player.getName(), "%action%", String.valueOf(action)));
         }

         this.notice(player, NotificationKey.TRANSACTION_BUSY, Lang.MSG_ERROR.toMsg());
         context.setFailureReason("player already has an active transaction lock");
         context.advanceTo(TransactionState.CANCELLED);
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_LOCKED);
      } else {
         try {
            if (this.main.getServerLoadMonitor() != null && this.main.getServerLoadMonitor().shouldPauseTransactions()) {
               double tps = this.main.getServerLoadMonitor().getRecentTps();
               context.setFailureReason("server TPS is below the transaction threshold");
               context.advanceTo(TransactionState.CANCELLED);
               this.notice(player, NotificationKey.TRANSACTION_LOW_TPS,
                  Lang.MSG_TRANSACTION_LOW_TPS.toMsg()
                     .replace("%tps%", String.format(java.util.Locale.ROOT, "%.2f", tps))
                     .replace("%minimum%", String.format(java.util.Locale.ROOT, "%.2f", Settings.transactionSafetyMinimumTps))
               );
               return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
            }

            if (this.main.getOverwatcherService() != null && this.main.getOverwatcherService().isItemBlocked(shopItem)) {
               net.zaminmc.zaminshop.service.overwatcher.OverwatcherFinding finding = this.main.getOverwatcherService().getItemBlocker(shopItem);
               String findingId = finding == null ? "unknown" : finding.getFindingId();
               if (this.main.getPlaceholderContextService() != null) {
                  this.main.getPlaceholderContextService().setPlayerValue(player, "findingId", findingId);
                  this.main.getPlaceholderContextService().setPlayerValue(player, "reason", finding == null ? "" : finding.getReason());
               }

               if (PermissionManager.hasPermission(player, "zaminshop.admin.*")) {
                  this.notice(player, NotificationKey.OVERWATCHER_BLOCKED, Lang.MSG_OVERWATCHER_BLOCKED_ITEM.toMsg().replace("%findingId%", findingId));
               } else if (action == ShopManager.ShopAction.SELL) {
                  this.notice(player, NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_ITEM_CANNOTSELL.toMsg());
               } else {
                  this.notice(player, NotificationKey.ITEM_CANNOT_BUY, Lang.MSG_ITEM_CANNOTBUY.toMsg());
               }

               context.setFailureReason("Unsafe price configuration blocked item " + findingId);
               context.advanceTo(TransactionState.CANCELLED);
               return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_OVERWATCHER_BLOCKED);
            }

            String requestedProvider = this.main.getCurrencySelectionService() == null
               ? null
               : this.main.getCurrencySelectionService().getSelectedProvider(player, shopItem, action);
            ResolvedCurrency currency = this.currencyResolver.resolve(shopItem, action, requestedProvider);
            if (currency == null) {
               context.setFailureReason("no enabled currency provider has a price for this action");
               context.advanceTo(TransactionState.CANCELLED);
               return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID);
            }
            context.setCurrencyProviderId(currency.getProviderId());
            context.setEconomyProvider(currency.getProvider());
            this.updateCurrencyPlaceholderContext(context);

            context.advanceTo(TransactionState.VALIDATING);
            context.advanceTo(TransactionState.LOCKED);
            try {
               return executor.execute(context);
            } catch (Throwable error) {
               // An exception escaping a handler must never reach the click pipeline
               // with a half-applied transaction. Handlers register their snapshot and
               // charged amount on the context, so the rollback below can undo both.
               return this.rollbackAbortedTransaction(context, error);
            }
         } finally {
            if (this.main.getCurrencySelectionService() != null) {
               this.main.getCurrencySelectionService().transactionFinished(player);
            }
            this.lockService.unlock(player, transactionId);
         }
      }
   }

   /**
    * Undoes whatever a crashed handler left behind and reports the transaction as
    * failed instead of throwing into menu/click code. Only mutates player state
    * the handlers explicitly registered on the context, so a crash after successful
    * delivery cannot take delivered items or paid-out money back.
    */
   private ShopTransactionResult rollbackAbortedTransaction(TransactionContext context, Throwable error) {
      Player player = context.getPlayer();
      ItemStack[] snapshot = context.getInventorySnapshot();
      if (snapshot != null && player != null) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         try {
            InventoryUtils.restoreInventoryContents(player, snapshot);
         } catch (Throwable restoreError) {
            this.main.getLogger().log(Level.SEVERE, "Transaction " + context.getTransactionId() + " inventory restore failed.", restoreError);
         }
         context.advanceTo(TransactionState.ROLLED_BACK);
      }

      double paid = context.getMoneyPaid();
      if (paid > 0.0D && player != null) {
         this.refundPaidMoneyWithRetry(context, player, paid, "aborted transaction " + context.getTransactionId());
      }

      this.main.severe("Transaction " + context.getTransactionId() + " (" + context.getAction() + ") aborted by an unexpected error"
         + (snapshot != null ? "; inventory was restored" : "")
         + (paid > 0.0D ? "; charged " + this.formatPrice(context, paid) + " was refunded" : "")
         + ". Timeline: " + context.describeTimeline());
      this.main.getLogger().log(Level.SEVERE, "Transaction " + context.getTransactionId() + " unexpected failure.", error);
      context.setFailureReason("unexpected error: " + error);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR);
   }

   /**
    * Refunds money the transaction already charged and retries once on the next
    * tick when the provider fails. Providers can fail transiently right after a
    * successful withdraw of the same account; one delayed retry resolves most of
    * those, and what survives gets a severe log with the owed amount so admins
    * can compensate.
    */
   void refundPaidMoneyWithRetry(TransactionContext context, Player player, double paid, String scenario) {
      EconomyTransactionResult refund = this.safeRefundDeposit(context, player, paid);
      if (refund.isSuccess()) {
         return;
      }

      String transactionId = context.getTransactionId();
      this.scheduler.runNextTick((task) -> {
         if (!player.isOnline()) {
            this.main.severe("Refund owed after " + scenario + " " + transactionId
               + ": " + paid + " to " + player.getName() + " (" + player.getUniqueId() + "). Player is offline.");
            return;
         }

         EconomyTransactionResult retry = this.safeRefundDeposit(context, player, paid);
         if (!retry.isSuccess()) {
            this.logEconomyFailure(context, retry, "refund retry failed after " + scenario + " " + transactionId);
         }
      });
   }

   ShopTransactionResult doHandleItemBuy(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.buyTransactionHandler.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure);
   }

   ShopTransactionResult doHandleItemSell(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      return this.sellTransactionHandler.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure, logTransaction);
   }

   ShopTransactionResult doHandleItemSellHand(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      itemStack.setAmount(amount);
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(this.resolvePrice(context, player, amount), context, ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell-hand price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.SELL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled hand sell");
      }

      ShopTransactionResult abortedByEvent = this.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell-hand amount");
      if (abortedByEvent != null) {
         return abortedByEvent;
      }
      amount = event.getAmount();

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell-hand price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      if (!this.enforceSuspiciousSellGuard(player, context)) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      if (!this.enforceSellLimits(player, shopItem, amount, price, context)) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_LIMIT_REACHED);
      }

      if (InventoryUtils.getPlayersItemAmountInHand(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost()) < amount) {
         this.notice(player, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_ITEM_NOTENOUGH.toMsg().replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player does not have enough items in hand to sell");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.setInventorySnapshot(snapshot);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = InventoryUtils.removeItemFromPlayersHandExact(player, itemStack, amount, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost());
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.notice(player, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_ITEM_NOTENOUGH.toMsg().replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before hand sell removal completed");
      }

      EconomyTransactionResult depositResult = this.safeDeposit(context, context.getEconomyProvider(), player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.logEconomyFailure(context, depositResult, "deposit failed after hand-item removal");
         this.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after hand-item removal");
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      this.main.getSellLimitService().recordSell(player, shopItem, amount, price);
      this.main.getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, false);
      if (logTransaction) {
         this.main.logTransaction(this.transactionLogMessage("SELL_ITEM", "%player%", player.getName(), "%amount%", String.valueOf(amount), "%item%", this.formatShopItemName(shopItem, itemStack, player), "%price%", this.formatPrice(context, price), "%shop%", shop.getId()));
      }

      this.main.getSoundManager().playSound(player, SoundAction.SELL_ITEM);
      if (notifyPlayer) {
         String message = shopItem.getMessageSell() != null ? ChatUtils.fixColors(shopItem.getMessageSell()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDFREE.toMsg() : Lang.MSG_ITEM_SOLD.toMsg());
         this.sendMessage(player, message.replace("%prefix%", this.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", this.formatPrice(context, price)));
      }

      this.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   ShopTransactionResult doHandleItemSellAll(TransactionContext context, Player player, ShopItem shopItem, boolean notifySuccess, boolean notifyFailure) {
      return this.sellAllTransactionHandler.executeDirect(context, player, shopItem, notifySuccess, notifyFailure);
   }

   ShopTransactionResult doHandleCommandBuy(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.commandPurchaseHandler.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure);
   }

   ShopTransactionResult doHandleEnchantmentBuy(TransactionContext context, Player player, ShopItem shopItem) {
      return this.enchantPurchaseHandler.executeDirect(context, player, shopItem);
   }

   ShopTransactionResult doHandlePermissionBuy(TransactionContext context, Player player, ShopItem shopItem) {
      return this.permissionPurchaseHandler.executeDirect(context, player, shopItem);
   }

   boolean canCarryItem(Player player, ShopItem shopItem, ItemStack itemStack, int amount) {
      if (shopItem.isUnstack()) {
         return InventoryUtils.countEmptyInventorySlots(player) >= amount;
      } else {
         int stackSize = this.resolveStackSize(shopItem, itemStack, amount);
         return InventoryUtils.canPlayerCarryItem(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), stackSize);
      }
   }

   int resolveStackSize(ShopItem shopItem, ItemStack itemStack, int amount) {
      if (shopItem.isUnstack()) {
         return 1;
      } else if (shopItem.isStacked()) {
         return Math.min(Math.min(Math.max(amount, 1), shopItem.getMaxStackSize()), 64);
      } else if (Settings.enforceDefaultStackSize) {
         return itemStack.getMaxStackSize();
      } else {
         return shopItem.getMaxStackSize();
      }
   }

   void dispatchShopCommand(Player player, ShopItem shopItem, String command) {
      if (shopItem.isRunCommandsAsBuyer()) {
         this.scheduler.runAtEntity(player, (task) -> Bukkit.dispatchCommand(player, command));
      } else {
         this.scheduler.runNextTick((task) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
      }
   }

   void runCommandsOnSuccess(Player player, Iterable<String> consoleCommands, Iterable<String> playerCommands, int amount) {
      for(String command : consoleCommands) {
         this.scheduler.runNextTick((task) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(amount))));
      }

      for(String command : playerCommands) {
         this.scheduler.runAtEntity(player, (task) -> Bukkit.dispatchCommand(player, command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(amount))));
      }
   }

   ShopPreTransactionEvent callPreTransactionEvent(ShopManager.ShopAction action, Player player, ShopItem shopItem, int amount, double price) {
      ShopPreTransactionEvent event = new ShopPreTransactionEvent(action, shopItem, player, amount, price);
      Bukkit.getPluginManager().callEvent(event);
      return event;
   }

   ShopTransactionResult completeTransaction(TransactionContext context, ShopTransactionResult.ShopTransactionResultType resultType) {
      if (resultType == ShopTransactionResult.ShopTransactionResultType.SUCCESS) {
         context.advanceTo(TransactionState.COMMITTED);
      } else if (resultType == ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED) {
         context.advanceTo(TransactionState.CANCELLED);
      } else if (context.getState() != TransactionState.ROLLED_BACK) {
         context.advanceTo(TransactionState.FAILED);
      }

      this.updatePlaceholderContext(context);
      ShopTransactionResult result = new ShopTransactionResult(
         context.getAction(),
         resultType,
         context.getShopItem(),
         context.getPlayer(),
         context.getAmount(),
         context.getPrice(),
         context.getTransactionId(),
         context.getState(),
         context.getCurrencyProviderId()
      );
      this.auditLogger.log(context, result);
      Bukkit.getPluginManager().callEvent(new ShopPostTransactionEvent(result));
      return result;
   }

   ShopTransactionResult fail(TransactionContext context, ShopTransactionResult.ShopTransactionResultType resultType, String reason) {
      context.setFailureReason(reason);
      this.debugFailure(context, resultType);
      return this.completeTransaction(context, resultType);
   }

   private void debugFailure(TransactionContext context, ShopTransactionResult.ShopTransactionResultType resultType) {
      if (context == null) {
         return;
      }

      String playerName = context.getPlayer() == null ? "unknown" : context.getPlayer().getName();
      String shopId = context.getShopItem() == null || context.getShopItem().getShop() == null ? "unknown" : context.getShopItem().getShop().getId();
      String itemId = context.getShopItem() == null ? "unknown" : context.getShopItem().getId();
      String providerId = context.getCurrencyProviderId() == null || context.getCurrencyProviderId().trim().isEmpty() ? "unresolved" : context.getCurrencyProviderId();
      String detail = "Transaction debug | id=" + context.getTransactionId()
         + " player=" + playerName
         + " action=" + context.getAction()
         + " shop=" + shopId
         + " item=" + itemId
         + " amount=" + context.getAmount()
         + " provider=" + providerId
         + " result=" + resultType
         + " reason=" + (context.getFailureReason() == null ? "unknown" : context.getFailureReason());
      if (Settings.debug) {
         this.main.debug(detail);
      } else if (resultType == ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID
            && "no enabled currency provider has a price for this action".equals(context.getFailureReason())) {
         this.main.warning("Transactions are unavailable for " + shopId + "/" + itemId + " because no active economy provider has a usable price.");
      }
   }

   boolean enforceSellLimits(Player player, ShopItem shopItem, int amount, double price, TransactionContext context) {
      SellLimitCheckResult checkResult = this.main.getSellLimitService().checkSell(player, shopItem, amount, price);
      if (checkResult.isAllowed()) {
         return true;
      }

      context.setFailureReason(checkResult.getReason());
      String remainingMoney = checkResult.getRemainingMoney() == Double.MAX_VALUE ? "unlimited" : String.valueOf(checkResult.getRemainingMoney());
      String remainingItems = checkResult.getRemainingItems() == Integer.MAX_VALUE ? "unlimited" : String.valueOf(checkResult.getRemainingItems());
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().setPlayerValue(player, "period", checkResult.getPeriod());
         this.main.getPlaceholderContextService().setPlayerValue(player, "remaining-money", remainingMoney);
         this.main.getPlaceholderContextService().setPlayerValue(player, "remaining-items", remainingItems);
         this.main.getPlaceholderContextService().setPlayerValue(player, "reason", checkResult.getReason());
      }

      this.notice(player, NotificationKey.SELL_LIMIT_REACHED, Lang.MSG_SELL_LIMIT_REACHED.toMsg().replace("%period%", checkResult.getPeriod()).replace("%remaining-money%", remainingMoney).replace("%remaining-items%", remainingItems));
      return false;
   }

   boolean enforceSuspiciousSellGuard(Player player, TransactionContext context) {
      SuspiciousCheckResult checkResult = this.main.getSuspiciousTransactionService().checkSell(player);
      if (!checkResult.isBlocked()) {
         return true;
      }

      context.setFailureReason(checkResult.getReason());
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().setPlayerValue(player, "reason", checkResult.getReason());
      }

      this.notice(player, NotificationKey.SUSPICIOUS_SELL_BLOCKED, Lang.MSG_SUSPICIOUS_SELL_BLOCKED.toMsg());
      return false;
   }

   private CurrencyValue normalizePrice(double price, TransactionContext context, ShopManager.ShopAction action) {
      boolean payout = action == ShopManager.ShopAction.SELL || action == ShopManager.ShopAction.SELL_ALL;
      CurrencyValue normalized = CurrencyService.normalizeTransactionPrice(Settings.parsePrice(price), payout);
      if (!normalized.isValid()) {
         ShopItem shopItem = context.getShopItem();
         Player player = context.getPlayer();
         String shopId = shopItem != null && shopItem.getShop() != null ? shopItem.getShop().getId() : "unknown";
         String itemId = shopItem != null ? shopItem.getId() : "unknown";
         String playerName = player != null ? player.getName() : "unknown";
         context.setFailureReason(normalized.getReason());
         this.main.warning(
            Lang.WARN_TRANSACTION_INVALID_PRICE.format(
               "%transactionId%", context.getTransactionId(),
               "%action%", String.valueOf(action),
               "%shop%", shopId,
               "%item%", itemId,
               "%player%", playerName,
               "%reason%", normalized.getReason()
            )
         );
      }

      return normalized;
   }

   private CurrencyValue normalizeBalance(double balance) {
      return CurrencyService.normalizeBalance(balance);
   }

   void notice(Player player, NotificationKey key, String message) {
      this.main.getNotificationService().send(player, key, message);
   }

   void sendMessage(Player player, String message) {
      if (player == null || message == null || message.isEmpty()) {
         return;
      }

      player.sendMessage(message);
   }

   /**
    * Guards a pre-transaction event amount against zero/negative values.
    *
    * @return the already-completed failure result when the amount was
    *         non-positive (callers must return it directly so the transaction
    *         is completed exactly once), or {@code null} when the amount is
    *         positive and the transaction may continue
    */
   ShopTransactionResult requirePositiveAmount(TransactionContext context, int requestedAmount, String reason) {
      if (requestedAmount > 0) {
         return null;
      }

      // Plugins can adjust transaction amounts in the pre-event hook. We stop here
      // instead of letting a zero or negative amount leak into inventory/economy logic.
      context.setAmount(0);
      return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, reason + " was " + requestedAmount);
   }

   void logEconomyFailure(TransactionContext context, EconomyTransactionResult result, String reason) {
      Player player = context.getPlayer();
      ShopItem shopItem = context.getShopItem();
      this.main.severe(
         Lang.WARN_TRANSACTION_ECONOMY_FAILURE.format(
            "%transactionId%", context.getTransactionId(),
            "%player%", player.getName(),
            "%uuid%", String.valueOf(player.getUniqueId()),
            "%shop%", shopItem.getShop().getId(),
            "%item%", shopItem.getId(),
            "%action%", String.valueOf(context.getAction()),
            "%amount%", String.valueOf(context.getAmount()),
            "%price%", String.valueOf(context.getPrice()),
            "%reason%", reason,
            "%provider%", context.getEconomyProvider() == null ? "unavailable" : context.getEconomyProvider().getName(),
            "%details%", result.getReason()
         )
      );
      if (result.getError() != null) {
         this.main.getLogger().log(Level.SEVERE, Lang.WARN_TRANSACTION_ECONOMY_FAILURE_TRACE.format("%transactionId%", context.getTransactionId()), result.getError());
      }
   }

   boolean hasEnoughBalance(TransactionContext context, Player player, double price) {
      if (context == null || player == null) {
         return false;
      }

      CurrencyValue normalizedPrice = CurrencyService.normalizeTransactionPrice(price, false);
      return normalizedPrice.isValid() && this.safeHas(context.getEconomyProvider(), player, normalizedPrice.getValue());
   }

   double resolvePrice(TransactionContext context, Player player, int amount) {
      return this.currencyResolver.resolvePrice(context.getShopItem(), context.getAction(), player, amount, context.getCurrencyProviderId());
   }

   String formatPrice(TransactionContext context, double price) {
      return ChatUtils.formatCurrencyString(context.getEconomyProvider(), price);
   }

   EconomyTransactionResult safeDeposit(TransactionContext context, EconomyProvider provider, Player player, double amount) {
      return this.currencyService.safeDeposit(context, provider, player, amount);
   }

   EconomyTransactionResult safeWithdraw(TransactionContext context, EconomyProvider provider, Player player, double amount) {
      return this.currencyService.safeWithdraw(context, provider, player, amount);
   }

   boolean safeHas(EconomyProvider provider, Player player, double amount) {
      return this.currencyService.safeHas(provider, player, amount);
   }

   EconomyTransactionResult safeRefundDeposit(TransactionContext context, Player player, double amount) {
      return this.currencyService.safeRefundDeposit(context, player, amount);
   }

   private String nextTransactionId() {
      return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
   }

   void updatePlaceholderContext(TransactionContext context) {
      if (this.main.getPlaceholderContextService() != null && context.getPlayer() != null && context.getShopItem() != null) {
         this.main.getPlaceholderContextService().updateItemContext(context.getPlayer(), context.getShopItem(), context.getAmount(), context.getPrice(), context.getTransactionId(), context.getFailureReason());
         this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "type", context.getAction().name());
         if (context.getAction() == ShopManager.ShopAction.SELL_ALL) {
            this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "sellall", this.formatPrice(context, context.getPrice()));
         }
      }
   }

   void updateCurrencyPlaceholderContext(TransactionContext context) {
      if (this.main.getPlaceholderContextService() == null || context.getPlayer() == null || context.getEconomyProvider() == null) {
         return;
      }
      org.bukkit.configuration.ConfigurationSection provider = this.main.getConfigCurrency().getConfig()
         .getConfigurationSection("providers." + context.getCurrencyProviderId());
      String name = provider == null ? context.getEconomyProvider().getName() : provider.getString("display-name", context.getEconomyProvider().getName());
      String icon = provider == null ? "" : provider.getString("icon.material", "");
      String description = provider == null ? "" : String.join(" ", provider.getStringList("description"));
      this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_name", name);
      this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_id", context.getCurrencyProviderId());
      this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_icon", icon);
      this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_description", description);
      this.main.getPlaceholderContextService().setPlayerValue(
         context.getPlayer(),
         "currency_balance",
         this.formatPrice(context, context.getEconomyProvider().getBalance(context.getPlayer()))
      );
   }

   interface TransactionExecutor {
      ShopTransactionResult execute(TransactionContext context);
   }
}
