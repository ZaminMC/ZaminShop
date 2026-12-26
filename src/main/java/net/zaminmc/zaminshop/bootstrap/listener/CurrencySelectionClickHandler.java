package net.zaminmc.zaminshop.bootstrap.listener;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.libs.deluxemenus.menu.Menu;
import net.zaminmc.zaminshop.service.currency.CurrencySelectionHolder;
import net.zaminmc.zaminshop.service.menu.EngineMenuDataService;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.service.notification.NotificationKey;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * Continues the transaction flow after the player picked a currency provider in
 * the currency selection GUI: the stored pending request (item, action, amount)
 * is completed exactly like the pre-cutover click flow did.
 */
final class CurrencySelectionClickHandler {
   private final ZaminShopPlugin plugin;

   CurrencySelectionClickHandler(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   void handle(InventoryClickEvent event, CurrencySelectionHolder holder) {
      Player player = (Player) event.getWhoClicked();
      String providerId = holder.getProviderId(event.getRawSlot());
      if (providerId == null) {
         return;
      }

      ShopItem item = holder.getShopItem();
      ShopManager.ShopAction action = holder.getAction();
      if (item == null || action == null) {
         return;
      }

      this.plugin.getCurrencySelectionService().select(player, item, action, providerId);
      PlayerData playerData = this.tryLoad(player);
      if (playerData == null) {
         return;
      }

      if (this.plugin.getSoundManager() != null) {
         this.plugin.getSoundManager().playSound(player, net.zaminmc.zaminshop.service.sound.SoundAction.SHOP_SELECT_ITEM);
      }

      int amount = holder.getAmount();
      if (action == ShopManager.ShopAction.SELL_ALL) {
         this.plugin.getShopManager().handleItemSellAll(player, item, true);
         return;
      }

      if (action == ShopManager.ShopAction.SELL) {
         this.plugin.getShopManager().handleItemSell(player, item, Math.max(1, amount), true, true, true);
         return;
      }

      // Buy path: the purchase confirmation preference routes through the
      // confirmation menu first, then the typed dispatch runs the transaction.
      if (playerData.getPreferences() != null && playerData.getPreferences().isConfirmPurchases()
            && (item.getType() == ShopItemType.ITEM || item.getType() == ShopItemType.COMMAND)) {
         this.plugin.getShopManager().openPurchaseConfirmation(player, playerData, item, Math.max(1, amount), ShopManager.ShopAction.BUY, ShopManager.CURRENCY_SELECTION_MENU_ID);
         return;
      }

      if (item.getType() == ShopItemType.COMMAND) {
         this.plugin.getShopManager().handleCommandBuy(player, item, Math.max(1, amount), true, true);
      } else if (item.getType() == ShopItemType.PERMISSION) {
         this.plugin.getShopManager().handlePermissionBuy(player, item);
      } else if (item.getType() == ShopItemType.ENCHANTMENT) {
         this.plugin.getShopManager().handleEnchantmentBuy(player, item);
      } else {
         this.plugin.getShopManager().handleItemBuy(player, item, Math.max(1, amount), true, true);
      }
   }

   private PlayerData tryLoad(Player player) {
      if (this.plugin.getPlayerManager() == null || !this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         return null;
      }

      try {
         return this.plugin.getPlayerManager().getPlayerData(player);
      } catch (net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
         return null;
      }
   }
}
