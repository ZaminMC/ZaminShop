package net.zaminmc.zaminshop.config;

import org.bukkit.inventory.ItemStack;

/** Holder of the menu-related runtime settings. */
final class MenuRuntimeSettingsLoadResult {
   private final TransactionFailureFeedbackSettings transactionFailureFeedback;
   private final ItemStack shopMenuFillItem;

   MenuRuntimeSettingsLoadResult(TransactionFailureFeedbackSettings transactionFailureFeedback, ItemStack shopMenuFillItem) {
      this.transactionFailureFeedback = transactionFailureFeedback;
      this.shopMenuFillItem = shopMenuFillItem;
   }

   TransactionFailureFeedbackSettings getTransactionFailureFeedback() {
      return this.transactionFailureFeedback;
   }

   ItemStack getShopMenuFillItem() {
      return this.shopMenuFillItem;
   }
}
