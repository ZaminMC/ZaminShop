package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.ShopMenuSession;
import org.bukkit.entity.Player;

final class ShopTransactionActionService {
   private final ZaminShopPlugin plugin;

   ShopTransactionActionService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   ShopTransactionResult buyItem(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.plugin.getTransactionService().handleItemBuy(player, shopItem, amount, silent);
   }

   ShopTransactionResult sellItem(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.plugin.getTransactionService().handleItemSell(player, shopItem, amount, silent, sellAll);
   }

   ShopTransactionResult sellHand(Player player, ShopItem shopItem, int amount, boolean silent, boolean sellAll) {
      return this.plugin.getTransactionService().handleItemSellHand(player, shopItem, amount, silent, sellAll);
   }

   ShopTransactionResult sellAll(Player player, ShopItem shopItem, boolean silent) {
      return this.plugin.getTransactionService().handleItemSellAll(player, shopItem, silent);
   }

   ShopTransactionResult buyCommand(Player player, ShopItem shopItem, int amount, boolean silent) {
      return this.plugin.getTransactionService().handleCommandBuy(player, shopItem, amount, silent);
   }

   ShopTransactionResult buyEnchantment(Player player, ShopItem shopItem) {
      return this.plugin.getTransactionService().handleEnchantmentBuy(player, shopItem);
   }

   ShopTransactionResult buyPermission(Player player, ShopMenuSession session, ShopItem shopItem) {
      return this.plugin.getTransactionService().handlePermissionBuy(player, session, shopItem);
   }
}
