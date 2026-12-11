package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.currency.CurrencyResolutionService;
import net.zaminmc.zaminshop.service.currency.CurrencyService;
import net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue;
import net.zaminmc.zaminshop.util.ChatUtils;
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
