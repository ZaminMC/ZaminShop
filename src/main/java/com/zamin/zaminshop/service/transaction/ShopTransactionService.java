package com.zamin.zaminshop.service.transaction;

import java.util.UUID;
import java.util.logging.Level;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.event.ShopPostTransactionEvent;
import com.zamin.zaminshop.event.ShopPreTransactionEvent;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemPermission;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.hook.economy.EconomyTransactionResult;
import com.tcoded.folialib.impl.PlatformScheduler;
import com.zamin.zaminshop.service.currency.CurrencyService;
import com.zamin.zaminshop.service.currency.CurrencyService.CurrencyValue;
import com.zamin.zaminshop.service.limit.SellLimitCheckResult;
import com.zamin.zaminshop.service.risk.RiskFinding;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.suspicious.SuspiciousCheckResult;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopTransactionService {
   private final ZaminShopPlugin main;
   private final PlatformScheduler scheduler;
   private final TransactionLockService lockService;
   private final TransactionAuditLogger auditLogger;

   public ShopTransactionService(ZaminShopPlugin plugin) {
      this.main = plugin;
      this.scheduler = ZaminShopPlugin.scheduler();
      this.lockService = new TransactionLockService();
      this.auditLogger = new TransactionAuditLogger(plugin);
   }

   public TransactionLockService getLockService() {
      return this.lockService;
   }

   public ShopTransactionResult handleItemBuy(Player player, ShopItem shopItem, int amount, boolean notifyPlayer) {
      return this.executeLocked(player, ShopManager.ShopAction.BUY, shopItem, amount, (context) -> this.doHandleItemBuy(context, player, shopItem, amount, notifyPlayer));
   }

   public ShopTransactionResult handleItemSell(Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      return this.executeLocked(player, ShopManager.ShopAction.SELL, shopItem, amount, (context) -> this.doHandleItemSell(context, player, shopItem, amount, notifyPlayer, logTransaction));
   }

   public ShopTransactionResult handleItemSellHand(Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      return this.executeLocked(player, ShopManager.ShopAction.SELL, shopItem, amount, (context) -> this.doHandleItemSellHand(context, player, shopItem, amount, notifyPlayer, logTransaction));
   }

   public ShopTransactionResult handleItemSellAll(Player player, ShopItem shopItem, boolean notifyPlayer) {
      int requestedAmount = shopItem.getItem() == null ? 0 : shopItem.getItem().getAmount();
      return this.executeLocked(player, ShopManager.ShopAction.SELL_ALL, shopItem, requestedAmount, (context) -> this.doHandleItemSellAll(context, player, shopItem, notifyPlayer));
   }

   public ShopTransactionResult handleCommandBuy(Player player, ShopItem shopItem, int amount, boolean notifyPlayer) {
      return this.executeLocked(player, ShopManager.ShopAction.BUY, shopItem, amount, (context) -> this.doHandleCommandBuy(context, player, shopItem, amount, notifyPlayer));
   }

   public ShopTransactionResult handleEnchantmentBuy(Player player, ShopItem shopItem) {
      return this.executeLocked(player, ShopManager.ShopAction.BUY, shopItem, 1, (context) -> this.doHandleEnchantmentBuy(context, player, shopItem));
   }

   public ShopTransactionResult handlePermissionBuy(Player player, ShopMenuSession session, ShopItem shopItem) {
      int requestedAmount = shopItem.getPermissions() == null ? 1 : shopItem.getPermissions().size();
      return this.executeLocked(player, ShopManager.ShopAction.BUY, shopItem, requestedAmount, (context) -> this.doHandlePermissionBuy(context, player, session, shopItem));
   }

   private String formatShopItemName(ShopItem shopItem, ItemStack fallback, Player player) {
      if (shopItem != null) {
         ItemStack referenceItem = shopItem.getPlaceholder() == null ? shopItem.getItem() : shopItem.getPlaceholder();
         if (referenceItem != null) {
            return ItemUtils.formatItemName(referenceItem, player);
         }
      }

      return ItemUtils.formatItemName(fallback, player);
   }

   private ShopTransactionResult executeLocked(Player player, ShopManager.ShopAction action, ShopItem shopItem, int amount, TransactionExecutor executor) {
      String transactionId = this.nextTransactionId();
      TransactionContext context = new TransactionContext(transactionId, player, action, shopItem, amount);
      this.updatePlaceholderContext(context);
      if (player == null || !player.isOnline()) {
         context.setFailureReason("player is offline");
         context.advanceTo(TransactionState.CANCELLED);
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      } else if (!this.lockService.tryLock(player, transactionId)) {
         if (Settings.transactionSafetyDebugFailures) {
            this.main.warning(Lang.WARN_TRANSACTION_LOCK_BLOCKED.format("%player%", player.getName(), "%action%", String.valueOf(action)));
         }

         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         context.setFailureReason("player already has an active transaction lock");
         context.advanceTo(TransactionState.CANCELLED);
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_LOCKED);
      } else if (this.main.getRiskGuardService() != null && this.main.getRiskGuardService().isItemBlocked(shopItem)) {
         RiskFinding finding = this.main.getRiskGuardService().getItemBlocker(shopItem);
         String riskId = finding == null ? "unknown" : finding.getRiskId();
         if (this.main.getPlaceholderContextService() != null) {
            this.main.getPlaceholderContextService().setPlayerValue(player, "riskId", riskId);
            this.main.getPlaceholderContextService().setPlayerValue(player, "reason", finding == null ? "" : finding.getReason());
         }

         if (player.hasPermission("zaminshop.admin")) {
            player.sendMessage(Lang.MSG_RISK_BLOCKED_ITEM.toMsg().replace("%riskId%", riskId));
         } else if (action == ShopManager.ShopAction.SELL) {
            player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTSELL.toString());
         } else {
            player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_CANNOTBUY.toString());
         }

         context.setFailureReason("risk guard blocked item " + riskId);
         context.advanceTo(TransactionState.CANCELLED);
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_RISK_BLOCKED);
      } else {
         try {
            context.advanceTo(TransactionState.VALIDATING);
            context.advanceTo(TransactionState.LOCKED);
            return executor.execute(context);
         } finally {
            this.lockService.unlock(player, transactionId);
         }
      }
   }

   private ShopTransactionResult doHandleItemBuy(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifyPlayer) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = ItemUtils.applyViewerPlaceholders(player, shopItem.getItem().clone());
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(shopItem.getBuyPriceForAmount(player, amount), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid buy price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled buy");
      }

      amount = this.requirePositiveAmount(context, event.getAmount(), "pre-transaction buy amount");
      if (amount <= 0) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid buy price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      itemStack.setAmount(amount);
      if (!this.hasEnoughBalance(shop, player, price)) {
         this.main.getSoundManager().playSound(player, SoundAction.INSUFFICIENT_FUNDS);
         String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_ITEM_CANNOTAFFORD.toMsg();
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for buy");
      }

      if (!this.canCarryItem(player, shopItem, itemStack, amount)) {
         this.main.getSoundManager().playSound(player, SoundAction.FULL_INVENTORY);
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_FULLINVENTORY.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_FULL_INVENTORY, "insufficient inventory space for buy");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = shop.getEconomyProvider().withdraw(player, price);
      if (!withdrawResult.isSuccess()) {
         this.logEconomyFailure(context, withdrawResult, "withdraw failed before item delivery");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before item delivery");
      }

      ItemStack purchaseItem = itemStack.clone();
      if (shopItem.isStripMeta() && !ItemUtils.isSpawner(purchaseItem)) {
         purchaseItem = ItemUtils.stripItemMeta(purchaseItem);
      }

      int stackSize = this.resolveStackSize(shopItem, purchaseItem, amount);
      int leftover = InventoryUtils.addItemToInventoryExact(player, purchaseItem, stackSize);
      if (leftover > 0) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         EconomyTransactionResult refundResult = shop.getEconomyProvider().deposit(player, price);
         if (!refundResult.isSuccess()) {
            this.logEconomyFailure(context, refundResult, "refund failed after incomplete inventory add");
         }

         context.advanceTo(TransactionState.ROLLED_BACK);
         this.main.getSoundManager().playSound(player, SoundAction.FULL_INVENTORY);
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_FULLINVENTORY.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_FULL_INVENTORY, "inventory add left overflow during buy");
      }

      this.main.logTransaction(Settings.logFormatBuy.replace("%player%", player.getName()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, purchaseItem, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()));
      player.updateInventory();
      this.main.getSoundManager().playSound(player, SoundAction.BUY_ITEM);
      if (notifyPlayer) {
         String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_BOUGHTFREE.toMsg() : Lang.MSG_ITEM_BOUGHT.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, purchaseItem, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)));
      }

      this.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private ShopTransactionResult doHandleItemSell(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      itemStack.setAmount(amount);
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(shopItem.getSellPriceForAmount(player, amount), context, ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.SELL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled sell");
      }

      amount = this.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell amount");
      if (amount <= 0) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price after pre-transaction adjustments");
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

      if (InventoryUtils.getPlayersItemAmount(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) < amount) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player does not have enough items to sell");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = InventoryUtils.removeItemFromPlayerExact(player, itemStack, amount, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost());
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before sell removal completed");
      }

      EconomyTransactionResult depositResult = shop.getEconomyProvider().deposit(player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.logEconomyFailure(context, depositResult, "deposit failed after item removal");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after item removal");
      }

      this.main.getSellLimitService().recordSell(player, shopItem, amount, price);
      this.main.getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, false);
      if (logTransaction) {
         this.main.logTransaction(Settings.logFormatSell.replace("%player%", player.getName()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()));
      }

      this.main.getSoundManager().playSound(player, SoundAction.SELL_ITEM);
      if (notifyPlayer) {
         String message = shopItem.getMessageSell() != null ? ChatUtils.fixColors(shopItem.getMessageSell()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDFREE.toMsg() : Lang.MSG_ITEM_SOLD.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)));
      }

      this.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private ShopTransactionResult doHandleItemSellHand(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifyPlayer, boolean logTransaction) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      itemStack.setAmount(amount);
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(shopItem.getSellPriceForAmount(player, amount), context, ShopManager.ShopAction.SELL);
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

      amount = this.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell-hand amount");
      if (amount <= 0) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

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
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player does not have enough items in hand to sell");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = InventoryUtils.removeItemFromPlayersHandExact(player, itemStack, amount, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost());
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before hand sell removal completed");
      }

      EconomyTransactionResult depositResult = shop.getEconomyProvider().deposit(player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.logEconomyFailure(context, depositResult, "deposit failed after hand-item removal");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after hand-item removal");
      }

      this.main.getSellLimitService().recordSell(player, shopItem, amount, price);
      this.main.getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, false);
      if (logTransaction) {
         this.main.logTransaction(Settings.logFormatSell.replace("%player%", player.getName()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()));
      }

      this.main.getSoundManager().playSound(player, SoundAction.SELL_ITEM);
      if (notifyPlayer) {
         String message = shopItem.getMessageSell() != null ? ChatUtils.fixColors(shopItem.getMessageSell()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDFREE.toMsg() : Lang.MSG_ITEM_SOLD.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)));
      }

      this.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private ShopTransactionResult doHandleItemSellAll(TransactionContext context, Player player, ShopItem shopItem, boolean notifyPlayer) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      int amount;
      double price;
      context.advanceTo(TransactionState.CALCULATING);
      if (Settings.allowAllSellAllStackSizes) {
         amount = InventoryUtils.getPlayersItemAmount(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9));
         if (amount == 0) {
            context.setAmount(0);
            context.setPrice(0.0D);
            return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player has no matching items for sell all");
         }

         price = shopItem.getSellPrice(player) / (double)shopItem.getOriginalStackSize() * (double)amount;
      } else {
         int stackCount = InventoryUtils.getPlayersItemAmount(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) / itemStack.getAmount();
         if (stackCount < 1) {
            if (notifyPlayer) {
               player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(itemStack.getAmount())).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)));
            }

            context.setAmount(0);
            context.setPrice(0.0D);
            return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player has no full matching stacks for sell all");
         }

         amount = stackCount * itemStack.getAmount();
         price = shopItem.getSellPrice(player) * (double)itemStack.getAmount() / (double)shopItem.getOriginalStackSize() * (double)stackCount;
      }

      CurrencyValue priceValue = this.normalizePrice(Settings.parsePrice(price), context, ShopManager.ShopAction.SELL_ALL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell-all price");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.SELL_ALL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled sell all");
      }

      amount = this.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell-all amount");
      if (amount <= 0) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.SELL_ALL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell-all price after pre-transaction adjustments");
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

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = InventoryUtils.removeItemFromPlayerExact(player, itemStack, amount, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost());
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before sell-all removal completed");
      }

      EconomyTransactionResult depositResult = shop.getEconomyProvider().deposit(player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.logEconomyFailure(context, depositResult, "deposit failed after sell-all removal");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after sell-all removal");
      }

      this.main.getSellLimitService().recordSell(player, shopItem, amount, price);
      this.main.getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, true);
      this.main.logTransaction(Settings.logFormatSellAll.replace("%player%", player.getName()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()));
      this.main.getSoundManager().playSound(player, SoundAction.SELL_ALL_ITEM);
      if (notifyPlayer) {
         String message = shopItem.getMessageSellAll() != null ? ChatUtils.fixColors(shopItem.getMessageSellAll()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDALLFREE.toMsg() : Lang.MSG_ITEM_SOLDALL.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.formatShopItemName(shopItem, itemStack, player)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)));
      }

      if (Settings.closeGuiAfterSellAll) {
         player.closeInventory();
      }

      this.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private ShopTransactionResult doHandleCommandBuy(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifyPlayer) {
      Shop shop = shopItem.getShop();
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(shopItem.getBuyPriceForAmount(player, amount), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid command buy price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled command buy");
      }

      amount = this.requirePositiveAmount(context, event.getAmount(), "pre-transaction command buy amount");
      if (amount <= 0) {
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid command buy price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      if (!this.hasEnoughBalance(shop, player, price)) {
         String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_COMMAND_CANNOTAFFORD.toMsg();
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%command%", this.formatShopItemName(shopItem, shopItem.getItem().clone(), player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for command buy");
      }

      if (shopItem.isRequireInventorySpace() && player.getInventory().firstEmpty() == -1) {
         this.main.getSoundManager().playSound(player, SoundAction.FULL_INVENTORY);
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_FULLINVENTORY.toString().replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%command%", this.formatShopItemName(shopItem, shopItem.getItem().clone(), player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_FULL_INVENTORY, "inventory is full for command buy");
      }

      if (!Settings.returnToShop) {
         player.closeInventory();
      }

      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = shop.getEconomyProvider().withdraw(player, price);
      if (!withdrawResult.isSuccess()) {
         this.logEconomyFailure(context, withdrawResult, "withdraw failed before command purchase");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before command purchase");
      }

      int transactionAmount = amount;
      if (shopItem.isRunSingleCommand()) {
         for(String command : shopItem.getCommands()) {
            this.dispatchShopCommand(player, shopItem, command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(transactionAmount)));
         }
      } else {
         for(int index = 0; index < amount; ++index) {
            for(String command : shopItem.getCommands()) {
               this.dispatchShopCommand(player, shopItem, command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(1)));
            }
         }
      }

      if (notifyPlayer) {
         String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_COMMAND_BOUGHTFREE.toMsg() : Lang.MSG_COMMAND_BOUGHT.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%command%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
      }

      this.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.main.logTransaction(Settings.logFormatBuyCommand.replace("%amount%", String.valueOf(amount)).replace("%player%", player.getName()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()).replace("%command%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private ShopTransactionResult doHandleEnchantmentBuy(TransactionContext context, Player player, ShopItem shopItem) {
      Shop shop = shopItem.getShop();
      ItemStack heldItem = player.getItemInHand();
      int amount = 1;
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(shopItem.getBuyPrice(player), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid enchantment price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled enchantment buy");
      }

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid enchantment price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setPrice(price);

      try {
         if (heldItem == null || heldItem.getType() == Material.AIR || !Settings.disableUnsafeEnchantmentCheck && !ItemUtils.canApplyEnchantment(heldItem, shopItem.getEnchantment(), Settings.allowEnchantmentLevelIncrease)) {
            player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ENCHANT_CANNOTAPPLY.toString().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
            return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_INAPPLICABLE, "enchantment cannot be applied to held item");
         }
      } catch (NullPointerException exception) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ENCHANT_CANNOTAPPLY.toString().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_INAPPLICABLE, "enchantment applicability check failed");
      }

      if (heldItem.getEnchantmentLevel(shopItem.getEnchantment()) >= shopItem.getEnchantmentLevel()) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ENCHANT_ALREADYAPPLIED.toString().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_ALREADY_APPLIED, "enchantment already applied at same or higher level");
      } else if (Settings.maxEnchantments >= 0 && heldItem.getEnchantments().size() >= Settings.maxEnchantments) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ENCHANT_MAX.toString().replace("%amount%", String.valueOf(Settings.maxEnchantments)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_MAX_AMOUNT, "max enchantment count reached");
      } else if (Settings.limitEnchantmentLevelDiff && shopItem.getEnchantmentLevel() - heldItem.getEnchantmentLevel(shopItem.getEnchantment()) > 1) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ENCHANT_LEVELDIFF.toString().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())).replace("%level%", String.valueOf(shopItem.getEnchantmentLevel() - 1)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_LEVEL_DIFF, "enchantment level difference exceeds allowed limit");
      } else if (shopItem.getEnchantmentStackSizeLimit() > 0 && heldItem.getAmount() > shopItem.getEnchantmentStackSizeLimit()) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ENCHANT_TOOMANY.toString().replace("%amount%", String.valueOf(shopItem.getEnchantmentStackSizeLimit())));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_TOO_MANY_ITEMS, "held stack exceeds enchantment stack size limit");
      } else if (!this.hasEnoughBalance(shop, player, price)) {
         String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_ENCHANT_CANNOTAFFORD.toMsg();
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for enchantment buy");
      } else {
         if (!Settings.returnToShop) {
            player.closeInventory();
         }

         context.advanceTo(TransactionState.READY_TO_COMMIT);
         context.advanceTo(TransactionState.COMMITTING);
         EconomyTransactionResult withdrawResult = shop.getEconomyProvider().withdraw(player, price);
         if (!withdrawResult.isSuccess()) {
            this.logEconomyFailure(context, withdrawResult, "withdraw failed before enchantment purchase");
            player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
            return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before enchantment purchase");
         }

         heldItem.addUnsafeEnchantment(shopItem.getEnchantment(), shopItem.getEnchantmentLevel());
         String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ENCHANT_BOUGHTFREE.toMsg() : Lang.MSG_ENCHANT_BOUGHT.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         this.main.logTransaction(Settings.logFormatBuyEnchantment.replace("%player%", player.getName()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()).replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         this.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
         this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
         return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
      }
   }

   private ShopTransactionResult doHandlePermissionBuy(TransactionContext context, Player player, ShopMenuSession session, ShopItem shopItem) {
      Shop shop = shopItem.getShop();
      int amount = shopItem.getPermissions().size();
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyValue priceValue = this.normalizePrice(shopItem.getBuyPrice(player), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid permission price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.callPreTransactionEvent(ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled permission buy");
      } else if (!this.main.enablePermissions()) {
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_PERMISSION_PERMISSIONSDISABLED.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PERMISSION_DISABLED, "permissions provider is disabled");
      }

      priceValue = this.normalizePrice(event.getPrice(), context, ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setPrice(0.0D);
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid permission price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setPrice(price);
      if (!shopItem.isForce()) {
         for(ShopItemPermission permission : shopItem.getPermissions()) {
            if (permission.has(player)) {
               player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_PERMISSION_ALREADYHAVE.toString().replace("%permission%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
               return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PERMISSION_ALREADY_HAVE, "player already has requested permission");
            }
         }
      } else {
         boolean hasAll = true;

         for(ShopItemPermission permission : shopItem.getPermissions()) {
            if (!permission.has(player)) {
               hasAll = false;
               break;
            }
         }

         if (hasAll) {
            player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_PERMISSION_ALREADYHAVE.toString().replace("%permission%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
            return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PERMISSION_ALREADY_HAVE, "player already has all requested permissions");
         }
      }

      if (!this.hasEnoughBalance(shop, player, price)) {
         String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_PERMISSION_CANNOTAFFORD.toMsg();
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%permission%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for permission buy");
      }

      if (!Settings.returnToShop) {
         player.closeInventory();
      }

      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = shop.getEconomyProvider().withdraw(player, price);
      if (!withdrawResult.isSuccess()) {
         this.logEconomyFailure(context, withdrawResult, "withdraw failed before permission purchase");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before permission purchase");
      }

      for(ShopItemPermission permission : shopItem.getPermissions()) {
         this.main.getPermissions().playerAdd(permission.getWorld(), player, permission.getPermissionNode());
      }

      if (session != null) {
         this.main.getShopManager().openShopMenu(player, session.getShop(), session.getCurrentPage(), true);
      }

      String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_PERMISSION_BOUGHTFREE.toMsg() : Lang.MSG_PERMISSION_BOUGHT.toMsg());
      player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%permission%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
      this.main.logTransaction(Settings.logFormatBuyPermission.replace("%player%", player.getName()).replace("%price%", ChatUtils.formatCurrencyString(shop, price)).replace("%shop%", shop.getId()).replace("%permission%", this.formatShopItemName(shopItem, shopItem.getItem(), player)));
      this.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.main.getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private boolean canCarryItem(Player player, ShopItem shopItem, ItemStack itemStack, int amount) {
      if (shopItem.isUnstack()) {
         return InventoryUtils.countEmptyInventorySlots(player) >= amount;
      } else {
         int stackSize = this.resolveStackSize(shopItem, itemStack, amount);
         return InventoryUtils.canPlayerCarryItem(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), stackSize);
      }
   }

   private int resolveStackSize(ShopItem shopItem, ItemStack itemStack, int amount) {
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

   private void dispatchShopCommand(Player player, ShopItem shopItem, String command) {
      if (shopItem.isRunCommandsAsBuyer()) {
         this.scheduler.runAtEntity(player, (task) -> Bukkit.dispatchCommand(player, command));
      } else {
         this.scheduler.runNextTick((task) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
      }
   }

   private void runCommandsOnSuccess(Player player, Iterable<String> consoleCommands, Iterable<String> playerCommands, int amount) {
      for(String command : consoleCommands) {
         this.scheduler.runNextTick((task) -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(amount))));
      }

      for(String command : playerCommands) {
         this.scheduler.runAtEntity(player, (task) -> Bukkit.dispatchCommand(player, command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(amount))));
      }
   }

   private ShopPreTransactionEvent callPreTransactionEvent(ShopManager.ShopAction action, Player player, ShopItem shopItem, int amount, double price) {
      ShopPreTransactionEvent event = new ShopPreTransactionEvent(action, shopItem, player, amount, price);
      Bukkit.getPluginManager().callEvent(event);
      return event;
   }

   private ShopTransactionResult completeTransaction(TransactionContext context, ShopTransactionResult.ShopTransactionResultType resultType) {
      if (resultType == ShopTransactionResult.ShopTransactionResultType.SUCCESS) {
         context.advanceTo(TransactionState.COMMITTED);
      } else if (resultType == ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED) {
         context.advanceTo(TransactionState.CANCELLED);
      } else if (context.getState() != TransactionState.ROLLED_BACK) {
         context.advanceTo(TransactionState.FAILED);
      }

      this.updatePlaceholderContext(context);
      ShopTransactionResult result = new ShopTransactionResult(context.getAction(), resultType, context.getShopItem(), context.getPlayer(), context.getAmount(), context.getPrice(), context.getTransactionId(), context.getState());
      this.auditLogger.log(context, result);
      Bukkit.getPluginManager().callEvent(new ShopPostTransactionEvent(result));
      return result;
   }

   private ShopTransactionResult fail(TransactionContext context, ShopTransactionResult.ShopTransactionResultType resultType, String reason) {
      context.setFailureReason(reason);
      return this.completeTransaction(context, resultType);
   }

   private boolean enforceSellLimits(Player player, ShopItem shopItem, int amount, double price, TransactionContext context) {
      SellLimitCheckResult checkResult = this.main.getSellLimitService().checkSell(player, shopItem, amount, price);
      if (checkResult.isAllowed()) {
         return true;
      }

      context.setFailureReason(checkResult.getReason());
      String remainingMoney = checkResult.getRemainingMoney() == Double.MAX_VALUE ? "unlimited" : String.valueOf(checkResult.getRemainingMoney());
      String remainingItems = checkResult.getRemainingItems() == Integer.MAX_VALUE ? "unlimited" : String.valueOf(checkResult.getRemainingItems());
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().setPlayerValue(player, "period", checkResult.getPeriod());
         this.main.getPlaceholderContextService().setPlayerValue(player, "remaining_money", remainingMoney);
         this.main.getPlaceholderContextService().setPlayerValue(player, "remaining_items", remainingItems);
         this.main.getPlaceholderContextService().setPlayerValue(player, "reason", checkResult.getReason());
      }

      player.sendMessage(Lang.MSG_SELL_LIMIT_REACHED.toMsg().replace("%period%", checkResult.getPeriod()).replace("%remaining_money%", remainingMoney).replace("%remaining_items%", remainingItems));
      return false;
   }

   private boolean enforceSuspiciousSellGuard(Player player, TransactionContext context) {
      SuspiciousCheckResult checkResult = this.main.getSuspiciousTransactionService().checkSell(player);
      if (!checkResult.isBlocked()) {
         return true;
      }

      context.setFailureReason(checkResult.getReason());
      if (this.main.getPlaceholderContextService() != null) {
         this.main.getPlaceholderContextService().setPlayerValue(player, "reason", checkResult.getReason());
      }

      player.sendMessage(Lang.MSG_SUSPICIOUS_SELL_BLOCKED.toMsg());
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

   private int requirePositiveAmount(TransactionContext context, int requestedAmount, String reason) {
      if (requestedAmount > 0) {
         return requestedAmount;
      }

      // Plugins can adjust transaction amounts in the pre-event hook. We stop here
      // instead of letting a zero or negative amount leak into inventory/economy logic.
      context.setAmount(0);
      this.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, reason + " was " + requestedAmount);
      return 0;
   }

   private void logEconomyFailure(TransactionContext context, EconomyTransactionResult result, String reason) {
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
            "%provider%", shopItem.getShop().getEconomyProvider().getName(),
            "%details%", result.getReason()
         )
      );
      if (result.getError() != null) {
         this.main.getLogger().log(Level.SEVERE, Lang.WARN_TRANSACTION_ECONOMY_FAILURE_TRACE.format("%transactionId%", context.getTransactionId()), result.getError());
      }
   }

   private boolean hasEnoughBalance(Shop shop, Player player, double price) {
      if (shop == null || player == null) {
         return false;
      }

      CurrencyValue normalizedPrice = CurrencyService.normalizeTransactionPrice(price, false);
      return normalizedPrice.isValid() && shop.getEconomyProvider().has(player, normalizedPrice.getValue());
   }

   private String nextTransactionId() {
      return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
   }

   private void updatePlaceholderContext(TransactionContext context) {
      if (this.main.getPlaceholderContextService() != null && context.getPlayer() != null && context.getShopItem() != null) {
         this.main.getPlaceholderContextService().updateItemContext(context.getPlayer(), context.getShopItem(), context.getAmount(), context.getPrice(), context.getTransactionId(), context.getFailureReason());
         this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "type", context.getAction().name());
         if (context.getAction() == ShopManager.ShopAction.SELL_ALL) {
            this.main.getPlaceholderContextService().setPlayerValue(context.getPlayer(), "sellall", ChatUtils.formatCurrencyString(context.getShopItem().getShop(), context.getPrice()));
         }
      }
   }

   private interface TransactionExecutor {
      ShopTransactionResult execute(TransactionContext context);
   }
}
