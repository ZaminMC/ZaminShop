package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.ShopMenuSession;
import org.bukkit.entity.Player;

final class ShopTransactionActionService {
   private final ZaminShopPlugin plugin;

   ShopTransactionActionService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   ShopTransactionResult buyItem(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.plugin.getTransactionService().handleItemBuy(player, shopItem, amount, silent);
   }

   ShopTransactionResult buyItem(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.plugin.getTransactionService().handleItemBuy(player, shopItem, amount, notifySuccess, notifyFailure);
   }

   ShopTransactionResult sellItem(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.plugin.getTransactionService().handleItemSell(player, shopItem, amount, silent, sellAll);
   }

   ShopTransactionResult sellItem(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure, boolean sellAll) {
      return this.plugin.getTransactionService().handleItemSell(player, shopItem, amount, notifySuccess, notifyFailure, sellAll);
   }

   ShopTransactionResult sellHand(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.plugin.getTransactionService().handleItemSellHand(player, shopItem, amount, silent, sellAll);
   }

   ShopTransactionResult sellAll(Player player, ShopItem shopItem, boolean silent) {
      return this.plugin.getTransactionService().handleItemSellAll(player, shopItem, silent);
   }

   ShopTransactionResult sellAll(Player player, ShopItem shopItem, boolean notifySuccess, boolean notifyFailure) {
      return this.plugin.getTransactionService().handleItemSellAll(player, shopItem, notifySuccess, notifyFailure);
   }

   ShopTransactionResult buyCommand(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.plugin.getTransactionService().handleCommandBuy(player, shopItem, amount, silent);
   }

   ShopTransactionResult buyCommand(Player player, ShopItem shopItem, int amount, boolean notifySuccess, boolean notifyFailure) {
      return this.plugin.getTransactionService().handleCommandBuy(player, shopItem, amount, notifySuccess, notifyFailure);
   }

   ShopTransactionResult buyEnchantment(Player player, ShopItem shopItem) {
      return this.plugin.getTransactionService().handleEnchantmentBuy(player, shopItem);
   }

   ShopTransactionResult buyPermission(Player player, ShopMenuSession session, ShopItem shopItem) {
      return this.plugin.getTransactionService().handlePermissionBuy(player, session, shopItem);
   }
}
