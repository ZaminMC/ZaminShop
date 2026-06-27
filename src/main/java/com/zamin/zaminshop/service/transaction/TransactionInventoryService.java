package com.zamin.zaminshop.service.transaction;

import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.util.InventoryUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class TransactionInventoryService {
   boolean canCarryItem(Player player, ShopItem shopItem, ItemStack itemStack, int amount) {
      if (shopItem.isUnstack()) {
         return InventoryUtils.countEmptyInventorySlots(player) >= amount;
      }

      int stackSize = this.resolveStackSize(shopItem, itemStack, amount);
      return InventoryUtils.canPlayerCarryItem(player, itemStack, shopItem.isCompareMeta(), shopItem.isCompareModel(), shopItem.isCompareDamage(), shopItem.isCompareNbt(), shopItem.isCompareRepairCost(), stackSize);
   }

   int resolveStackSize(ShopItem shopItem, ItemStack itemStack, int amount) {
      if (shopItem.isUnstack()) {
         return 1;
      }
      if (shopItem.isStacked()) {
         return Math.min(Math.min(Math.max(amount, 1), shopItem.getMaxStackSize()), 64);
      }
      if (Settings.enforceDefaultStackSize) {
         return itemStack.getMaxStackSize();
      }
      return shopItem.getMaxStackSize();
   }
}
