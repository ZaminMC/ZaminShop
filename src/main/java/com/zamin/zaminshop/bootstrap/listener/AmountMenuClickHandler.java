package com.zamin.zaminshop.bootstrap.listener;

import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.gui.menu.BulkAmountSelectorMenu;
import com.zamin.zaminshop.gui.menu.MenuSession;
import com.zamin.zaminshop.service.player.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * Routes amount selector and bulk selector clicks into the configured click
 * actions. All amount behavior ([amount] set/add/remove, [amount-input],
 * [amount_confirm], bulk menus) lives in the action tags; this class holds no
 * behavior of its own.
 */
final class AmountMenuClickHandler {
   private final ConfiguredActionHandler configuredActionHandler;

   AmountMenuClickHandler(ConfiguredActionHandler configuredActionHandler) {
      this.configuredActionHandler = configuredActionHandler;
   }

   void clickAmountSelector(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      this.configuredActionHandler.handle(player, slot, clickType, playerData, menuSession, ((com.zamin.zaminshop.gui.menu.AmountSelectorMenu)menuSession).getShopItem());
   }

   void clickBulkBuy(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      this.configuredActionHandler.handle(player, slot, clickType, playerData, menuSession, ((BulkAmountSelectorMenu)menuSession).getShopItem());
   }

   void clickBulkSell(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession menuSession) {
      this.configuredActionHandler.handle(player, slot, clickType, playerData, menuSession, ((BulkAmountSelectorMenu)menuSession).getShopItem());
   }

   interface ConfiguredActionHandler {
      boolean handle(Player player, int slot, ClickType clickType, PlayerData playerData, MenuSession session, ShopItem shopItem);
   }
}
