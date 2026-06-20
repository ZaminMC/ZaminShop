package com.zamin.zaminshop.gui.sell;

import org.bukkit.event.inventory.InventoryClickEvent;
import com.zamin.zaminshop.util.InventoryClickSafety;

final class SellGuiClickRules {
   private SellGuiClickRules() {
   }

   static boolean isBlockedClick(InventoryClickEvent event) {
      return InventoryClickSafety.isBlockedClickType(event.getClick()) || InventoryClickSafety.isBlockedInventoryAction(event.getAction());
   }

   static boolean isTopInventorySlot(int rawSlot, int topSize) {
      return rawSlot >= 0 && rawSlot < topSize;
   }

   static boolean isShiftTransferDisabled(SellGuiConfig config, InventoryClickEvent event) {
      return event.isShiftClick() && !config.isAllowShiftClick();
   }
}
