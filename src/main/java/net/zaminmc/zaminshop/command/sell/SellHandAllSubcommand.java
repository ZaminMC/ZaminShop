package net.zaminmc.zaminshop.command.sell;

import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.data.Callback;
import net.zaminmc.zaminshop.feature.shop.SellAllResults;
import net.zaminmc.zaminshop.feature.shop.ShopTransactionResult;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.util.NmsUtils;
import net.zaminmc.zaminshop.util.NmsVersion;
import org.bukkit.inventory.ItemStack;

public class SellHandAllSubcommand extends SellSubcommand {
   public SellHandAllSubcommand() {
      this.aliases.addAll(Settings.sellHandAllCommandAliases);
      this.correctUsage = "/sell handall";
      this.permission = "zaminshop.sell.hand.all";
      this.senderMustBePlayer = true;
   }

   public void execute() {
      if (this.assertPlayerInAllowedGamemode(this.player) || this.assertPlayerInAllowedWorld(this.player) || this.assertPlayerHasItemInHand(this.player)) {
         return;
      }

      this.main.getPlayerManager().handlePlayerData(this.player, new Callback<PlayerData>() {
         public void onSuccess(PlayerData playerData) {
            SellHandAllSubcommand.this.sellMatchingHeldItems(playerData);
         }

         public void onFailure(PlayerData playerData) {
            SellHandAllSubcommand.this.msg(Lang.MSG_ERROR.toMsg());
         }
      });
   }

   private void sellMatchingHeldItems(PlayerData playerData) {
      ItemStack heldItem = InventoryUtils.getItemInPlayersMainHand(this.player);
      ShopItem shopItem = this.main.getShopManager().findShopItemByItemStack(this.player, heldItem, Settings.sellHandExcludeFreeItems);
      if (shopItem == null) {
         this.notice(NotificationKey.ITEM_CANNOT_SELL, Lang.MSG_SELLHAND_CANNOTSELL.toMsg());
         return;
      }

      SellAllResults sellResults = new SellAllResults();
      int soldAmount = 0;
      ItemStack[] inventoryContents = this.player.getInventory().getContents();
      for(int slot = 0; slot < inventoryContents.length; slot++) {
         if (this.shouldSkipSlot(slot)) {
            continue;
         }

         ItemStack slotItem = inventoryContents[slot];
         if (!ItemUtils.compareItemStacks(heldItem, slotItem, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost())) {
            continue;
         }

         ShopTransactionResult result = this.main.getShopManager().handleItemSellAll(this.player, shopItem, false);
         if (result.getResult() == ShopTransactionResult.ShopTransactionResultType.SUCCESS) {
            soldAmount += result.getAmount();
            sellResults.addSellResult(shopItem, result.getAmount(), result.getPrice());
         }
      }

      if (soldAmount > 0) {
         this.player.updateInventory();
         this.msg(Lang.MSG_SELLHANDALL_SOLD.toMsg()
            .replace("%quantity%", String.valueOf(soldAmount))
            .replace("%item%", ItemUtils.formatItemName(heldItem, this.player))
            .replace("%price%", sellResults.getTotalEarningsList()));
      }
   }

   private boolean shouldSkipSlot(int slot) {
      boolean excludedArmorSlot = Settings.sellHandExcludeArmorSlots && slot >= 36 && slot <= 39;
      boolean excludedOffhandSlot = Settings.sellHandExcludeOffHand && NmsUtils.isNmsVersionAtLeast(NmsVersion.v1_9) && slot == 40;
      return excludedArmorSlot || excludedOffhandSlot;
   }
}
