package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuContext;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import net.zaminmc.zaminshop.service.player.PlayerData;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public final class MenuPlaceholderContextBuilder {
   private final ZaminShopPlugin plugin;

   public MenuPlaceholderContextBuilder(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public Map<String, String> createBase(Player player) {
      Map<String, String> placeholders = new LinkedHashMap<>();
      placeholders.put("%player_name%", player == null ? "" : player.getName());
      if (this.plugin != null && this.plugin.getEconomyManager() != null && this.plugin.getEconomyManager().getDefaultEconomyProvider() != null && player != null) {
         EconomyProvider provider = this.plugin.getEconomyManager().getDefaultEconomyProvider();
         String balance = ChatUtils.formatCurrencyString(provider, provider.getBalance(player));
         placeholders.put("%balance%", balance);
         placeholders.put("%zaminshop-balance%", balance);
      }
      if (this.plugin != null && this.plugin.getPlayerManager() != null && player != null && this.plugin.getPlayerManager().isPlayerLoaded(player)) {
         try {
            PlayerData playerData = this.plugin.getPlayerManager().getPlayerData(player);
            if (playerData != null && playerData.getPreferences() != null) {
               placeholders.putAll(playerData.getPreferences().asPlaceholderValues());
            }
         } catch (RuntimeException ignored) {
         }
      }
      if (this.plugin != null && this.plugin.getPlaceholderContextService() != null && player != null) {
         this.copyContextValue(player, placeholders, "input");
         this.copyContextValue(player, placeholders, "query");
         this.copyContextValue(player, placeholders, "search-input");
         this.copyContextValue(player, placeholders, "amount-input");
         this.copyContextValue(player, placeholders, "search-count", "%zaminshop-search-count%");
         this.copyContextValue(player, placeholders, "query", "%zaminshop-search-query%");
         this.copyContextValue(player, placeholders, "max");
         this.copyContextValue(player, placeholders, "max-buyable");
         this.copyContextValue(player, placeholders, "amount-max");
         this.copyContextValue(player, placeholders, "storage-buyable");
         this.copyContextValue(player, placeholders, "currency");
         this.copyContextValue(player, placeholders, "cost");
         this.copyContextValue(player, placeholders, "selected-item");
         this.copyContextValue(player, placeholders, "selected-item-name");
         this.copyContextValue(player, placeholders, "selected-item-exact");
         this.copyContextValue(player, placeholders, "selected-item-max-stack");
         this.copyContextValue(player, placeholders, "menu-mode");
      }

      return placeholders;
   }

   public Map<String, String> createMenu(Player player, int page, int maxPage, String query, int resultCount) {
      Map<String, String> placeholders = this.createBase(player);
      placeholders.put("%page%", String.valueOf(page));
      placeholders.put("%max_page%", String.valueOf(maxPage));
      placeholders.put("%zaminshop-page%", String.valueOf(page));
      placeholders.put("%zaminshop-max-page%", String.valueOf(maxPage));
      placeholders.put("%query%", query == null ? "" : query);
      placeholders.put("%zaminshop-search-query%", query == null ? "" : query);
      placeholders.put("%zaminshop-search-count%", String.valueOf(resultCount));

      return placeholders;
   }

   public Map<String, String> createShop(Player player, Shop shop, int page) {
      return this.createMenu(player, page, Math.max(1, shop == null ? 1 : shop.getPages()), null, 0);
   }

   public Map<String, String> createListEntry(Player player, ConfiguredListMenu.Entry entry) {
      if (entry == null || entry.getItem() == null) {
         return this.createBase(player);
      } else {
         Map<String, String> placeholders = this.createBase(player);
         ShopItem item = entry.getItem();
         Shop shop = item.getShop();
         String itemName = ItemUtils.formatItemName(item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder(), player);
         placeholders.put("%zaminshop-item%", itemName);
         placeholders.put("%zaminshop-shop-name%", shop == null ? "" : ChatColor.stripColor(ChatUtils.fixColors(shop.getName().replace("%page%", String.valueOf(item.getPage())))));
         placeholders.put("%zaminshop-buyprice%", shop == null ? String.valueOf(item.getBuyPrice(player)) : ChatUtils.formatCurrencyString(shop, item.getBuyPrice(player)));
         placeholders.put("%zaminshop-sellprice%", shop == null ? String.valueOf(item.getSellPrice(player)) : ChatUtils.formatCurrencyString(shop, item.getSellPrice(player)));
         placeholders.put("%zaminshop-favorites%", String.valueOf(this.plugin.getFavoriteService().getCount(player)));
         placeholders.put("%zaminshop-favorite-limit%", net.zaminmc.zaminshop.config.Settings.formatLimit(net.zaminmc.zaminshop.config.Settings.resolveFavoriteMenuLimit(player)));
         placeholders.put("%zaminshop-recent-count%", String.valueOf(this.plugin.getRecentTransactionService().getEntries(player).size()));
         placeholders.put("%zaminshop-buy-count%", String.valueOf(this.plugin.getRecentTransactionService().getBoughtCount(player)));
         placeholders.put("%zaminshop-favorited-since%", "-");
         RecentTransactionEntry recentEntry = entry.getRecentEntry();
         placeholders.put("%zaminshop-last-used%", recentEntry == null ? "-" : (new SimpleDateFormat("yyyy-MM-dd HH:mm")).format(new java.util.Date(recentEntry.getTimestamp())));
         return placeholders;
      }
   }

   public ZMenuContext createContext(Player player, MenuSession session, Shop shop, ShopItem shopItem, Map<String, String> placeholders) {
      return new ZMenuContext(this.plugin, player, session, shop, shopItem, placeholders == null ? Collections.emptyMap() : placeholders);
   }

   private void copyContextValue(Player player, Map<String, String> placeholders, String key) {
      String value = this.plugin.getPlaceholderContextService().getValue(player, key);
      if (value != null) {
         placeholders.put("%" + key + "%", value);
      }
   }

   private void copyContextValue(Player player, Map<String, String> placeholders, String key, String placeholderKey) {
      String value = this.plugin.getPlaceholderContextService().getValue(player, key);
      if (value != null && placeholderKey != null && !placeholderKey.isEmpty()) {
         placeholders.put(placeholderKey, value);
      }
   }
}
