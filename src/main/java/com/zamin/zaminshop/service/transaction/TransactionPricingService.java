package com.zamin.zaminshop.service.transaction;

import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.ShopManager;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.hook.economy.EconomyProvider;
import com.zamin.zaminshop.service.currency.CurrencyResolutionService;
import com.zamin.zaminshop.service.currency.CurrencyService;
import com.zamin.zaminshop.service.currency.CurrencyService.CurrencyValue;
import com.zamin.zaminshop.util.ChatUtils;
import org.bukkit.entity.Player;

final class TransactionPricingService {
   private final ShopTransactionService transactionService;
   private final CurrencyResolutionService currencyResolver;

   TransactionPricingService(ShopTransactionService transactionService, CurrencyResolutionService currencyResolver) {
      this.transactionService = transactionService;
      this.currencyResolver = currencyResolver;
   }

   CurrencyValue normalizePrice(double price, TransactionContext context, ShopManager.ShopAction action) {
      boolean payout = action == ShopManager.ShopAction.SELL || action == ShopManager.ShopAction.SELL_ALL;
      CurrencyValue normalized = CurrencyService.normalizeTransactionPrice(Settings.parsePrice(price), payout);
      if (!normalized.isValid()) {
         ShopItem shopItem = context.getShopItem();
         Player player = context.getPlayer();
         String shopId = shopItem != null && shopItem.getShop() != null ? shopItem.getShop().getId() : "unknown";
         String itemId = shopItem != null ? shopItem.getId() : "unknown";
         String playerName = player != null ? player.getName() : "unknown";
         context.setFailureReason(normalized.getReason());
         this.transactionService.getPlugin().warning(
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

   CurrencyValue normalizeBalance(double balance) {
      return CurrencyService.normalizeBalance(balance);
   }

   double resolvePrice(TransactionContext context, Player player, int amount) {
      return this.currencyResolver.resolvePrice(context.getShopItem(), context.getAction(), player, amount, context.getCurrencyProviderId());
   }

   String formatPrice(TransactionContext context, double price) {
      return ChatUtils.formatCurrencyString(context.getEconomyProvider(), price);
   }

   String formatBalance(EconomyProvider provider, Player player) {
      return ChatUtils.formatCurrencyString(provider, provider.getBalance(player));
   }
}
