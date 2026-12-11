package com.zamin.zaminshop.service.transaction;

import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.event.ShopPreTransactionEvent;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.hook.economy.EconomyTransactionResult;
import com.zamin.zaminshop.service.currency.CurrencyService;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.service.sound.SoundAction;
import com.zamin.zaminshop.util.ChatUtils;
import org.bukkit.entity.Player;

final class CommandPurchaseHandler {
   private final ShopTransactionService transactionService;

   CommandPurchaseHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.transactionService.executeLocked(player, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY, shopItem, amount, (context) -> this.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      Shop shop = shopItem.getShop();
      if (shop != null && !shop.hasBuyAccess(player)) {
         if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.ITEM_ACCESS_DENIED, Lang.MSG_ITEM_NOACCESS.toMsg());
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "category buy permission denied");
      }

      context.advanceTo(TransactionState.CALCULATING);
      CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, amount), context, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid command buy price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled command buy");
      }

      amount = this.transactionService.requirePositiveAmount(context, event.getAmount(), "pre-transaction command buy amount");
      if (amount <= 0) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid command buy price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      if (!this.transactionService.hasEnoughBalance(context, player, price)) {
        if (notifyFailure) {
            String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_COMMAND_CANNOTAFFORD.toMsg();
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_FUNDS, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%price%", this.transactionService.formatPrice(context, price)).replace("%command%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem().clone(), player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for command buy");
      }

      if (shopItem.isRequireInventorySpace() && player.getInventory().firstEmpty() == -1) {
        if (notifyFailure) {
            this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.FULL_INVENTORY);
            this.transactionService.notice(player, NotificationKey.INVENTORY_FULL, Lang.MSG_ITEM_FULLINVENTORY.toMsg().replace("%price%", this.transactionService.formatPrice(context, price)).replace("%command%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem().clone(), player)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_FULL_INVENTORY, "inventory is full for command buy");
      }

      if (!Settings.returnToShop) {
         com.zamin.zaminshop.util.InventoryUtils.suppressBackOnClose(player);
         player.closeInventory();
      }

      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = this.transactionService.safeWithdraw(context, context.getEconomyProvider(), player, price);
      if (!withdrawResult.isSuccess()) {
         this.transactionService.logEconomyFailure(context, withdrawResult, "withdraw failed before command purchase");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before command purchase");
      }
      context.markMoneyPaid(price);

      int transactionAmount = amount;
      if (shopItem.isRunSingleCommand()) {
         for (String command : shopItem.getCommands()) {
            this.transactionService.dispatchShopCommand(player, shopItem, command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(transactionAmount)));
         }
      } else {
         for (int index = 0; index < amount; ++index) {
            for (String command : shopItem.getCommands()) {
               this.transactionService.dispatchShopCommand(player, shopItem, command.replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(1)));
            }
         }
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      if (notifySuccess) {
         String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_COMMAND_BOUGHTFREE.toMsg() : Lang.MSG_COMMAND_BOUGHT.toMsg());
         this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%price%", this.transactionService.formatPrice(context, price)).replace("%command%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
      }

      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("BUY_COMMAND", "%amount%", String.valueOf(amount), "%player%", player.getName(), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId(), "%command%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }
}
