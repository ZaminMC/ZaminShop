package net.zaminmc.zaminshop.service.transaction;

import java.util.logging.Level;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

final class TransactionAuditService {
   private final ShopTransactionService transactionService;

   TransactionAuditService(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   void logEconomyFailure(TransactionContext context, EconomyTransactionResult result, String reason) {
      Player player = context.getPlayer();
      this.transactionService.getPlugin().severe(
         Lang.WARN_TRANSACTION_ECONOMY_FAILURE.format(
            "%transactionId%", context.getTransactionId(),
            "%player%", player.getName(),
            "%uuid%", String.valueOf(player.getUniqueId()),
            "%shop%", context.getShopItem().getShop().getId(),
            "%item%", context.getShopItem().getId(),
            "%action%", String.valueOf(context.getAction()),
            "%amount%", String.valueOf(context.getAmount()),
            "%price%", String.valueOf(context.getPrice()),
            "%reason%", reason,
            "%provider%", context.getEconomyProvider() == null ? "unavailable" : context.getEconomyProvider().getName(),
            "%details%", result.getReason()
         )
      );
      if (result.getError() != null) {
         this.transactionService.getPlugin().getLogger().log(Level.SEVERE, Lang.WARN_TRANSACTION_ECONOMY_FAILURE_TRACE.format("%transactionId%", context.getTransactionId()), result.getError());
      }
   }

   void updatePlaceholderContext(TransactionContext context) {
      if (this.transactionService.getPlugin().getPlaceholderContextService() != null && context.getPlayer() != null && context.getShopItem() != null) {
         this.transactionService.getPlugin().getPlaceholderContextService().updateItemContext(context.getPlayer(), context.getShopItem(), context.getAmount(), context.getPrice(), context.getTransactionId(), context.getFailureReason());
         this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(context.getPlayer(), "type", context.getAction().name());
         if (context.getAction() == net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL_ALL) {
            this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(context.getPlayer(), "sellall", this.transactionService.formatPrice(context, context.getPrice()));
         }
      }
   }

   void updateCurrencyPlaceholderContext(TransactionContext context) {
      if (this.transactionService.getPlugin().getPlaceholderContextService() == null || context.getPlayer() == null || context.getEconomyProvider() == null) {
         return;
      }
      ConfigurationSection provider = this.transactionService.getPlugin().getConfigCurrency().getConfig()
         .getConfigurationSection("providers." + context.getCurrencyProviderId());
      String name = provider == null ? context.getEconomyProvider().getName() : provider.getString("display-name", context.getEconomyProvider().getName());
      String icon = provider == null ? "" : provider.getString("icon.material", "");
      String description = provider == null ? "" : String.join(" ", provider.getStringList("description"));
      this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_name", name);
      this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_id", context.getCurrencyProviderId());
      this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_icon", icon);
      this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(context.getPlayer(), "currency_description", description);
      this.transactionService.getPlugin().getPlaceholderContextService().setPlayerValue(
         context.getPlayer(),
         "currency_balance",
         this.transactionService.getPricingService().formatBalance(context.getEconomyProvider(), context.getPlayer())
      );
   }
}
