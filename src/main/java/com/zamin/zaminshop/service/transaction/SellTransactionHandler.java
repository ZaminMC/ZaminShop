package com.zamin.zaminshop.service.transaction;

import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.event.ShopPreTransactionEvent;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.hook.economy.EconomyTransactionResult;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.NmsUtils;
import com.zamin.zaminshop.util.NmsVersion;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class SellTransactionHandler {
   private final ShopTransactionService transactionService;

   SellTransactionHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      return this.transactionService.executeLocked(player, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.SELL, shopItem, amount, (context) -> this.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure, logTransaction));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean logTransaction) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      itemStack.setAmount(amount);
      context.advanceTo(TransactionState.CALCULATING);
      com.zamin.zaminshop.service.currency.CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, amount), context, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.SELL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.SELL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled sell");
      }

      amount = this.transactionService.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell amount");
      if (amount <= 0) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.SELL);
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

      if (InventoryUtils.getPlayersItemAmount(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) < amount) {
         if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_ITEMS, String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player does not have enough items to sell");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = InventoryUtils.removeItemFromPlayerExact(player, itemStack, amount, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9));
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_ITEMS, String.valueOf(Lang.PREFIX) + Lang.MSG_ITEM_NOTENOUGH.toString().replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before sell removal completed");
      }

      EconomyTransactionResult depositResult = this.transactionService.safeDeposit(context.getEconomyProvider(), player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.transactionService.logEconomyFailure(context, depositResult, "deposit failed after item removal");
         player.sendMessage(String.valueOf(Lang.PREFIX) + Lang.MSG_ERROR.toString());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after item removal");
      }

      this.transactionService.getPlugin().getSellLimitService().recordSell(player, shopItem, amount, price);
      this.transactionService.getPlugin().getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, false);
      if (logTransaction) {
         this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("SELL_ITEM", "%player%", player.getName(), "%amount%", String.valueOf(amount), "%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId()));
      }

      this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.SELL_ITEM);
      if (notifySuccess) {
         String message = shopItem.getMessageSell() != null ? ChatUtils.fixColors(shopItem.getMessageSell()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDFREE.toMsg() : Lang.MSG_ITEM_SOLD.toMsg());
         player.sendMessage(message.replace("%prefix%", Lang.PREFIX.toString()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)).replace("%price%", this.transactionService.formatPrice(context, price)));
      }

      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }
}
