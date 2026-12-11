package net.zaminmc.zaminshop.service.placeholder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import org.bukkit.entity.Player;

/**
 * Catalog of the shop placeholders exposed through PlaceholderAPI and the
 * placeholders command. Keeping names and descriptions in one place stops the
 * expansion, the context service, and the docs from drifting apart.
 *
 * <p>Both separator styles are accepted when resolving ({@code daily_sell_money}
 * and {@code daily-sell-money}) because servers have used them interchangeably.</p>
 */
public final class ShopPlaceholderRegistry {
   private final ZaminShopPlugin plugin;
   private final List<Entry> entries = new ArrayList<>();
   private final Map<String, Entry> entriesByKey = new LinkedHashMap<>();

   public ShopPlaceholderRegistry(ZaminShopPlugin plugin) {
      this.plugin = plugin;
      this.registerBuiltinEntries();
      this.registerContextEntries();
   }

   /**
    * Resolves a placeholder the same way the PlaceholderAPI expansion does.
    *
    * @return the value, or {@code null} when the key is unknown so callers can
    *         tell an empty value apart from an unsupported one
    */
   public String resolve(Player player, String params) {
      if (params == null) {
         return null;
      }

      String key = params.trim().toLowerCase(Locale.ROOT);
      if (key.isEmpty()) {
         return null;
      }

      return this.resolveValue(player, key);
   }

   /** Live value for the placeholders command; unknown keys resolve to a marker. */
   public String resolveForDisplay(Player player, Entry entry) {
      String value = this.resolveValue(player, entry.canonicalKey());
      return value == null ? "" : value;
   }

   public List<Entry> getEntries() {
      return this.entries;
   }

   private String resolveValue(Player player, String key) {
      String contextKey = key.replace('_', '-');
      return this.plugin.getPlaceholderExpansion().resolve(player, key, contextKey);
   }

   private void register(Entry entry) {
      this.entries.add(entry);
      this.entriesByKey.put(entry.canonicalKey(), entry);
   }

   private void registerBuiltinEntries() {
      this.register(new Entry("message_prefix", "Chat prefix", false));
      this.register(new Entry("player_name", "Player name", true));
      this.register(new Entry("player_display_name", "Player display name", true));
      this.register(new Entry("player_uuid", "Player UUID", true));
      this.register(new Entry("player_world", "World the player is in", true));
      this.register(new Entry("game_mode", "Player game mode", true));
      this.register(new Entry("balance", "Formatted balance of the active currency", true));
      this.register(new Entry("eco_balance", "Raw balance without formatting", true));
      this.register(new Entry("eco_balance_fixed", "Balance with two decimal places", true));
      this.register(new Entry("eco_balance_formatted", "Formatted balance (same as balance)", true));
      this.register(new Entry("eco_balance_commas", "Balance with thousands separators", true));
      this.register(new Entry("eco_balance_<dp>dp", "Balance with <dp> decimal places (0-10), e.g. eco_balance_3dp", true));
      this.register(new Entry("daily_sell_money", "Money earned from selling today", true));
      this.register(new Entry("daily_sell_money_limit", "Daily money sell limit", true));
      this.register(new Entry("daily_sell_money_remaining", "Remaining daily money sell limit", true));
      this.register(new Entry("weekly_sell_money", "Money earned from selling this week", true));
      this.register(new Entry("weekly_sell_money_limit", "Weekly money sell limit", true));
      this.register(new Entry("weekly_sell_money_remaining", "Remaining weekly money sell limit", true));
      this.register(new Entry("daily_items_sold", "Items sold today", true));
      this.register(new Entry("daily_items_sold_limit", "Daily item sell limit", true));
      this.register(new Entry("daily_items_sold_remaining", "Remaining daily item sell limit", true));
      this.register(new Entry("weekly_items_sold", "Items sold this week", true));
      this.register(new Entry("weekly_items_sold_limit", "Weekly item sell limit", true));
      this.register(new Entry("weekly_items_sold_remaining", "Remaining weekly item sell limit", true));
      this.register(new Entry("favorites_count", "Favorite item count", true));
      this.register(new Entry("favorite_limit", "Favorite menu limit", true));
      this.register(new Entry("recent_count", "Recent transaction count", true));
      this.register(new Entry("recent_bought_count", "Recent purchase count", true));
      this.register(new Entry("recent_sold_count", "Recent sale count", true));
      this.register(new Entry("last_transaction_amount", "Last transaction item amount", true));
      this.register(new Entry("last_transaction_price", "Last transaction price", true));
      this.register(new Entry("last_transaction_type", "Last transaction action (BUY/SELL)", true));
   }

   private void registerContextEntries() {
      this.register(new Entry("menu_type", "Name of the menu the player has open", true));
      this.register(new Entry("page", "Current menu page", true));
      this.register(new Entry("query", "Current search query", true));
      this.register(new Entry("search_count", "Result count of the last search", true));
      this.register(new Entry("search_input", "Last search text entered", true));
      this.register(new Entry("shop", "Current shop id", true));
      this.register(new Entry("shop_id", "Current shop id", true));
      this.register(new Entry("shop_name", "Current shop display name", true));
      this.register(new Entry("category", "Current category display name", true));
      this.register(new Entry("category_id", "Current category id", true));
      this.register(new Entry("category_name", "Current category display name", true));
      this.register(new Entry("current_shop_pack", "Current shop pack display name", true));
      this.register(new Entry("current_shop_pack_id", "Current shop pack folder id", true));
      this.register(new Entry("current_shop_pack_name", "Current shop pack display name", true));
      this.register(new Entry("item", "Current item display name", true));
      this.register(new Entry("item_id", "Current shop item id", true));
      this.register(new Entry("amount", "Current item amount", true));
      this.register(new Entry("quantity", "Current item amount (alias of amount)", true));
      this.register(new Entry("price", "Last transaction price", true));
      this.register(new Entry("buy_price", "Current item buy price", true));
      this.register(new Entry("sell_price", "Current item sell price", true));
      this.register(new Entry("material", "Current item material name", true));
      this.register(new Entry("damage", "Current item durability data", true));
      this.register(new Entry("owned", "Whether the player owns the current permission item (true/false)", true));
      this.register(new Entry("enchantment", "Current enchantment name", true));
      this.register(new Entry("level", "Current enchantment level", true));
      this.register(new Entry("currency_name", "Active currency display name", true));
      this.register(new Entry("currency_id", "Active currency provider id", true));
      this.register(new Entry("currency_icon", "Active currency icon material", true));
      this.register(new Entry("currency_balance", "Formatted balance of the active currency", true));
   }

   /** One documented placeholder: canonical key plus a short owner-facing description. */
   public static final class Entry {
      private final String key;
      private final String description;
      private final boolean playerRequired;

      Entry(String key, String description, boolean playerRequired) {
         this.key = key;
         this.description = description;
         this.playerRequired = playerRequired;
      }

      /** Key exactly as it is written after the {@code %zaminshop_} prefix. */
      public String canonicalKey() {
         return this.key;
      }

      public String getDescription() {
         return this.description;
      }

      public boolean isPlayerRequired() {
         return this.playerRequired;
      }

      /** Full PlaceholderAPI syntax shown in listings and docs. */
      public String toPlaceholderSyntax() {
         return "%zaminshop_" + this.key + "%";
      }
   }
}
