package net.zaminmc.zaminshop.service.placeholder;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.item.ShopItem;
import net.zaminmc.zaminshop.feature.shop.item.ShopItemType;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.util.ChatUtils;
import net.zaminmc.zaminshop.util.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class PlaceholderContextService {
   private static final long VALIDATION_CONTEXT_TTL_MILLIS = 60000L;
   private static final String[] VALIDATION_KEYS = new String[]{"shops", "items", "skippedshops", "skippeditems", "warnings", "errors", "severity", "detail"};
   private static final Set<String> ZERO_DEFAULT_KEYS = new HashSet<String>(Arrays.asList("search-count", "storage-buyable", "max-buyable", "amount-max", "amount-control-max", "selected-item-max-stack", "remaining-money", "remaining-items", "buy-count", "recent-count"));
   private final ZaminShopPlugin main;
   private final Map<UUID, Map<String, String>> playerValues = new ConcurrentHashMap<>();
   private final Map<String, String> globalValues = new ConcurrentHashMap<>();
   // Selected amount-selector item kept per player so %storage-buyable% can be
   // computed live instead of reading a value captured during the last render.
   private final Map<UUID, SelectedItemAt> selectedItems = new ConcurrentHashMap<>();
   private volatile long validationUpdatedAtMillis;

   public PlaceholderContextService(ZaminShopPlugin main) {
      this.main = main;
   }

   public void clearPlayer(UUID playerId) {
      if (playerId != null) {
         this.playerValues.remove(playerId);
         this.selectedItems.remove(playerId);
      }
   }

   public void clearAll() {
      this.playerValues.clear();
      this.globalValues.clear();
      this.selectedItems.clear();
      this.validationUpdatedAtMillis = 0L;
   }

   /**
    * Registers the item whose storage capacity %storage-buyable% reports. The
    * value is recomputed on every request; clearing it makes the placeholder
    * return 0 instead of a stale number from a closed menu.
    */
   public void setSelectedItemAt(Player player, ItemStack item, int stackCap) {
      if (player == null) {
         return;
      }

      if (item == null || item.getType() == null || item.getType() == Material.AIR) {
         this.selectedItems.remove(player.getUniqueId());
         return;
      }

      this.selectedItems.put(player.getUniqueId(), new SelectedItemAt(item.clone(), stackCap));
   }

   public void clearSelectedItemAt(Player player) {
      if (player != null) {
         this.selectedItems.remove(player.getUniqueId());
      }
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
         this.setPlayerValue(player, "menu-type", menuType);
         this.setPlayerValue(player, "page", page <= 0 ? "" : String.valueOf(page));
         this.setPlayerValue(player, "query", query);
         this.setPlayerValue(player, "search-count", "0");
         this.applyShopPackContext(player, shopPackKey);
         if (shop != null) {
            this.setPlayerValue(player, "shop", shop.getId());
            this.setPlayerValue(player, "shop-id", shop.getId());
            this.setPlayerValue(player, "shop-name", shop.getName().replace("%page%", String.valueOf(page <= 0 ? 1 : page)));
            this.setPlayerValue(player, "category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "category-id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "category-name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current-category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current-category-id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "current-category-name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current-shop", shop.getId());
            this.setPlayerValue(player, "current-shop-id", shop.getId());
            this.setPlayerValue(player, "current-shop-name", shop.getName().replace("%page%", String.valueOf(page <= 0 ? 1 : page)));
         }
      }
   }

   public void updateItemContext(Player player, ShopItem item, int amount, Double price, String transactionId, String reason) {
      if (player != null && item != null) {
         Shop shop = item.getShop();
         this.applyShopPackContext(player, shop == null ? null : shop.getPackId());
         ItemStack reference = item.getPlaceholder() == null ? item.getItem() : item.getPlaceholder();
         this.setPlayerValue(player, "item", ItemUtils.formatItemName(reference, player));
         this.setPlayerValue(player, "item-id", item.getId());
         this.setPlayerValue(player, "amount", amount > 0 ? String.valueOf(amount) : "");
         this.setPlayerValue(player, "quantity", amount > 0 ? String.valueOf(amount) : "");
         this.setPlayerValue(player, "price", price == null || shop == null ? "" : ChatUtils.formatCurrencyString(shop, price));
         this.setPlayerValue(player, "transaction-id", transactionId);
         this.setPlayerValue(player, "reason", reason);
         if (shop != null) {
            this.setPlayerValue(player, "shop", shop.getId());
            this.setPlayerValue(player, "shop-id", shop.getId());
            this.setPlayerValue(player, "shop-name", shop.getName().replace("%page%", String.valueOf(item.getPage())));
            this.setPlayerValue(player, "category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "category-id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "category-name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "page", String.valueOf(item.getPage()));
            this.setPlayerValue(player, "current-category", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current-category-id", this.resolveCategoryId(shop));
            this.setPlayerValue(player, "current-category-name", this.resolveCategoryDisplayName(shop));
            this.setPlayerValue(player, "current-shop", shop.getId());
            this.setPlayerValue(player, "current-shop-id", shop.getId());
            this.setPlayerValue(player, "current-shop-name", shop.getName().replace("%page%", String.valueOf(item.getPage())));
         }

         if (reference != null) {
            this.setPlayerValue(player, "material", reference.getType().name());
            this.setPlayerValue(player, "damage", String.valueOf(reference.getDurability()));
         }

         if (shop != null) {
            this.setPlayerValue(player, "buy-price", ChatUtils.formatCurrencyString(shop, item.getBuyPrice(player)));
            this.setPlayerValue(player, "sell-price", ChatUtils.formatCurrencyString(shop, item.getSellPrice(player)));
            this.setPlayerValue(player, "buy", ChatUtils.formatCurrencyString(shop, item.getBuyPrice(player)));
            this.setPlayerValue(player, "sell", ChatUtils.formatCurrencyString(shop, item.getSellPrice(player)));
         }

         if (item.getType() == ShopItemType.COMMAND) {
            this.setPlayerValue(player, "command", ItemUtils.formatItemName(item.getItem(), player));
         } else if (item.getType() == ShopItemType.PERMISSION) {
            this.setPlayerValue(player, "permission", ItemUtils.formatItemName(item.getItem(), player));
            this.setPlayerValue(player, "owned", this.ownsPermissionItem(player, item) ? "true" : "false");
         } else if (item.getType() == ShopItemType.ENCHANTMENT && item.getEnchantment() != null) {
            this.setPlayerValue(player, "enchantment", ChatUtils.formatEnchantmentName(item.getEnchantment()));
            this.setPlayerValue(player, "level", String.valueOf(item.getEnchantmentLevel()));
         }

         this.setPlayerValue(player, "current-item", ItemUtils.formatItemName(reference, player));
         this.setPlayerValue(player, "current-item-id", item.getId());
         this.setPlayerValue(player, "current-item-name", ItemUtils.formatItemName(reference, player));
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
      this.setPlayerValue(player, "item-id", item.getId());
      this.setPlayerValue(player, "amount", amount > 0 ? String.valueOf(amount) : "");
      this.setPlayerValue(player, "quantity", amount > 0 ? String.valueOf(amount) : "");
      this.setPlayerValue(player, "current-item", formattedItemName);
      this.setPlayerValue(player, "current-item-id", item.getId());
      this.setPlayerValue(player, "current-item-name", formattedItemName);
      this.setPlayerValue(player, "selected-item-name", formattedItemName);
      this.setPlayerValue(player, "selected-item-max-stack", String.valueOf(Math.max(1, item.getMaxStackSize())));
      if (reference != null) {
         this.setPlayerValue(player, "material", reference.getType().name());
         this.setPlayerValue(player, "damage", String.valueOf(reference.getDurability()));
         this.setPlayerValue(player, "selected-item", this.resolveMaterialDirective(reference));
         this.setPlayerValue(player, "selected-item-exact", this.resolveExactMaterialId(reference));
      }
   }

   private String resolveMaterialDirective(ItemStack itemStack) {
      if (itemStack == null) {
         return "";
      }

      if (this.main != null && this.main.getItemManager() != null) {
         String described = this.main.getItemManager().describeMaterial(itemStack);
         if (described != null && !described.trim().isEmpty()) {
            return described;
         }
      }

      Material material = itemStack.getType();
      if (material == null) {
         return "AIR";
      }

      String described = MaterialNameResolver.describeModernMaterial(material, itemStack.getDurability());
      return described == null || described.trim().isEmpty() ? material.name() : described;
   }

   private String resolveExactMaterialId(ItemStack itemStack) {
      Material material = itemStack == null ? null : itemStack.getType();
      return material == null ? "AIR" : material.name();
   }

   private String resolveDynamicValue(Player player, String normalized) {
      if (normalized.equals("prefix")) {
         return this.main == null || this.main.getLanguageManager() == null ? Lang.PREFIX.getDefaultValue() : this.main.getLanguageManager().getPrefix();
      } else if (player == null) {
         return null;
      } else if (normalized.equals("player") || normalized.equals("player-name")) {
         return player.getName();
      } else if (normalized.equals("player-display-name")) {
         return player.getDisplayName();
      } else if (normalized.equals("player-uuid")) {
         return String.valueOf(player.getUniqueId());
      } else if (normalized.equals("player-world") || normalized.equals("player-world-name") || normalized.equals("world")) {
         return player.getWorld().getName();
      } else if (normalized.equals("game-mode")) {
         return player.getGameMode().toString().toLowerCase();
      } else if (normalized.equals("balance")) {
         return this.main.getEconomyManager() == null || this.main.getEconomyManager().getDefaultEconomyProvider() == null ? null : ChatUtils.formatCurrencyString(this.main.getEconomyManager().getDefaultEconomyProvider(), this.main.getEconomyManager().getDefaultEconomyProvider().getBalance(player));
      } else if (normalized.equals("confirm-purchases")) {
         return this.resolvePreferenceMode(player, "confirm-purchases");
      } else if (normalized.equals("return-to-shop")) {
         return this.resolvePreferenceMode(player, "return-to-shop");
      } else if (normalized.equals("favorites") || normalized.equals("favorites-count")) {
         return this.main.getFavoriteService() == null ? "0" : String.valueOf(this.main.getFavoriteService().getCount(player));
      } else if (normalized.equals("favorite-limit")) {
         return net.zaminmc.zaminshop.config.Settings.formatLimit(net.zaminmc.zaminshop.config.Settings.resolveFavoriteMenuLimit(player));
      } else if (normalized.equals("recent-count")) {
         return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getEntries(player).size());
      } else if (normalized.equals("recent-bought-count")) {
         return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getBoughtCount(player));
      } else if (normalized.equals("recent-sold-count")) {
         return this.main.getRecentTransactionService() == null ? "0" : String.valueOf(this.main.getRecentTransactionService().getSoldCount(player));
      } else if (normalized.equals("storage-buyable")) {
         return this.resolveStorageBuyable(player);
      } else {
         return null;
      }
   }

   /**
    * Live computation of how many of the registered selected item fit into the
    * player's main inventory storage. Returns 0 when nothing is registered so a
    * closed amount selector can never report a stale capacity.
    */
   private String resolveStorageBuyable(Player player) {
      SelectedItemAt selected = this.selectedItems.get(player.getUniqueId());
      if (selected == null || this.main == null) {
         return "0";
      }

      try {
         return String.valueOf(net.zaminmc.zaminshop.util.InventoryUtils.getCarryCapacity(player, selected.item, selected.stackCap));
      } catch (RuntimeException ignored) {
         return "0";
      }
   }

   /**
    * Whether the context service owns this key. Placeholder resolution uses it
    * to decide between an internal value and leaving the text untouched, so
    * unknown placeholders stay visible instead of silently becoming empty.
    */
   public boolean hasValueFor(Player player, String key) {
      String normalized = canonicalKey(key);
      if (normalized.isEmpty()) {
         return false;
      }

      if (this.resolveDynamicValue(player, normalized) != null) {
         return true;
      }

      if (player != null) {
         Map<String, String> playerContext = this.playerValues.get(player.getUniqueId());
         if (playerContext != null && playerContext.containsKey(normalized)) {
            return true;
         }
      }

      if (isValidationKey(normalized) && this.isValidationExpired()) {
         return false;
      }

      return this.globalValues.containsKey(normalized) || ZERO_DEFAULT_KEYS.contains(normalized);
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

   private static String canonicalKey(String key) {
      if (key == null) {
         return "";
      }

      String normalized = key.trim();
      if (normalized.isEmpty()) {
         return "";
      }

      if (normalized.startsWith("%") && normalized.endsWith("%") && normalized.length() > 1) {
         normalized = normalized.substring(1, normalized.length() - 1);
      }

      if (normalized.startsWith("{") && normalized.endsWith("}") && normalized.length() > 1) {
         normalized = normalized.substring(1, normalized.length() - 1);
      }

      return normalized.toLowerCase(java.util.Locale.ROOT);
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
         net.zaminmc.zaminshop.feature.shop.ShopPackDefinition shopPack = this.main.getShopManager().getShopPack(normalizedPackKey);
         if (shopPack != null) {
            normalizedPackKey = shopPack.getId();
            shopPackId = shopPack.getFolderName() == null ? "" : shopPack.getFolderName();
            shopPackName = shopPack.getDisplayName() == null ? normalizedPackKey : shopPack.getDisplayName();
         }
      }

      this.setPlayerValue(player, "current-shop-pack", shopPackName);
      this.setPlayerValue(player, "current-shop-pack-name", shopPackName);
      this.setPlayerValue(player, "current-shop-pack-id", shopPackId);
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
      } catch (net.zaminmc.zaminshop.exception.player.PlayerDataNotLoadedException ignored) {
         return "";
      }
   }

   private boolean ownsPermissionItem(Player player, ShopItem item) {
      if (player == null || item.getPermissions() == null || item.getPermissions().isEmpty()) {
         return false;
      }

      for (net.zaminmc.zaminshop.feature.shop.item.ShopItemPermission permission : item.getPermissions()) {
         if (!net.zaminmc.zaminshop.security.permission.PermissionManager.hasPermission(player, permission.getPermissionNode())) {
            return false;
         }
      }

      return true;
   }

   private static final class SelectedItemAt {
      private final ItemStack item;
      private final int stackCap;

      private SelectedItemAt(ItemStack item, int stackCap) {
         this.item = item;
         this.stackCap = stackCap;
      }
   }
}
