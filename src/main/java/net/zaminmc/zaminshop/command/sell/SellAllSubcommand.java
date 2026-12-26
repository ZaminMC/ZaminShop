package net.zaminmc.zaminshop.command.sell;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.feature.shop.SellAllResults;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class SellAllSubcommand extends SellSubcommand {
   public SellAllSubcommand() {
      this.aliases.addAll(Settings.sellAllCommandAliases);
      this.correctUsage = "/sell all [shop]";
      this.permission = "zaminshop.sell.all";
      this.senderMustBePlayer = false;
   }

   public void execute() {
      SellAllRequest request = this.createRequest();
      if (request == null) {
         return;
      }

      if (this.assertPlayerInAllowedGamemode(request.targetPlayer) || this.assertPlayerInAllowedWorld(request.targetPlayer)) {
         return;
      }

      this.main.getPlayerManager().handlePlayerData(request.targetPlayer, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            SellAllSubcommand.this.sellInventory(request);
         }

         public void onFailure(PlayerData playerData) {
            SellAllSubcommand.this.msg(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   private SellAllRequest createRequest() {
      Player targetPlayer = this.player;
      boolean sellingForOtherPlayer = false;
      if (this.args.length >= 2) {
         if (!this.assertCommandSenderHasPermission("zaminshop.sell.all.others")) {
            return null;
         }

         targetPlayer = Bukkit.getPlayer(this.args[1]);
         sellingForOtherPlayer = true;
         if (targetPlayer == null) {
            this.notice(NotificationKey.INVALID_COMMAND, Lang.MSG_INVALIDPLAYER.toMsg());
            return null;
         }
      } else if (this.player == null) {
         this.notice(NotificationKey.INVALID_COMMAND, Lang.MSG_MISSINGPLAYER.toMsg().replace("%usage%", this.correctUsage + " [player]"));
         return null;
      }

      Shop selectedShop = null;
      if (this.args.length >= 1 && !this.aliases.contains(this.args[0].toLowerCase(java.util.Locale.ROOT))) {
         selectedShop = this.main.getShopManager().getShopById(this.args[0]);
         if (selectedShop == null) {
            this.notice(NotificationKey.INVALID_SHOP, Lang.MSG_SELLALL_INVALIDSHOP.toMsg());
            return null;
         }
      }

      return new SellAllRequest(targetPlayer, sellingForOtherPlayer, selectedShop);
   }

   private void sellInventory(SellAllRequest request) {
      SellAllResults sellResults = new SellAllResults();
      int soldAmount = 0;
      ItemStack[] inventoryContents = request.targetPlayer.getInventory().getContents();
      for(int slot = 0; slot < inventoryContents.length; slot++) {
         if (this.shouldSkipSlot(slot)) {
            continue;
         }

         ItemStack itemStack = inventoryContents[slot];
         if (itemStack == null || itemStack.getType() == Material.AIR) {
            continue;
         }

         ShopItem shopItem = this.findSellableItem(request, itemStack);
         if (shopItem == null) {
            continue;
         }

         ShopTransactionResult result = this.main.getShopManager().handleItemSellAll(request.targetPlayer, shopItem, false);
         if (result.getResult() == ShopTransactionResult.ShopTransactionResultType.SUCCESS) {
            soldAmount += result.getAmount();
            sellResults.addSellResult(shopItem, result.getAmount(), result.getPrice());
         }
      }

      this.sendResult(request, soldAmount, sellResults);
   }

   private ShopItem findSellableItem(SellAllRequest request, ItemStack itemStack) {
      if (request.selectedShop != null) {
         return request.selectedShop.findShopItem(request.targetPlayer, itemStack, Settings.sellAllExcludeFreeItems);
      }
      return this.main.getShopManager().findShopItemByItemStack(request.targetPlayer, itemStack, Settings.sellAllExcludeFreeItems);
   }

   private void sendResult(SellAllRequest request, int soldAmount, SellAllResults sellResults) {
      if (soldAmount == 0) {
         if (request.sellingForOtherPlayer) {
            this.notice(NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_SELLALL_NOITEMSOTHER.toMsg().replace("%player%", request.targetPlayer.getName()));
            this.main.getNotificationService().send(request.targetPlayer, NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_SELLALL_NOITEMS.toMsg());
         } else {
            this.notice(NotificationKey.INSUFFICIENT_ITEMS, Lang.MSG_SELLALL_NOITEMS.toMsg());
         }
         return;
      }

      request.targetPlayer.updateInventory();
      Lang message = request.sellingForOtherPlayer ? Lang.MSG_SELLALL_SOLDOTHER : Lang.MSG_SELLALL_SOLD;
      this.msg(message.toMsg()
         .replace("%player%", request.targetPlayer.getName())
         .replace("%quantity%", String.valueOf(soldAmount))
         .replace("%price%", sellResults.getTotalEarningsList()));
      if (request.sellingForOtherPlayer) {
         this.msgOther(request.targetPlayer, Lang.MSG_SELLALL_SOLD.toMsg()
            .replace("%quantity%", String.valueOf(soldAmount))
            .replace("%price%", sellResults.getTotalEarningsList()));
      }
   }

   private boolean shouldSkipSlot(int slot) {
      boolean excludedArmorSlot = Settings.sellAllExcludeArmorSlots && slot >= 36 && slot <= 39;
      boolean excludedOffhandSlot = Settings.sellAllExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9) && slot == 40;
      return excludedArmorSlot || excludedOffhandSlot;
   }

   private static final class SellAllRequest {
      private final Player targetPlayer;
      private final boolean sellingForOtherPlayer;
      private final Shop selectedShop;

      private SellAllRequest(Player targetPlayer, boolean sellingForOtherPlayer, Shop selectedShop) {
         this.targetPlayer = targetPlayer;
         this.sellingForOtherPlayer = sellingForOtherPlayer;
         this.selectedShop = selectedShop;
      }
   }
}
