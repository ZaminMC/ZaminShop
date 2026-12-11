package net.zaminmc.zaminshop.command.sell;

import net.zaminmc.zaminshop.common.support.ZaminSubCommand;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.NumberUtils;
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

      if (this.assertPlayerHasSellableHand(this.player) || this.assertPlayerInAllowedGamemode(this.player) || this.assertPlayerInAllowedWorld(this.player)) {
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

   /**
    * Accepts the main hand, or the offhand on 1.9+ when the main hand is empty.
    */
   private boolean assertPlayerHasSellableHand(org.bukkit.entity.Player player) {
      if (this.hasItem(InventoryUtils.getItemInPlayersMainHand(player))) {
         return false;
      }

      ItemStack offhand = InventoryUtils.getItemInPlayersOffHand(player);
      if (this.hasItem(offhand)) {
         return false;
      }

      this.notice(NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_SELLHAND_NOITEM.toMsg());
      return true;
   }

   private boolean hasItem(ItemStack itemStack) {
      return itemStack != null && itemStack.getType() != org.bukkit.Material.AIR;
   }

   private void sellHeldItem(PlayerData playerData) {
      ItemStack heldItem = InventoryUtils.getItemInPlayersMainHand(this.player);
      boolean usedOffhand = false;
      if (!this.hasItem(heldItem)) {
         ItemStack offhand = InventoryUtils.getItemInPlayersOffHand(this.player);
         if (this.hasItem(offhand)) {
            // The sell-hand transaction reads the main hand; presenting the
            // offhand item there and restoring on failure keeps the command
            // working without an offhand-aware transaction path.
            this.player.getInventory().setItemInOffHand(null);
            InventoryUtils.setItemInPlayersMainHand(this.player, offhand);
            heldItem = offhand;
            usedOffhand = true;
         }
      }

      int amount = this.readAmount(heldItem);
      if (amount < 1) {
         this.restoreOffhand(usedOffhand);
         return;
      }

      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(this.player, heldItem, Settings.sellHandExcludeFreeItems);
      if (shopItem == null) {
         this.restoreOffhand(usedOffhand);
         this.notice(NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_SELLHAND_CANNOTSELL.toMsg());
         return;
      }

      if (!Settings.sellHandAllowAllQuantities && heldItem.getAmount() % amount > 0) {
         this.restoreOffhand(usedOffhand);
         this.notice(NotificationKey.INVALID_COMMAND, Lang.MSG_SELLHAND_MULTIPLEQUANTITYONLY.toMsg().replace("%quantity%", String.valueOf(heldItem.getAmount())));
         return;
      }

      net.zaminmc.zaminshop.feature.shop.ShopTransactionResult result = this.main.getShopManager().handleItemSellHand(this.player, shopItem, amount, true, true);
      this.restoreOffhand(usedOffhand, result);
   }

   /**
    * Moves the presented item back to the offhand when the sale did not
    * complete, so a failed transaction never leaves the hand contents swapped.
    */
   private void restoreOffhand(boolean usedOffhand) {
      if (usedOffhand) {
         ItemStack presented = InventoryUtils.getItemInPlayersMainHand(this.player);
         InventoryUtils.setItemInPlayersOffHand(this.player, presented);
         InventoryUtils.setItemInPlayersMainHand(this.player, null);
      }
   }

   private void restoreOffhand(boolean usedOffhand, net.zaminmc.zaminshop.feature.shop.ShopTransactionResult result) {
      if (usedOffhand && (result == null || result.getResult() != net.zaminmc.zaminshop.feature.shop.ShopTransactionResult.ShopTransactionResultType.SUCCESS)) {
         this.restoreOffhand(true);
      }
   }

   private boolean delegateToHandAllWhenConfigured() {
      if (!Settings.sellHandSellsAllItems) {
         return false;
      }

      String alias = Settings.sellHandAllCommandAliases.isEmpty() ? "handall" : Settings.sellHandAllCommandAliases.get(0);
      Optional<ZaminSubCommand> handAllCommand = this.main.getSellCommand().findSubcommand(alias);
      if (!handAllCommand.isPresent()) {
         return false;
      }

      handAllCommand.get().execute(this.sender, this.args, false);
      return true;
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
