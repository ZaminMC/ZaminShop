package net.zaminmc.zaminshop.service.currency;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Settings;
import net.zaminmc.zaminshop.feature.shop.ShopManager;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.CurrencySelectionMenu;
import net.zaminmc.zaminshop.gui.menu.MenuSession;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.InventoryUtils;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/**
 * Keeps short-lived provider choices between GUI stages without coupling
 * transaction code to inventory rendering.
 */
public final class CurrencySelectionService {
   private final ZaminShopPlugin plugin;
   private final CurrencyResolutionService resolver;
   private final Map<UUID, Selection> selections = new ConcurrentHashMap<UUID, Selection>();

   public CurrencySelectionService(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.resolver = new CurrencyResolutionService(plugin);
   }

   public boolean shouldSelect(Player player, ShopItem item, ShopManager.ShopAction action) {
      if (!Settings.currencySelectionEnabled || item == null
            || item.getCurrencyProviderId() != null && !item.getCurrencyProviderId().isEmpty()) {
         return false;
      }
      List<CurrencyResolutionService.ResolvedCurrency> available = this.resolver.resolveAvailable(item, action);
      if (available.size() <= 1) {
         return false;
      }
      Selection current = this.selections.get(player.getUniqueId());
      return current == null || !current.matches(item, action) || this.resolver.resolve(item, action, current.providerId) == null;
   }

   public boolean canTransact(Player player, ShopItem item, ShopManager.ShopAction action) {
      return this.resolver.resolve(item, action, this.getSelectedProvider(player, item, action)) != null;
   }

   public boolean open(Player player, PlayerData playerData, ShopItem item, ShopManager.ShopAction action, int amount, MenuSession source) {
      List<CurrencyResolutionService.ResolvedCurrency> available = this.resolver.resolveAvailable(item, action);
      if (available.size() <= 1) {
         return false;
      }
      CurrencySelectionMenu menu = new CurrencySelectionMenu(player, playerData, item, action, amount, source, available);
      InventoryUtils.openInventory(player, playerData, menu.getInventory(), menu);
      return true;
   }

   public void select(Player player, ShopItem item, ShopManager.ShopAction action, String providerId) {
      this.selections.put(player.getUniqueId(), new Selection(item, action, providerId));
   }

   public String getSelectedProvider(Player player, ShopItem item, ShopManager.ShopAction action) {
      if (player == null) {
         return null;
      }
      Selection selection = this.selections.get(player.getUniqueId());
      return selection != null && selection.matches(item, action) ? selection.providerId : null;
   }

   public void transactionFinished(Player player) {
      if (player != null && !Settings.currencySelectionRememberLastProvider) {
         this.selections.remove(player.getUniqueId());
      }
   }

   public void clear(Player player) {
      if (player != null) {
         this.selections.remove(player.getUniqueId());
      }
   }

   public void clearAll() {
      this.selections.clear();
   }

   private static final class Selection {
      private final String shopId;
      private final String packId;
      private final String itemId;
      private final ShopManager.ShopAction action;
      private final String providerId;

      private Selection(ShopItem item, ShopManager.ShopAction action, String providerId) {
         this.shopId = item.getShop().getId();
         this.packId = item.getShop().getPackId();
         this.itemId = item.getId();
         this.action = action;
         this.providerId = providerId;
      }

      private boolean matches(ShopItem item, ShopManager.ShopAction requestedAction) {
         return item != null && item.getShop() != null && requestedAction == this.action
            && this.shopId.equalsIgnoreCase(item.getShop().getId())
            && this.packId.equalsIgnoreCase(item.getShop().getPackId())
            && this.itemId.equalsIgnoreCase(item.getId());
      }
   }
}
