package com.zamin.zaminshop.command.sell;

import com.zamin.zaminshop.common.support.BSubCommand;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.data.Callback;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.service.notification.NotificationKey;
import com.zamin.zaminshop.service.player.PlayerData;
import com.zamin.zaminshop.util.InventoryUtils;
import com.zamin.zaminshop.util.NumberUtils;
import java.util.Optional;
import org.bukkit.inventory.ItemStack;

public class SellHandSubcommand extends SellSubcommand {
   public SellHandSubcommand() {
      this.aliases.addAll(Settings.sellHandCommandAliases);
      this.correctUsage = "/sell hand [quantity]";
      this.permission = "zaminshop.sell.hand";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      if (this.delegateToHandAllWhenConfigured()) {
         return;
      }

      if (this.assertPlayerInAllowedGamemode(this.player) || this.assertPlayerInAllowedWorld(this.player) || this.assertPlayerHasItemInHand(this.player)) {
         return;
      }

      this.main.getPlayerManager().handlePlayerData(this.player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            SellHandSubcommand.this.sellHeldItem(playerData);
         }

         public void onFailure(PlayerData playerData) {
            SellHandSubcommand.this.msg(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   private boolean delegateToHandAllWhenConfigured() {
      if (!Settings.sellHandSellsAllItems) {
         return false;
      }

      String alias = Settings.sellHandAllCommandAliases.isEmpty() ? "handall" : Settings.sellHandAllCommandAliases.get(0);
      Optional<BSubCommand> handAllCommand = this.main.getSellCommand().findSubcommand(alias);
      if (!handAllCommand.isPresent()) {
         return false;
      }

      handAllCommand.get().execute(this.sender, this.args, false);
      return true;
   }

   private void sellHeldItem(PlayerData playerData) {
      ItemStack heldItem = InventoryUtils.getItemInPlayersMainHand(this.player);
      int amount = this.readAmount(heldItem);
      if (amount < 1) {
         return;
      }

      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(this.player, heldItem, Settings.sellHandExcludeFreeItems);
      if (shopItem == null) {
         this.notice(NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_SELLHAND_CANNOTSELL.toMsg());
         return;
      }

      if (!Settings.sellHandAllowAllQuantities && heldItem.getAmount() % amount > 0) {
         this.notice(NotificationKey.INVALID_COMMAND, Lang.MSG_SELLHAND_MULTIPLEQUANTITYONLY.toMsg().replace("%quantity%", String.valueOf(heldItem.getAmount())));
         return;
      }

      this.main.getShopManager().handleItemSellHand(this.player, shopItem, amount, true, true);
   }

   private int readAmount(ItemStack heldItem) {
      int amount = heldItem.getAmount();
      if (this.args.length == 0) {
         return amount;
      }

      String rawAmount = this.args[0];
      if (!NumberUtils.isPositiveInteger(rawAmount) || Integer.parseInt(rawAmount) < 1 || Integer.parseInt(rawAmount) > heldItem.getAmount()) {
         this.notice(NotificationKey.INVALID_COMMAND, Lang.MSG_SELLHAND_INVALIDQUANTITY.toMsg().replace("%max%", String.valueOf(heldItem.getAmount())));
         return -1;
      }
      return Integer.parseInt(rawAmount);
   }
}
