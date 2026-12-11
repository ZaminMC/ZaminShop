package net.zaminmc.zaminshop.config;

import net.zaminmc.zaminshop.config.menu.MenuSettings;
import net.zaminmc.zaminshop.config.menu.MenuWithItemSettings;
import org.bukkit.inventory.ItemStack;

final class MenuRuntimeSettingsLoadResult {
   private final MenuWithItemSettings amountSelectorSettings;
   private final MenuSettings bulkBuySettings;
   private final MenuSettings bulkSellSettings;
   private final TransactionFailureFeedbackSettings transactionFailureFeedback;
   private final ItemStack shopMenuFillItem;

   MenuRuntimeSettingsLoadResult(
      MenuWithItemSettings amountSelectorSettings,
      MenuSettings bulkBuySettings,
      MenuSettings bulkSellSettings,
      TransactionFailureFeedbackSettings transactionFailureFeedback,
      ItemStack shopMenuFillItem
   ) {
      this.amountSelectorSettings = amountSelectorSettings;
      this.bulkBuySettings = bulkBuySettings;
      this.bulkSellSettings = bulkSellSettings;
      this.transactionFailureFeedback = transactionFailureFeedback;
      this.shopMenuFillItem = shopMenuFillItem;
   }

   MenuWithItemSettings getAmountSelectorSettings() {
      return this.amountSelectorSettings;
   }

   MenuSettings getBulkBuySettings() {
      return this.bulkBuySettings;
   }

   MenuSettings getBulkSellSettings() {
      return this.bulkSellSettings;
   }

   TransactionFailureFeedbackSettings getTransactionFailureFeedback() {
      return this.transactionFailureFeedback;
   }

   ItemStack getShopMenuFillItem() {
      return this.shopMenuFillItem;
   }
}
