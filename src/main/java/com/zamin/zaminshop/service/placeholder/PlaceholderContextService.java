package com.zamin.zaminshop.service.placeholder;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.config.Lang;
import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.item.ShopItem;
import com.zamin.zaminshop.feature.shop.item.ShopItemType;
import com.zamin.zaminshop.util.ChatUtils;
import com.zamin.zaminshop.util.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class PlaceholderContextService {
   private static final long VALIDATION_CONTEXT_TTL_MILLIS = 60000L;
   private static final String[] VALIDATION_KEYS = new String[]{"shops", "items", "skippedshops", "skippeditems", "warnings", "errors", "severity", "detail"};
   private static final Set<String> ZERO_DEFAULT_KEYS = new HashSet<String>(Arrays.asList("searchcount"));
   private final ZaminShopPlugin main;
   private final Map<UUID, Map<String, String>> playerValues = new ConcurrentHashMap<>();
   private final Map<String, String> globalValues = new ConcurrentHashMap<>();
   private volatile long validationUpdatedAtMillis;

   public PlaceholderContextService(ZaminShopPlugin main) {
      this.main = main;
   }

   public void clearPlayer(UUID playerId) {
      if (playerId != null) {
         this.playerValues.remove(playerId);
      }
   }

   public void clearAll() {
      this.playerValues.clear();
      this.globalValues.clear();
      this.validationUpdatedAtMillis = 0L;
   }

   public void setGlobalValue(String key, String value) {
      this.setValue(this.globalValues, key, value);
      if (isValidationKey(key)) {
         this.validationUpdatedAtMillis = System.currentTimeMillis();
      }
   }

   public void clearValidation() {
      for(String validationKey : VALIDATION_KEYS) {
         this.globalValues.remove(validationKey);
      }

      this.validationUpdatedAtMillis = 0L;
   }

   public void setValidationSummary(String shops, String items, String skippedShops, String skippedItems, String warnings, String errors) {
      this.setGlobalValue("shops", shops);
      this.setGlobalValue("items", items);
      this.setGlobalValue("skippedShops", skippedShops);
      this.setGlobalValue("skippedItems", skippedItems);
      this.setGlobalValue("warnings", warnings);
      this.setGlobalValue("errors", errors);
   }

   public void setValidationDiagnostic(String severity, String detail) {
      this.setGlobalValue("severity", severity);
      this.setGlobalValue("detail", detail);
   }

   public void setPlayerValue(Player player, String key, String value) {
      if (player != null) {
         this.setValue((Map)this.playerValues.computeIfAbsent(player.getUniqueId(), (ignored) -> new ConcurrentHashMap<>()), key, value);
      }
   }

   public void setPlayerValues(Player player, Map<String, String> values) {
      if (player != null && values != null && !values.isEmpty()) {
         Map<String, String> target = (Map)this.playerValues.computeIfAbsent(player.getUniqueId(), (ignored) -> new ConcurrentHashMap<>());

         for(Map.Entry<String, String> entry : values.entrySet()) {
            this.setValue(target, entry.getKey(), entry.getValue());
         }
      }
   }

   public String getValue(Player player, String key) {
      String normalized = canonicalKey(key);
      if (normalized.isEmpty()) {
         return "";
      } else {
         String dynamic = this.resolveDynamicValue(player, normalized);
         if (dynamic != null) {
            return dynamic;
         } else if (player != null) {
            Map<String, String> playerContext = (Map)this.playerValues.get(player.getUniqueId());
            if (playerContext != null && playerContext.containsKey(normalized)) {
               return (String)playerContext.get(normalized);
            }

            if (normalized.equals("player")) {
               Map<String, String> fallback = (Map)this.playerValues.get(player.getUniqueId());
               if (fallback != null && fallback.containsKey("playername")) {
                  return (String)fallback.get("playername");
               }
            }
         }

         if (isValidationKey(normalized) && this.isValidationExpired()) {
            return "";
         }

         String globalValue = (String)this.globalValues.get(normalized);
         return globalValue != null ? globalValue : defaultValue(normalized);
      }
   }

   public void updateMenuContext(Player player, String menuType, Shop shop, int page, String query) {
      this.updateMenuContext(player, menuType, shop, page, query, shop == null ? null : shop.getPackId());
   }

   public void updateMenuContext(Player player, String menuType, Shop shop, int page, String query, String shopPackKey) {
      if (player != null) {
         this.setPlayerValue(player, "menu_type", menuType);
         this.setPlayerValue(player, "page", page <= 0 ? "" : String.valueOf(page));
         this.setPlayerValue(player, "query", query);
         this.setPlayerValue(player, "search_count", "0");
         this.applyShopPackContext(player, shopPackKey);
         if (shop != null) {
            this.setPlayerValue(player, "shop", shop.getId());
            this.setPlayerValue(player, "shop_id", shop.getId());
            this.setPlayerValue(player, "shop_name", shop.getName().replace("%page%", String.valueOf(page <= 0 ? 1 : page)));
            this.setPlayerValue(player, "category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "category_id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "category_name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current_category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current_category_id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "current_category_name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current_shop", shop.getId());
            this.setPlayerValue(player, "current_shop_id", shop.getId());
            this.setPlayerValue(player, "current_shop_name", shop.getName().replace("%page%", String.valueOf(page <= 0 ? 1 : page)));
         }
      }
   }

   public void updateItemContext(Player player, ShopItem item, int amount, Double price, String transactionId, String reason) {
      if (player != null && item != null) {
         Shop shop = item.getShop();
         this.applyShopPackContext(player, shop == null ? null : shop.getPackId());
         ItemStack reference = item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder();
         this.setPlayerValue(player, "item", ItemUtils.formatItemName(reference, player));
         this.setPlayerValue(player, "item_id", item.getId());
         this.setPlayerValue(player, "amount", amount > 0 ? String.valueOf(amount) : "");
         this.setPlayerValue(player, "quantity", amount > 0 ? String.valueOf(amount) : "");
         this.setPlayerValue(player, "price", price == null || shop == null ? "" : ChatUtils.formatCurrencyString(shop, price));
         this.setPlayerValue(player, "transaction_id", transactionId);
         this.setPlayerValue(player, "reason", reason);
         if (shop != null) {
            this.setPlayerValue(player, "shop", shop.getId());
            this.setPlayerValue(player, "shop_id", shop.getId());
            this.setPlayerValue(player, "shop_name", shop.getName().replace("%page%", String.valueOf(item.getPage())));
            this.setPlayerValue(player, "category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "category_id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "category_name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "page", String.valueOf(item.getPage()));
            this.setPlayerValue(player, "current_category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current_category_id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "current_category_name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current_shop", shop.getId());
            this.setPlayerValue(player, "current_shop_id", shop.getId());
            this.setPlayerValue(player, "current_shop_name", shop.getName().replace("%page%", String.valueOf(item.getPage())));
         }

         if (reference != null) {
            this.setPlayerValue(player, "material", reference.getType().name());
            this.setPlayerValue(player, "damage", String.valueOf(reference.getDurability()));
         }

         if (shop != null) {
            this.setPlayerValue(player, "buy_price", ChatUtils.formatCurrencyString(shop, item.getBuyPrice(player)));
            this.setPlayerValue(player, "sell_price", ChatUtils.formatCurrencyString(shop, item.getSellPrice(player)));
            this.setPlayerValue(player, "buy", ChatUtils.formatCurrencyString(shop, item.getBuyPrice(player)));
            this.setPlayerValue(player, "sell", ChatUtils.formatCurrencyString(shop, item.getSellPrice(player)));
         }

         if (item.getType() == ShopItemType.COMMAND) {
            this.setPlayerValue(player, "command", ItemUtils.formatItemName(item.getItem(), player));
         } else if (item.getType() == ShopItemType.PERMISSION) {
            this.setPlayerValue(player, "permission", ItemUtils.formatItemName(item.getItem(), player));
            this.setPlayerValue(player, "owned", item.getPermissions() == null || item.getPermissions().isEmpty() ? "" : "");
         } else if (item.getType() == ShopItemType.ENCHANTMENT && item.getEnchantment() != null) {
            this.setPlayerValue(player, "enchantment", ChatUtils.formatEnchantmentName(item.getEnchantment()));
            this.setPlayerValue(player, "level", String.valueOf(item.getEnchantmentLevel()));
         }

         this.setPlayerValue(player, "current_item", ItemUtils.formatItemName(reference, player));
         this.setPlayerValue(player, "current_item_id", item.getId());
         this.setPlayerValue(player, "current_item_name", ItemUtils.formatItemName(reference, player));
      }
   }

   public void updateAmountSelectorContext(Player player, ShopItem item, int amount) {
      if (player == null || item == null) {
         return;
      }

      this.updateMenuContext(player, "AMOUNT_SELECTION", item.getShop(), item.getPage(), null, item.getShop() == null ? null : item.getShop().getPackId());
      ItemStack reference = item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder();
      String formattedItemName = reference == null ? "" : ItemUtils.formatItemName(reference, player);
      this.setPlayerValue(player, "item", formattedItemName);
      this.setPlayerValue(player, "item_id", item.getId());
      this.setPlayerValue(player, "amount", amount > 0 ? String.valueOf(amount) : "");
      this.setPlayerValue(player, "quantity", amount > 0 ? String.valueOf(amount) : "");
      this.setPlayerValue(player, "current_item", formattedItemName);
      this.setPlayerValue(player, "current_item_id", item.getId());
      this.setPlayerValue(player, "current_item_name", formattedItemName);
      if (reference != null) {
         this.setPlayerValue(player, "material", reference.getType().name());
         this.setPlayerValue(player, "damage", String.valueOf(reference.getDurability()));
      }
   }

   private String resolveDynamicValue(Player player, String normalized) {
      if (normalized.equals("prefix")) {
         return this.main == null || this.main.getLanguageManager() == null ? Lang.PREFIX.getDefaultValue() : this.main.getLanguageManager().getPrefix();
      } else if (player == null) {
         return null;
      } else if (normalized.equals("player") || normalized.equals("playername")) {
         return player.getName();
      } else if (normalized.equals("playerdisplayname")) {
         return player.getDisplayName();
      } else if (normalized.equals("playeruuid")) {
         return String.valueOf(player.getUniqueId());
      } else if (normalized.equals("playerworld") || normalized.equals("playerworldname") || normalized.equals("world")) {
         return player.getWorld().getName();
      } else if (normalized.equals("gamemode")) {
         return player.getGameMode().toString().toLowerCase();
      } else if (normalized.equals("balance")) {
         return this.main.getEconomyManager() == null || this.main.getEconomyManager().getDefaultEconomyProvider() == null ? "" : ChatUtils.formatCurrencyString(this.main.getEconomyManager().getDefaultEconomyProvider(), this.main.getEconomyManager().getDefaultEconomyProvider().getBalance(player));
      } else if (normalized.equals("confirmpurchases")) {
         return this.resolvePreferenceMode(player, "confirm-purchases");
      } else if (normalized.equals("returntoshop")) {
         return this.resolvePreferenceMode(player, "return-to-shop");
      } else {
         return null;
      }
   }

   private void setValue(Map<String, String> target, String key, String value) {
      String normalized = canonicalKey(key);
      if (!normalized.isEmpty()) {
         target.put(normalized, value == null ? "" : value);
      }
   }

   private boolean isValidationExpired() {
      long updatedAt = this.validationUpdatedAtMillis;
      return updatedAt <= 0L || System.currentTimeMillis() - updatedAt > VALIDATION_CONTEXT_TTL_MILLIS;
   }

   private static boolean isValidationKey(String key) {
      String normalized = canonicalKey(key);

      for(String validationKey : VALIDATION_KEYS) {
         if (validationKey.equals(normalized)) {
            return true;
         }
      }

      return false;
   }

   private static String normalizeKey(String key) {
      if (key == null) {
         return "";
      } else {
         return key.replace("%", "").replace("{", "").replace("}", "").replaceAll("[^A-Za-z0-9]", "").toLowerCase();
      }
   }

   private static String canonicalKey(String key) {
      String normalized = normalizeKey(key);
      if ("searchquery".equals(normalized)) {
         return "query";
      }

      return normalized;
   }

   private static String defaultValue(String normalized) {
      return ZERO_DEFAULT_KEYS.contains(normalized) ? "0" : "";
   }

   private String resolveCategoryId(Shop shop) {
      if (shop == null) {
         return "";
      }

      if (shop.getLocalId() != null && !shop.getLocalId().trim().isEmpty()) {
         return shop.getLocalId();
      }

      return shop.getId() == null ? "" : shop.getId();
   }

   private String resolveCategoryDisplayName(Shop shop) {
      return this.formatCategoryName(this.resolveCategoryId(shop));
   }

   private void applyShopPackContext(Player player, String shopPackKey) {
      if (player == null) {
         return;
      }

      String normalizedPackKey = shopPackKey == null || shopPackKey.trim().isEmpty() ? "" : shopPackKey.trim();
      String shopPackId = "";
      String shopPackName = normalizedPackKey;
      if (!normalizedPackKey.isEmpty() && this.main.getShopManager() != null) {
         com.zamin.zaminshop.feature.shop.ShopPackDefinition shopPack = this.main.getShopManager().getShopPack(normalizedPackKey);
         if (shopPack != null) {
            normalizedPackKey = shopPack.getId();
            shopPackId = shopPack.getFolderName() == null ? "" : shopPack.getFolderName();
            shopPackName = shopPack.getDisplayName() == null ? normalizedPackKey : shopPack.getDisplayName();
         }
      }

      this.setPlayerValue(player, "current_shop_pack", shopPackName);
      this.setPlayerValue(player, "current_shop_pack_name", shopPackName);
      this.setPlayerValue(player, "current_shop_pack_id", shopPackId);
   }

   private String formatCategoryName(String rawCategoryId) {
      if (rawCategoryId == null || rawCategoryId.trim().isEmpty()) {
         return "";
      }

      String[] words = rawCategoryId.trim().replace('-', ' ').replace('_', ' ').split("\\s+");
      StringBuilder displayName = new StringBuilder();

      for(String word : words) {
         if (word == null || word.isEmpty()) {
            continue;
         }

         if (displayName.length() > 0) {
            displayName.append(' ');
         }

         displayName.append(Character.toUpperCase(word.charAt(0)));
         if (word.length() > 1) {
            displayName.append(word.substring(1).toLowerCase());
         }
      }

      return displayName.toString();
   }

   private String resolvePreferenceMode(Player player, String key) {
      if (player == null || this.main.getPlayerManager() == null || !this.main.getPlayerManager().isPlayerLoaded(player)) {
         return "";
      }

      try {
         return this.main.getPlayerManager().getPlayerData(player).getPreferences().getMode(key);
      } catch (com.zamin.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
         return "";
      }
   }
}
