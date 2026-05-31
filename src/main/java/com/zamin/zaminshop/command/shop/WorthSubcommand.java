package com.zamin.zaminshop.command.shop;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.ItemUtils;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class WorthSubcommand extends BSubCommand {
   public WorthSubcommand() {
      this.aliases.add("worth");
      this.aliases.add("w");
      this.correctUsage = "/zaminshop worth";
      this.permission = "zaminshop.player.worth";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      if (this.assertPlayerHasItemInHand()) {
         return;
      }

      ItemStack itemInHand = InventoryUtils.getItemInPlayersMainHand(this.player);
      this.updateHeldItemPlaceholders(itemInHand);
      List<ShopItem> matchingItems = this.main.getShopManager().findShopItemsByItemStack(this.player, itemInHand);
      if (matchingItems.isEmpty()) {
         this.msg(Lang.MSG_CMD_ZAMINSHOP_WORTH_NOTFOUND.toMsg());
         return;
      }

      ShopItem cheapestBuyItem = this.findCheapestBuyItem(matchingItems);
      ShopItem bestSellItem = this.findBestSellItem(matchingItems);
      WorthDetails worthDetails = this.createWorthDetails(cheapestBuyItem, bestSellItem);
      this.updateWorthPlaceholders(worthDetails);
      this.msg(Lang.MSG_CMD_ZAMINSHOP_WORTH_FOUND.toMsg()
         .replace("%purchasable%", worthDetails.purchasable)
         .replace("%sellable%", worthDetails.sellable)
         .replace("%buyShop%", worthDetails.buyShop)
         .replace("%buyShopId%", worthDetails.buyShopId)
         .replace("%buyPage%", worthDetails.buyPage)
         .replace("%buySlot%", worthDetails.buySlot)
         .replace("%sellShop%", worthDetails.sellShop)
         .replace("%sellShopId%", worthDetails.sellShopId)
         .replace("%sellPage%", worthDetails.sellPage)
         .replace("%sellSlot%", worthDetails.sellSlot));
   }

   boolean assertPlayerHasItemInHand() {
      ItemStack itemInHand = InventoryUtils.getItemInPlayersMainHand(this.player);
      if (itemInHand != null && itemInHand.getType() != Material.AIR) {
         return false;
      }

      this.msg(Lang.MSG_CMD_ZAMINSHOP_WORTH_NOITEM.toMsg());
      return true;
   }

   private void updateHeldItemPlaceholders(ItemStack itemInHand) {
      if (this.main.getPlaceholderContextService() == null) {
         return;
      }

      this.main.getPlaceholderContextService().setPlayerValue(this.player, "item", ItemUtils.formatItemName(itemInHand, this.player));
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "material", itemInHand.getType().name());
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "damage", String.valueOf(itemInHand.getDurability()));
   }

   private ShopItem findCheapestBuyItem(List<ShopItem> matchingItems) {
      ShopItem cheapestBuyItem = matchingItems.get(0);
      for(ShopItem shopItem : matchingItems) {
         if (shopItem.getBuyPrice() < cheapestBuyItem.getBuyPrice()) {
            cheapestBuyItem = shopItem;
         }
      }
      return cheapestBuyItem;
   }

   private ShopItem findBestSellItem(List<ShopItem> matchingItems) {
      ShopItem bestSellItem = matchingItems.get(0);
      for(ShopItem shopItem : matchingItems) {
         if (shopItem.getSellPrice() > bestSellItem.getSellPrice()) {
            bestSellItem = shopItem;
         }
      }
      return bestSellItem;
   }

   private WorthDetails createWorthDetails(ShopItem buyItem, ShopItem sellItem) {
      WorthDetails details = new WorthDetails();
      details.purchasable = buyItem.getBuyPrice(this.player) >= 0.0D
         ? Lang.MSG_CMD_ZAMINSHOP_WORTH_FOUNDPURCHASEABLE.toString().replace("%buyprice%", ChatUtils.formatCurrencyString(buyItem.getShop(), buyItem.getBuyPrice()))
         : Lang.MSG_CMD_ZAMINSHOP_WORTH_FOUNDNOTPURCHASEABLE.toString();
      details.buyShop = buyItem.getShop().getName(buyItem.getPage()).replace("%page%", String.valueOf(buyItem.getPage()));
      details.buyShopId = buyItem.getShop().getId();
      details.buyPage = String.valueOf(buyItem.getPage());
      details.buySlot = String.valueOf(buyItem.getSlot());

      details.sellable = sellItem.getSellPrice(this.player) >= 0.0D
         ? Lang.MSG_CMD_ZAMINSHOP_WORTH_FOUNDSELLABLE.toString().replace("%sellprice%", ChatUtils.formatCurrencyString(sellItem.getShop(), sellItem.getSellPrice()))
         : Lang.MSG_CMD_ZAMINSHOP_WORTH_FOUNDNOTSELLABLE.toString();
      details.sellShop = sellItem.getShop().getName(sellItem.getPage()).replace("%page%", String.valueOf(sellItem.getPage()));
      details.sellShopId = sellItem.getShop().getId();
      details.sellPage = String.valueOf(sellItem.getPage());
      details.sellSlot = String.valueOf(sellItem.getSlot());
      details.buyPrice = ChatUtils.formatCurrencyString(buyItem.getShop(), buyItem.getBuyPrice());
      details.sellPrice = ChatUtils.formatCurrencyString(sellItem.getShop(), sellItem.getSellPrice());
      return details;
   }

   private void updateWorthPlaceholders(WorthDetails details) {
      if (this.main.getPlaceholderContextService() == null) {
         return;
      }

      this.main.getPlaceholderContextService().setPlayerValue(this.player, "purchasable", details.purchasable);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "sellable", details.sellable);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "buyprice", details.buyPrice);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "sellprice", details.sellPrice);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "buyShop", details.buyShop);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "buyShopId", details.buyShopId);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "buyPage", details.buyPage);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "buySlot", details.buySlot);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "sellShop", details.sellShop);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "sellShopId", details.sellShopId);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "sellPage", details.sellPage);
      this.main.getPlaceholderContextService().setPlayerValue(this.player, "sellSlot", details.sellSlot);
   }

   private static final class WorthDetails {
      private String purchasable;
      private String sellable;
      private String buyPrice;
      private String sellPrice;
      private String buyShop;
      private String buyShopId;
      private String buyPage;
      private String buySlot;
      private String sellShop;
      private String sellShopId;
      private String sellPage;
      private String sellSlot;
   }
}
