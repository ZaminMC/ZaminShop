package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.event.ShopPreTransactionEvent;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class SellTransactionHandler {
   private final ShopTransactionService transactionService;

   SellTransactionHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      return this.transactionService.executeLocked(player, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL, shopItem, amount, (context) -> this.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure, logTransaction));
   }

   ShopTransactionResult handleContainerStack(Player player, ShopItem shopItem, ItemStack sourceStack, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      return this.transactionService.executeLocked(player, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL, shopItem, amount, (context) -> this.executeContainerStack(context, player, shopItem, sourceStack, amount, notifySuccess, notifyFailure, logTransaction));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      itemStack.setAmount(amount);
      context.advanceTo(TransactionState.CALCULATING);
      net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, amount), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled sell");
      }

      amount = this.transactionService.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell amount");
      if (amount <= 0) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      if (!this.transactionService.enforceSuspiciousSellGuard(player, context)) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      if (!this.transactionService.enforceSellLimits(player, shopItem, amount, price, context)) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_LIMIT_REACHED);
      }

      if (this.countSellableItems(player, itemStack, shopItem) < amount) {
        if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_ITEM_NOTENOUGH.toMsg().replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player does not have enough items to sell");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.setInventorySnapshot(snapshot);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = this.removeSellableItems(player, itemStack, amount, shopItem);
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
        if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_ITEM_NOTENOUGH.toMsg().replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before sell removal completed");
      }

      EconomyTransactionResult depositResult = this.transactionService.safeDeposit(context, context.getEconomyProvider(), player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.transactionService.logEconomyFailure(context, depositResult, "deposit failed after item removal");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after item removal");
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      this.transactionService.getPlugin().getSellLimitService().recordSell(player, shopItem, amount, price);
      this.transactionService.getPlugin().getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, false);
      if (logTransaction) {
         this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("SELL_ITEM", "%player%", player.getName(), "%amount%", String.valueOf(amount), "%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId()));
      }

      this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.SELL_ITEM);
      if (notifySuccess) {
         String message = shopItem.getMessageSell() != null ? ChatUtils.fixColors(shopItem.getMessageSell()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDFREE.toMsg() : Lang.MSG_ITEM_SOLD.toMsg());
         this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)).replace("%price%", this.transactionService.formatPrice(context, price)));
      }

      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private ShopTransactionResult executeContainerStack(TransactionContext context, Player player, ShopItem shopItem, ItemStack sourceStack, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      itemStack.setAmount(Math.max(1, amount));
      context.advanceTo(TransactionState.CALCULATING);
      net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, amount), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled sell");
      }

      amount = this.transactionService.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell amount");
      if (amount <= 0) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      if (!this.transactionService.enforceSuspiciousSellGuard(player, context)) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      if (!this.transactionService.enforceSellLimits(player, shopItem, amount, price, context)) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_LIMIT_REACHED);
      }

      if (sourceStack == null
         || sourceStack.getAmount() < amount
         || !this.matchesSellableStack(sourceStack, itemStack, shopItem)) {
         if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_ITEM_NOTENOUGH.toMsg().replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "sell gui stack did not contain enough matching items");
      }

      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult depositResult = this.transactionService.safeDeposit(context, context.getEconomyProvider(), player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.transactionService.logEconomyFailure(context, depositResult, "deposit failed for sell gui stack");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed for sell gui stack");
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      this.transactionService.getPlugin().getSellLimitService().recordSell(player, shopItem, amount, price);
      this.transactionService.getPlugin().getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, false);
      if (logTransaction) {
         this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("SELL_ITEM", "%player%", player.getName(), "%amount%", String.valueOf(amount), "%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId()));
      }

      this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.SELL_ITEM);
      if (notifySuccess) {
         String message = shopItem.getMessageSell() != null ? ChatUtils.fixColors(shopItem.getMessageSell()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDFREE.toMsg() : Lang.MSG_ITEM_SOLD.toMsg());
         this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)).replace("%price%", this.transactionService.formatPrice(context, price)));
      }

      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }

   private int countSellableItems(Player player, ItemStack itemStack, ShopItem shopItem) {
      int amount = InventoryUtils.getPlayersItemAmount(
         player,
         itemStack,
         shopItem.isCompareMeta(),
         shopItem.isCompareModel(),
         shopItem.isCompareDamage(),
         shopItem.isCompareNbt(),
         shopItem.isCompareRepairCost(),
         Settings.sellAllExcludeArmorSlots,
         Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)
      );
      if (amount > 0 || !shopItem.isCompareMeta()) {
         return amount;
      }

      return InventoryUtils.getPlayersItemAmountIgnoringDisplayText(
         player,
         itemStack,
         shopItem.isCompareMeta(),
         shopItem.isCompareModel(),
         shopItem.isCompareDamage(),
         shopItem.isCompareNbt(),
         shopItem.isCompareRepairCost(),
         Settings.sellAllExcludeArmorSlots,
         Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)
      );
   }

   private int removeSellableItems(Player player, ItemStack itemStack, int amount, ShopItem shopItem) {
      int removed = InventoryUtils.removeItemFromPlayerExact(
         player,
         itemStack,
         amount,
         shopItem.isCompareMeta(),
         shopItem.isCompareModel(),
         shopItem.isCompareDamage(),
         shopItem.isCompareNbt(),
         shopItem.isCompareRepairCost(),
         Settings.sellAllExcludeArmorSlots,
         Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)
      );
      if (removed >= amount || !shopItem.isCompareMeta()) {
         return removed;
      }

      // The display-text fallback must finish the shortfall only; requesting the
      // full amount again would strip items the shop never paid for.
      return removed + InventoryUtils.removeItemFromPlayerExactIgnoringDisplayText(
         player,
         itemStack,
         amount - removed,
         shopItem.isCompareMeta(),
         shopItem.isCompareModel(),
         shopItem.isCompareDamage(),
         shopItem.isCompareNbt(),
         shopItem.isCompareRepairCost(),
         Settings.sellAllExcludeArmorSlots,
         Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)
      );
   }

   private boolean matchesSellableStack(ItemStack sourceStack, ItemStack configuredStack, ShopItem shopItem) {
      if (ItemUtils.compareItemStacks(sourceStack, configuredStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), true)) {
         return true;
      }

      return shopItem.isCompareMeta()
         && ItemUtils.compareItemStacksIgnoringDisplayText(sourceStack, configuredStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), true);
   }
}
