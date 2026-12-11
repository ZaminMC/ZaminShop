package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.event.ShopPreTransactionEvent;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.service.sound.SoundAction;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class BuyTransactionHandler {
   private final ShopTransactionService transactionService;

   BuyTransactionHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.transactionService.executeLocked(player, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY, shopItem, amount, (context) -> this.executeDirect(context, player, shopItem, amount, notifySuccess, notifyFailure));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      Shop shop = shopItem.getShop();
      if (shop != null && !shop.hasBuyAccess(player)) {
         if (notifyFailure) {
            this.transactionService.notice(player, NotificationKey.ITEM_ACCESS_DENIED, Lang.MSG_ITEM_NOACCESS.toMsg());
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "category buy permission denied");
      }

      ItemStack itemStack = ItemUtils.applyViewerPlaceholders(player, shopItem.getItem().clone());
      context.advanceTo(TransactionState.CALCULATING);
      net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, amount), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid buy price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled buy");
      }

      amount = this.transactionService.requirePositiveAmount(context, event.getAmount(), "pre-transaction buy amount");
      if (amount <= 0) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid buy price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      itemStack.setAmount(amount);
      ItemStack purchaseItem = itemStack.clone();
      if (shopItem.isStripMeta() && !ItemUtils.isSpawner(purchaseItem)) {
         purchaseItem = ItemUtils.stripItemMeta(purchaseItem);
      }
      if (!this.transactionService.hasEnoughBalance(context, player, price)) {
         if (notifyFailure) {
            this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.INSUFFICIENT_FUNDS);
            String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_ITEM_CANNOTAFFORD.toMsg();
            this.transactionService.notice(player, NotificationKey.INSUFFICIENT_FUNDS, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)).replace("%price%", this.transactionService.formatPrice(context, price)));
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for buy");
      }

      if (!this.transactionService.canCarryItem(player, shopItem, purchaseItem, amount)) {
         if (notifyFailure) {
            this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.FULL_INVENTORY);
            this.transactionService.notice(player, NotificationKey.INVENTORY_FULL, Lang.MSG_ITEM_FULLINVENTORY.toMsg());
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_FULL_INVENTORY, "insufficient inventory space for buy");
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.setInventorySnapshot(snapshot);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = this.transactionService.safeWithdraw(context, context.getEconomyProvider(), player, price);
      if (!withdrawResult.isSuccess()) {
         this.transactionService.logEconomyFailure(context, withdrawResult, "withdraw failed before item delivery");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before item delivery");
      }
      context.markMoneyPaid(price);

      int stackSize = this.transactionService.resolveStackSize(shopItem, purchaseItem, amount);
      int leftover = InventoryUtils.addItemToInventoryExact(player, purchaseItem, stackSize);
      if (leftover > 0) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         EconomyTransactionResult refundResult = this.transactionService.safeRefundDeposit(context, player, price);
         if (!refundResult.isSuccess()) {
            this.transactionService.logEconomyFailure(context, refundResult, "refund failed after incomplete inventory add");
         }

         context.advanceTo(TransactionState.ROLLED_BACK);
         if (notifyFailure) {
            this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.FULL_INVENTORY);
            this.transactionService.notice(player, NotificationKey.INVENTORY_FULL, Lang.MSG_ITEM_FULLINVENTORY.toMsg());
         }
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_FULL_INVENTORY, "inventory add left overflow during buy");
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("BUY_ITEM", "%player%", player.getName(), "%amount%", String.valueOf(amount), "%item%", this.transactionService.formatShopItemName(shopItem, purchaseItem, player), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId()));
      player.updateInventory();
      this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.BUY_ITEM);
      if (notifySuccess) {
         String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_BOUGHTFREE.toMsg() : Lang.MSG_ITEM_BOUGHT.toMsg());
         this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, purchaseItem, player)).replace("%price%", this.transactionService.formatPrice(context, price)));
      }

      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }
}
