package net.zaminmc.zaminshop.hook.placeholder;

import java.util.Locale;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import net.zaminmc.zaminshop.service.limit.SellLimitService;
import net.zaminmc.zaminshop.service.recent.RecentTransactionEntry;
import net.zaminmc.zaminshop.util.ChatUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;

public class ZaminShopPlaceholderExpansion extends PlaceholderExpansion {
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
      if (params == null || params.trim().isEmpty()) {
         return "";
      }

      String key = params.trim().toLowerCase(Locale.ROOT);
      return this.resolve(player, key, key.replace('_', '-'));
   }

   /**
    * Resolves a normalized placeholder key. Shared between PlaceholderAPI and the
    * placeholders command so both report identical values.
    *
    * <p>PlaceholderAPI keys are snake_case only ({@code %zaminshop_storage_buyable%}).
    * Dashed keys are not resolved; internal menu YAML uses kebab-case and that is
    * a separate surface.</p>
    *
    * @param player requesting player, {@code null} for console-driven lookups
    * @param key placeholder key with underscores, as written in PAPI requests
    * @param contextKey the same key with dashes for the context service lookup
    * @return the value, or {@code null} when no handler claims the key
    */
   public String resolve(Player player, String key, String contextKey) {
      // Every builtin key reads player state; console lookups get empty strings
      // exactly like the old early guard did.
      if (player == null) {
         return "";
      }

      // Snake_case is the only accepted PAPI style; dashed keys would silently
      // shadow the internal kebab-case placeholders, so they resolve to null.
      if (key.indexOf('-') >= 0) {
         return null;
      }

      SellLimitService sellLimitService = this.main.getSellLimitService();
      SellLimitService.PlayerSellLimitSnapshot snapshot = sellLimitService == null ? null : sellLimitService.getPlayerSnapshot(player.getUniqueId());
      RecentTransactionEntry latestRecent = this.main.getRecentTransactionService() == null ? null : this.main.getRecentTransactionService().getLatest(player);
      switch (key) {
            case "message_prefix":
               return this.main.getPlaceholderContextService() == null ? "" : this.main.getPlaceholderContextService().getValue(player, "prefix");
            case "daily_sell_money":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyMoney());
            case "daily_sell_money_limit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyMoneyLimit());
            case "daily_sell_money_remaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyMoneyRemaining());
            case "weekly_sell_money":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyMoney());
            case "weekly_sell_money_limit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyMoneyLimit());
            case "weekly_sell_money_remaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyMoneyRemaining());
            case "daily_items_sold":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyItemsSold());
            case "daily_items_sold_limit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyItemsLimit());
            case "daily_items_sold_remaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getDailyItemsRemaining());
            case "weekly_items_sold":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyItemsSold());
            case "weekly_items_sold_limit":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyItemsLimit());
            case "weekly_items_sold_remaining":
               return snapshot == null ? "0" : String.valueOf(snapshot.getWeeklyItemsRemaining());
            case "favorites_count":
            case "favorites":
               return this.main.getFavoriteService() == null ? "0" : String.valueOf(this.main.getFavoriteService().getCount(player));
            case "favorite_limit":
               return net.zaminmc.zaminshop.config.Settings.formatLimit(net.zaminmc.zaminshop.config.Settings.resolveFavoriteMenuLimit(player));
            case "recent_count":
               return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getEntries(player).size());
            case "recent_bought_count":
               return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getBoughtCount(player));
            case "recent_sold_count":
               return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getSoldCount(player));
            case "last_transaction_amount":
               return latestRecent == null ? "0" : String.valueOf(latestRecent.getAmount());
            case "last_transaction_price":
               return latestRecent == null ? "0" : String.valueOf(latestRecent.getPrice());
            case "last_transaction_type":
               return latestRecent == null ? "" : latestRecent.getAction().name();
            case "balance":
               return this.formatActiveBalance(player, BalanceFormat.FORMATTED, 2);
            case "eco_balance":
               return this.formatActiveBalance(player, BalanceFormat.RAW, 2);
            case "eco_balance_fixed":
               return this.formatActiveBalance(player, BalanceFormat.FIXED, 2);
            case "eco_balance_formatted":
               return this.formatActiveBalance(player, BalanceFormat.FORMATTED, 2);
            case "eco_balance_commas":
               return this.formatActiveBalance(player, BalanceFormat.COMMAS, 2);
            default:
               Integer decimalPlaces = parseBalanceDecimalPlaceholder(key);
               if (decimalPlaces != null) {
                  return this.formatActiveBalance(player, BalanceFormat.FIXED, decimalPlaces);
               }

               if (this.main.getPlaceholderContextService() != null) {
                  return this.main.getPlaceholderContextService().getValue(player, contextKey);
               }

               if (this.main.getLanguageManager() != null) {
                  String languageValue = this.main.getLanguageManager().getIfPresent("menus.placeholders." + key);
                  if (languageValue != null) {
                     return languageValue;
                  }
               }

               return null;
      }
   }

   private String formatActiveBalance(Player player, BalanceFormat format, int decimalPlaces) {
      EconomyProvider provider = this.main.getEconomyManager() == null ? null : this.main.getEconomyManager().getDefaultEconomyProvider();
      if (provider == null) {
         return "0";
      }

      double balance;
      try {
         balance = provider.getBalance(player);
      } catch (RuntimeException exception) {
         return "0";
      }

      if (!Double.isFinite(balance)) {
         return "0";
      }

      switch (format) {
         case FORMATTED:
            return ChatUtils.formatCurrencyString(provider, balance);
         case FIXED:
            return formatFixed(balance, decimalPlaces, false);
         case COMMAS:
            return formatFixed(balance, decimalPlaces, true);
         case RAW:
         default:
            return trimTrailingZeros(balance);
      }
   }

   private static Integer parseBalanceDecimalPlaceholder(String normalizedKey) {
      String prefix = "eco_balance_";
      String suffix = "dp";
      if (!normalizedKey.startsWith(prefix) || !normalizedKey.endsWith(suffix)) {
         return null;
      }

      String number = normalizedKey.substring(prefix.length(), normalizedKey.length() - suffix.length());
      if (number.isEmpty()) {
         return null;
      }

      try {
         int decimalPlaces = Integer.parseInt(number);
         return decimalPlaces < 0 || decimalPlaces > 10 ? null : decimalPlaces;
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   private static String formatFixed(double value, int decimalPlaces, boolean grouping) {
      int safeDecimalPlaces = Math.max(0, Math.min(10, decimalPlaces));
      DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
      DecimalFormat format = new DecimalFormat();
      format.setDecimalFormatSymbols(symbols);
      format.setGroupingUsed(grouping);
      format.setMinimumFractionDigits(safeDecimalPlaces);
      format.setMaximumFractionDigits(safeDecimalPlaces);
      return format.format(value);
   }

   private static String trimTrailingZeros(double value) {
      String fixed = formatFixed(value, 10, false);
      while (fixed.indexOf('.') >= 0 && fixed.endsWith("0")) {
         fixed = fixed.substring(0, fixed.length() - 1);
      }
      return fixed.endsWith(".") ? fixed.substring(0, fixed.length() - 1) : fixed;
   }

   private enum BalanceFormat {
      RAW,
      FIXED,
      FORMATTED,
      COMMAS
   }
}
