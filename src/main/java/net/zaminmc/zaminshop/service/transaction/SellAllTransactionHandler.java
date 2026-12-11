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
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class SellAllTransactionHandler {
   private final ShopTransactionService transactionService;

   SellAllTransactionHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopItem shopItem, boolean notifySuccess, boolean notifyFailure) {
      int requestedAmount = shopItem.getItem() == null ? 0 : shopItem.getItem().getAmount();
      return this.transactionService.executeLocked(player, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL_ALL, shopItem, requestedAmount, (context) -> this.executeDirect(context, player, shopItem, notifySuccess, notifyFailure));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopItem shopItem, boolean notifySuccess, boolean notifyFailure) {
      Shop shop = shopItem.getShop();
      ItemStack itemStack = shopItem.getItem().clone();
      int amount;
      double price;
      context.advanceTo(TransactionState.CALCULATING);
      if (Settings.allowAllSellAllStackSizes) {
         amount = InventoryUtils.getPlayersItemAmount(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9));
         if (amount == 0) {
            context.setAmount(0);
            context.setPrice(0.0D);
            return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player has no matching items for sell all");
         }

         price = shopItem.getSellPrice(player, context.getCurrencyProviderId()) / (double)shopItem.getOriginalStackSize() * (double)amount;
      } else {
         int stackCount = InventoryUtils.getPlayersItemAmount(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9)) / itemStack.getAmount();
         if (stackCount < 1) {
            if (notifyFailure) {
               this.transactionService.notice(player, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_ITEM_NOTENOUGH.toMsg().replace("%amount%", String.valueOf(itemStack.getAmount())).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)));
            }

            context.setAmount(0);
            context.setPrice(0.0D);
            return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "player has no full matching stacks for sell all");
         }

         amount = stackCount * itemStack.getAmount();
         price = shopItem.getSellPrice(player, context.getCurrencyProviderId()) * (double)itemStack.getAmount() / (double)shopItem.getOriginalStackSize() * (double)stackCount;
      }

      net.zaminmc.zaminshop.service.currency.CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(Settings.parsePrice(price), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL_ALL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell-all price");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL_ALL, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled sell all");
      }

      amount = this.transactionService.requirePositiveAmount(context, event.getAmount(), "pre-transaction sell-all amount");
      if (amount <= 0) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.SELL_ALL);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid sell-all price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      if (!this.transactionService.enforceSuspiciousSellGuard(player, context)) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED);
      }

      if (!this.transactionService.enforceSellLimits(player, shopItem, amount, price, context)) {
         return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_LIMIT_REACHED);
      }

      context.advanceTo(TransactionState.SNAPSHOTTING);
      ItemStack[] snapshot = InventoryUtils.cloneInventoryContents(player);
      context.setInventorySnapshot(snapshot);
      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      int removed = InventoryUtils.removeItemFromPlayerExact(player, itemStack, amount, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), Settings.sellAllExcludeArmorSlots, Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9));
      if (removed < amount) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_ITEMS, "inventory changed before sell-all removal completed");
      }

      EconomyTransactionResult depositResult = this.transactionService.safeDeposit(context, context.getEconomyProvider(), player, price);
      if (!depositResult.isSuccess()) {
         context.advanceTo(TransactionState.ROLLING_BACK);
         InventoryUtils.restoreInventoryContents(player, snapshot);
         context.advanceTo(TransactionState.ROLLED_BACK);
         this.transactionService.logEconomyFailure(context, depositResult, "deposit failed after sell-all removal");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "deposit failed after sell-all removal");
      }

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();

      this.transactionService.getPlugin().getSellLimitService().recordSell(player, shopItem, amount, price);
      this.transactionService.getPlugin().getSuspiciousTransactionService().recordSell(player, shopItem, amount, price, true);
      this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("SELL_ALL", "%player%", player.getName(), "%amount%", String.valueOf(amount), "%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId()));
      this.transactionService.getPlugin().getSoundManager().playSound(player, SoundAction.SELL_ALL_ITEM);
      if (notifySuccess) {
         String message = shopItem.getMessageSellAll() != null ? ChatUtils.fixColors(shopItem.getMessageSellAll()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ITEM_SOLDALLFREE.toMsg() : Lang.MSG_ITEM_SOLDALL.toMsg());
         this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%amount%", String.valueOf(amount)).replace("%item%", this.transactionService.formatShopItemName(shopItem, itemStack, player)).replace("%price%", this.transactionService.formatPrice(context, price)));
      }

      if (Settings.closeGuiAfterSellAll) {
         net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
         if (plugin != null && plugin.getMenuNavigationService() != null && plugin.getPlayerManager() != null && plugin.getPlayerManager().isPlayerLoaded(player)) {
            try {
               plugin.getMenuNavigationService().suppressCurrentClose(player, plugin.getPlayerManager().getPlayerData(player));
            } catch (net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
            }
         }
         player.closeInventory();
      }

      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnSellConsole(), shopItem.getCommandsOnSell(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.SELL, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }
}
