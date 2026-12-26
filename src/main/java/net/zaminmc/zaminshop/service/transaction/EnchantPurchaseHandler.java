package net.zaminmc.zaminshop.service.transaction;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.event.ShopPreTransactionEvent;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.hook.economy.EconomyTransactionResult;
import net.zaminmc.zaminshop.service.currency.CurrencyService;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.recent.RecentTransactionAction;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class EnchantPurchaseHandler {
   private final ShopTransactionService transactionService;

   EnchantPurchaseHandler(ShopTransactionService transactionService) {
      this.transactionService = transactionService;
   }

   ShopTransactionResult handle(Player player, ShopItem shopItem) {
      return this.transactionService.executeLocked(player, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY, shopItem, 1, (context) -> this.executeDirect(context, player, shopItem));
   }

   ShopTransactionResult executeDirect(TransactionContext context, Player player, ShopItem shopItem) {
      Shop shop = shopItem.getShop();
      if (shop != null && !shop.hasBuyAccess(player)) {
         this.transactionService.notice(player, NotificationKey.ITEM_ACCESS_DENIED, Lang.MSG_ITEM_NOACCESS.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "category buy permission denied");
      }

      ItemStack heldItem = player.getItemInHand();
      int amount = 1;
      context.advanceTo(TransactionState.CALCULATING);
      CurrencyService.CurrencyValue priceValue = this.transactionService.getPricingService().normalizePrice(this.transactionService.resolvePrice(context, player, 1), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setAmount(amount);
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid enchantment price");
      }

      double price = priceValue.getValue();
      context.setAmount(amount);
      context.setPrice(price);
      ShopPreTransactionEvent event = this.transactionService.callPreTransactionEvent(net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY, player, shopItem, amount, price);
      if (event.isCancelled()) {
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_CANCELLED, "pre-transaction event cancelled enchantment buy");
      }

      priceValue = this.transactionService.getPricingService().normalizePrice(event.getPrice(), context, net.zaminmc.zaminshop.feature.shop.ShopManager.ShopAction.BUY);
      if (!priceValue.isValid()) {
         context.setPrice(0.0D);
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_PRICE_INVALID, "invalid enchantment price after pre-transaction adjustments");
      }

      price = priceValue.getValue();
      context.setPrice(price);

      try {
         if (heldItem == null || heldItem.getType() == Material.AIR || !Settings.disableUnsafeEnchantmentCheck && !ItemUtils.canApplyEnchantment(heldItem, shopItem.getEnchantment(), Settings.allowEnchantmentLevelIncrease)) {
            this.transactionService.notice(player, NotificationKey.ENCHANTMENT_DENIED, Lang.MSG_ENCHANT_CANNOTAPPLY.toMsg().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
            return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_INAPPLICABLE, "enchantment cannot be applied to held item");
         }
      } catch (NullPointerException exception) {
         this.transactionService.notice(player, NotificationKey.ENCHANTMENT_DENIED, Lang.MSG_ENCHANT_CANNOTAPPLY.toMsg().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_INAPPLICABLE, "enchantment applicability check failed");
      }

      if (heldItem.getEnchantmentLevel(shopItem.getEnchantment()) >= shopItem.getEnchantmentLevel()) {
         this.transactionService.notice(player, NotificationKey.ENCHANTMENT_DENIED, Lang.MSG_ENCHANT_ALREADYAPPLIED.toMsg().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_ALREADY_APPLIED, "enchantment already applied at same or higher level");
      }
      if (Settings.maxEnchantments >= 0 && heldItem.getEnchantments().size() >= Settings.maxEnchantments) {
         this.transactionService.notice(player, NotificationKey.ENCHANTMENT_DENIED, Lang.MSG_ENCHANT_MAX.toMsg().replace("%amount%", String.valueOf(Settings.maxEnchantments)));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_MAX_AMOUNT, "max enchantment count reached");
      }
      if (Settings.limitEnchantmentLevelDiff && shopItem.getEnchantmentLevel() - heldItem.getEnchantmentLevel(shopItem.getEnchantment()) > 1) {
         this.transactionService.notice(player, NotificationKey.ENCHANTMENT_DENIED, Lang.MSG_ENCHANT_LEVELDIFF.toMsg().replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())).replace("%level%", String.valueOf(shopItem.getEnchantmentLevel() - 1)));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_LEVEL_DIFF, "enchantment level difference exceeds allowed limit");
      }
      if (shopItem.getEnchantmentStackSizeLimit() > 0 && heldItem.getAmount() > shopItem.getEnchantmentStackSizeLimit()) {
         this.transactionService.notice(player, NotificationKey.ENCHANTMENT_DENIED, Lang.MSG_ENCHANT_TOOMANY.toMsg().replace("%amount%", String.valueOf(shopItem.getEnchantmentStackSizeLimit())));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ENCHANTMENT_TOO_MANY_ITEMS, "held stack exceeds enchantment stack size limit");
      }
      if (!this.transactionService.hasEnoughBalance(context, player, price)) {
         String message = shopItem.getMessageCannotAfford() != null ? ChatUtils.fixColors(shopItem.getMessageCannotAfford()) : Lang.MSG_ENCHANT_CANNOTAFFORD.toMsg();
         this.transactionService.notice(player, NotificationKey.INSUFFICIENT_FUNDS, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%price%", this.transactionService.formatPrice(context, price)).replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_NO_MONEY, "insufficient balance for enchantment buy");
      }

      if (!Settings.returnToShop) {
         net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin plugin = net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin.getInstance();
         if (plugin != null && plugin.getMenuNavigationService() != null && plugin.getPlayerManager() != null && plugin.getPlayerManager().isPlayerLoaded(player)) {
            try {
               plugin.getMenuNavigationService().suppressCurrentClose(player, plugin.getPlayerManager().getPlayerData(player));
            } catch (net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
            }
         }
         player.closeInventory();
      }

      context.advanceTo(TransactionState.READY_TO_COMMIT);
      context.advanceTo(TransactionState.COMMITTING);
      EconomyTransactionResult withdrawResult = this.transactionService.safeWithdraw(context, context.getEconomyProvider(), player, price);
      if (!withdrawResult.isSuccess()) {
         this.transactionService.logEconomyFailure(context, withdrawResult, "withdraw failed before enchantment purchase");
         this.transactionService.sendMessage(player, Lang.MSG_ERROR.toMsg());
         return this.transactionService.fail(context, ShopTransactionResult.ShopTransactionResultType.FAILURE_ECONOMY_ERROR, "withdraw failed before enchantment purchase");
      }
      context.markMoneyPaid(price);

      heldItem.addUnsafeEnchantment(shopItem.getEnchantment(), shopItem.getEnchantmentLevel());

      // Delivery is complete; the emergency rollback must not touch it anymore.
      context.clearRollbackData();
      String message = shopItem.getMessageBuy() != null ? ChatUtils.fixColors(shopItem.getMessageBuy()) : (Settings.useDifferentMessagesForFreeItems && price == 0.0D ? Lang.MSG_ENCHANT_BOUGHTFREE.toMsg() : Lang.MSG_ENCHANT_BOUGHT.toMsg());
      this.transactionService.sendMessage(player, message.replace("%prefix%", this.transactionService.messagePrefix()).replace("%price%", this.transactionService.formatPrice(context, price)).replace("%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
      this.transactionService.getPlugin().logTransaction(this.transactionService.transactionLogMessage("BUY_ENCHANTMENT", "%player%", player.getName(), "%price%", this.transactionService.formatPrice(context, price), "%shop%", shop.getId(), "%enchantment%", ChatUtils.formatEnchantmentName(shopItem.getEnchantment())));
      this.transactionService.runCommandsOnSuccess(player, shopItem.getCommandsOnBuyConsole(), shopItem.getCommandsOnBuy(), amount);
      this.transactionService.getPlugin().getRecentTransactionService().record(player, shopItem, RecentTransactionAction.BUY, amount, price);
      return this.transactionService.completeTransaction(context, ShopTransactionResult.ShopTransactionResultType.SUCCESS);
   }
}
