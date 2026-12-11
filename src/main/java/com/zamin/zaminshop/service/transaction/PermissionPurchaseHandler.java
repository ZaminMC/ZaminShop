package com.zamin.zaminshop.service.transaction;

import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.event.ShopPreTransactionEvent;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemPermission;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import com.zamin.zaminshop.hook.economy.EconomyTransactionResult;
import com.zamin.zaminshop.service.currency.CurrencyService;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.recent.RecentTransactionAction;
import com.zamin.zaminshop.util.ChatUtils;
import org.bukkit.entity.Player;

final class PermissionPurchaseHandler {
   private final ShopTransactionService transactionService;

   PermissionPurchaseHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopMenuSession session, ShopItem shopItem) {
      int requestedAmount = shopItem.getPermissions() == null ? 1 : shopItem.getPermissions().size();
      return this.transactionService.executeLocked(player, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY, shopItem, requestedAmount, (context) -> this.executeDirect(context, player, session, shopItem));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopMenuSession session, ShopItem shopItem) {
      Shop shop = shopItem.getShop();
      if (shop != null && !shop.hasBuyAccess(player)) {
         this.transactionService.notice(player, NotificationKey.ITEM_ACCESS_DENIED, Lang.MSG_ITEM_NOACCESS.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "category buy permission denied");
      }

      int amount = shopItem.getPermissions().size();
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, 1), context, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid permission price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled permission buy");
      }
      if (!this.transactionService.getPlugin().enablePermissions()) {
         this.transactionService.notice(player, NotificationKey.PERMISSION_PURCHASE_DENIED, Lang.MSG_PERMISSION_PERMISSIONSDISABLED.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PERMISSION_DISABLED, "permissions provider is disabled");
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, com.zamin.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid permission price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setPrice(price);
      if (!shopItem.isForce()) {
         for (ShopItemPermission permission : shopItem.getPermissions()) {
            if (permission.has(player)) {
               this.transactionService.notice(player, NotificationKey.PERMISSION_PURCHASE_DENIED, Lang.MSG_PERMISSION_ALREADYHAVE.toMsg().replace("%permission%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
               return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PERMISSION_ALREADY_HAVE, "player already has requested permission");
            }
         }
      } else {
         boolean hasAll = true;
         for (ShopItemPermission permission : shopItem.getPermissions()) {
            if (!permission.has(player)) {
               hasAll = false;
               break;
            }
         }

        if (hasAll) {
            this.transactionService.notice(player, NotificationKey.PERMISSION_PURCHASE_DENIED, Lang.MSG_PERMISSION_ALREADYHAVE.toMsg().replace("%permission%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
            return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PERMISSION_ALREADY_HAVE, "player already has all requested permissions");
         }
      }

      if (!this.transactionService.hasEnoughBalance(context, player, price)) {
         String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_PERMISSION_CANNOTAFFORD.toMsg();
         this.transactionService.notice(player, NotificationKey.INSUFFICIENT_FUNDS, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%price%", this.transactionService.formatPrice(context, price)).replace("%permission%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for permission buy");
      }

      if (!Settings.returnToShop) {
         com.zamin.zaminshop.util.InventoryUtils.suppressBackOnClose(player);
         player.closeInventory();
      }

      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = this.transactionService.safeWithdraw(context, context.getEconomyProvider(), player, price);
      if (!withdrawResult.isSuccess()) {
         this.transactionService.logEconomyFailure(context, withdrawResult, "withdraw failed before permission purchase");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before permission purchase");
      }
      context.markMoneyPaid(price);

      for (ShopItemPermission permission : shopItem.getPermissions()) {
         this.transactionService.getPlugin().getPermissions().playerAdd(permission.getWorld(), player, permission.getPermissionNode());
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      if (session != null) {
         this.transactionService.getPlugin().getShopManager().openShopMenu(player, session.getShop(), session.getCurrentPage(), true);
      }

      String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_PERMISSION_BOUGHTFREE.toMsg() : Lang.MSG_PERMISSION_BOUGHT.toMsg());
      this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%price%", this.transactionService.formatPrice(context, price)).replace("%permission%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
      this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("BUY_PERMISSION", "%player%", player.getName(), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId(), "%permission%", this.transactionService.formatShopItemName(shopItem, shopItem.getItem(), player)));
      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }
}
