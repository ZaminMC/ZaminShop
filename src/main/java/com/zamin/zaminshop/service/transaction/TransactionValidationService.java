package com.zamin.zaminshop.service.transaction;

import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.feature.shop.ShopTransactionResult;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.service.limit.SellLimitCheckResult;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.suspicious.SuspiciousCheckResult;
import org.bukkit.entity.Player;

final class TransactionValidationService {
   private final ShopTransactionService transactionService;

   TransactionValidationService(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   int requirePositiveAmount(TransactionContext context, int requestedAmount, String reason) {
      if (requestedAmount > 0) {
         return requestedAmount;
      }

      context.setAmount(0);
      this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, reason + " was " + requestedAmount);
      return 0;
   }

   boolean enforceSellLimits(Player player, ShopItem shopItem, int amount, double price, TransactionContext context) {
      SellLimitCheckResult checkResult = this.transactionService.getPlugin().getSellLimitService().checkSell(player, shopItem, amount, price);
      if (checkResult.isAllowed()) {
         return true;
      }

      context.setFailureReason(checkResult.getReason());
      String remainingMoney = checkResult.getRemainingMoney() == Double.MAX_VALUE ? "unlimited" : String.valueOf(checkResult.getRemainingMoney());
      String remainingItems = checkResult.getRemainingItems() == Integer.MAX_VALUE ? "unlimited" : String.valueOf(checkResult.getRemainingItems());
      if (this.transactionService.getPlugin().getPlaceholderContextService() != null) {
         this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(player, "period", checkResult.getPeriod());
         this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(player, "remaining_money", remainingMoney);
         this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(player, "remaining_items", remainingItems);
         this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(player, "reason", checkResult.getReason());
      }

      this.transactionService.notice(player, NotificationKey.SELL_LIMIT_REACHED, Lang.MSG_SELL_LIMIT_REACHED.toMsg().replace("%period%", checkResult.getPeriod()).replace("%remaining_money%", remainingMoney).replace("%remaining_items%", remainingItems));
      return false;
   }

   boolean enforceSuspiciousSellGuard(Player player, TransactionContext context) {
      SuspiciousCheckResult checkResult = this.transactionService.getPlugin().getSuspiciousTransactionService().checkSell(player);
      if (!checkResult.isBlocked()) {
         return true;
      }

      context.setFailureReason(checkResult.getReason());
      if (this.transactionService.getPlugin().getPlaceholderContextService() != null) {
         this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(player, "reason", checkResult.getReason());
      }

      this.transactionService.notice(player, NotificationKey.SUSPICIOUS_SELL_BLOCKED, Lang.MSG_SUSPICIOUS_SELL_BLOCKED.toMsg());
      return false;
   }
}
