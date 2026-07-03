package com.zamin.zaminshop.hook.placeholder;

import java.util.Locale;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Arrays;
import java.util.Collections;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.service.limit.SellLimitService;
import com.zamin.zaminshop.service.recent.RecentTransactionEntry;
import com.zamin.zaminshop.util.ChatUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;

public class ZaminShopPlaceholderExpansion extends PlaceholderExpansion {
   private static final Set<String> CONTEXT_KEYS = Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList("amount", "amountinput", "amountmax", "balance", "buy", "buypage", "buyprice", "buyshop", "buyshopid", "buyslot", "category", "categoryid", "categoryname", "command", "cost", "currentcategory", "currentcategoryid", "currentcategoryname", "currentitem", "currentitemid", "currentitemname", "currentshop", "currentshopid", "currentshopname", "currentshoppack", "currentshoppackid", "currentshoppackname", "currency", "currencyname", "currencybalance", "currencyicon", "currencydescription", "currencyid", "damage", "detail", "enchantment", "errors", "findingid", "gamemode", "global", "input", "item", "itemid", "items", "level", "material", "max", "maxbuyable", "menutype", "modifier", "owned", "page", "period", "permission", "player", "playerdisplayname", "playername", "playeruuid", "playerworld", "playerworldname", "prefix", "price", "purchasable", "quantity", "query", "reason", "remainingitems", "remainingmoney", "searchcount", "searchinput", "searchquery", "sell", "sellable", "sellall", "sellpage", "sellprice", "sellshop", "sellshopid", "sellslot", "severity", "shop", "shopid", "shopname", "shops", "skippeditems", "skippedshops", "transactionid", "type", "usage", "warnings", "world")));
   private final ZaminShopPlugin main;

   public ZaminShopPlaceholderExpansion(ZaminShopPlugin main) {
      this.main = main;
   }

   public String getIdentifier() {
      return "zaminshop";
   }

   public String getAuthor() {
      return String.join(", ", this.main.getDescription().getAuthors());
   }

   public String getVersion() {
      return this.main.getDescription().getVersion();
   }

   public boolean persist() {
      return true;
   }

   public String onPlaceholderRequest(Player player, String params) {
      if (player == null || params == null || params.trim().isEmpty()) {
         return "";
      } else {
         String key = normalizeKey(params);
         SellLimitService sellLimitService = this.main.getSellLimitService();
         SellLimitService.PlayerSellLimitSnapshot snapshot = sellLimitService == null ? null : sellLimitService.getPlayerSnapshot(player.getUniqueId());
         RecentTransactionEntry latestRecent = this.main.getRecentTransactionService() == null ? null : this.main.getRecentTransactionService().getLatest(player);
         switch (key) {
            case "messageprefix":
               return this.main.getPlaceholderContextService() == null ? "" : this.main.getPlaceholderContextService().getValue(player, "prefix");
            case "dailysellmoney":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyMoney());
            case "dailysellmoneylimit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyMoneyLimit());
            case "dailysellmoneyremaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyMoneyRemaining());
            case "weeklysellmoney":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyMoney());
            case "weeklysellmoneylimit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyMoneyLimit());
            case "weeklysellmoneyremaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyMoneyRemaining());
            case "dailyitemssold":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyItemsSold());
            case "dailyitemssoldlimit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyItemsLimit());
            case "dailyitemssoldremaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyItemsRemaining());
            case "weeklyitemssold":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyItemsSold());
            case "weeklyitemssoldlimit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyItemsLimit());
            case "weeklyitemssoldremaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyItemsRemaining());
            case "favoritescount":
            case "favorites":
               return this.main.getFavoriteService() == null ? "0" : String.valueOf(this.main.getFavoriteService().getCount(player));
            case "favoritelimit":
               return com.zamin.zaminshop.config.Settings.formatLimit(com.zamin.zaminshop.config.Settings.resolveFavoriteMenuLimit(player));
            case "recentcount":
               return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getEntries(player).size());
            case "recentboughtcount":
               return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getBoughtCount(player));
            case "recentsoldcount":
               return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getSoldCount(player));
            case "lasttransactionamount":
               return latestRecent == null ? "0" : String.valueOf(latestRecent.getAmount());
            case "lasttransactionprice":
               return latestRecent == null ? "0" : String.valueOf(latestRecent.getPrice());
            case "lasttransactiontype":
               return latestRecent == null ? "" : latestRecent.getAction().name();
            case "balance":
               try {
                  return this.main.getEconomyManager() == null ? "0" : ChatUtils.formatCurrencyString(this.main.getEconomyManager().getDefaultEconomyProvider(), this.main.getEconomyManager().getDefaultEconomyProvider().getBalance(player));
               } catch (RuntimeException ignored) {
                  return "0";
               }
            default:
               if (this.main.getPlaceholderContextService() != null && CONTEXT_KEYS.contains(key)) {
                  return this.main.getPlaceholderContextService().getValue(player, key);
               }

               if (this.main.getLanguageManager() != null) {
                  String languageValue = this.main.getLanguageManager().getIfPresent("menus.placeholders." + params.toLowerCase(Locale.ROOT));
                  if (languageValue != null) {
                     return languageValue;
                  }
               }

               return null;
         }
      }
   }

   private static String normalizeKey(String value) {
      return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
   }
}
