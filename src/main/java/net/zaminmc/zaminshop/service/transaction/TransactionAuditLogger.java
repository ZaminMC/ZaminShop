package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;

public class TransactionAuditLogger {
   private final ZaminShopPlugin main;

   public TransactionAuditLogger(ZaminShopPlugin main) {
      this.main = main;
   }

   public void log(TransactionContext context, ShopTransactionResult result) {
      if (!Settings.transactionAuditEnabled) {
         return;
      }

      boolean success = result.getResult() == ShopTransactionResult.ShopTransactionResultType.SUCCESS;
      if (success && !Settings.transactionAuditLogSuccess) {
         return;
      }

      if (!success && !Settings.transactionAuditLogFailures) {
         return;
      }

      ShopItem item = context.getShopItem();
      String shopId = item != null && item.getShop() != null ? item.getShop().getId() : "unknown";
      String itemId = item != null ? item.getId() : "unknown";
      String playerName = context.getPlayer() == null ? "unknown" : context.getPlayer().getName();
      String playerUuid = context.getPlayer() == null ? "unknown" : String.valueOf(context.getPlayer().getUniqueId());
      String message = "[TX:" + context.getTransactionId() + "] Player=" + playerName + " UUID=" + playerUuid + " Action=" + context.getAction() + " Shop=" + shopId + " Item=" + itemId + " Amount=" + context.getAmount() + " Total=" + context.getPrice() + " State=" + context.getState() + " Result=" + result.getResult() + " Duration=" + context.getDurationMillis() + "ms";
      this.main.info(message);
      if (!success && Settings.transactionSafetyDebugFailures) {
         this.main.info("TX timeline " + context.getTransactionId() + ": " + context.describeTimeline() + (context.getFailureReason() == null ? "" : " | reason=" + context.getFailureReason()));
      }
   }
}
