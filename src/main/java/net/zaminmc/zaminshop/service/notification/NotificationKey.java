package net.zaminmc.zaminshop.service.notification;

/**
 * Identifies repeatable player notices independently from their translated text.
 *
 * <p>Stable semantic keys prevent two unrelated warnings from suppressing each
 * other, even when their configured messages happen to contain the same text.</p>
 */
public enum NotificationKey {
   NO_PERMISSION,
   INVALID_COMMAND,
   INVALID_SHOP,
   INVALID_PAGE,
   SHOP_UNAVAILABLE,
   SHOP_ACCESS_DENIED,
   SHOP_WORLD_BLOCKED,
   SHOP_GAMEMODE_BLOCKED,
   ITEM_CANNOT_BUY,
   ITEM_CANNOT_SELL,
   ITEM_ACCESS_DENIED,
   INSUFFICIENT_FUNDS,
   INSUFFICIENT_ITEMS,
   INVENTORY_FULL,
   TRANSACTION_BUSY,
   TRANSACTION_LOW_TPS,
   OVERWATCHER_BLOCKED,
   SEARCH_DISABLED,
   SEARCH_NO_RESULTS,
   RECENT_DISABLED,
   FAVORITES_DISABLED,
   SELL_GUI_DISABLED,
   SELL_GUI_INVALID_ITEM,
   SELL_LIMIT_REACHED,
   SUSPICIOUS_SELL_BLOCKED,
   ENCHANTMENT_DENIED,
   PERMISSION_PURCHASE_DENIED,
   REQUIREMENT_DENIED
}
