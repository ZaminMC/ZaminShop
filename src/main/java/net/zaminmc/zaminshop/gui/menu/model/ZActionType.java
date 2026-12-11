package net.zaminmc.zaminshop.gui.menu.model;

import java.util.Locale;

public enum ZActionType {
   MESSAGE,
   BROADCAST,
   CONSOLE,
   PLAYER,
   CHAT,
   SOUND,
   RAWSOUND,
   CLOSE,
   OPEN,
   OPEN_SHOP_MENU,
   OPEN_SHOP_CATEGORY,
   BACK_ON_CLOSE,
   BACK,
   REFRESH,
   NEXT_PAGE,
   PREVIOUS_PAGE,
   TOGGLE_FAVORITE,
   CLEAR_FAVORITES,
   CLEAR_RECENT,
   TOGGLE_COMPACT_MODE,
   SORT_NEXT,
   SORT_PREVIOUS,
   SORT_RESET,
   TOGGLE_PLAYER_SETTING,
   SEARCH,
   CHANGE_AMOUNT,
   AMOUNT,
   AMOUNT_CONFIRM,
   AMOUNT_CANCEL,
   AMOUNT_SELL_ALL,
   OPEN_BULK_BUY,
   OPEN_BULK_SELL,
   RETURN_FROM_BULK,
   BUY_STACKS,
   SELL_STACKS,
   BUY,
   SELL,
   SELL_ALL,
   SHOP,
   CATEGORY,
   UNKNOWN;

   public static ZActionType fromToken(String token) {
      if (token == null || token.trim().isEmpty()) {
         return UNKNOWN;
      }

      String normalized = token.trim().toUpperCase(Locale.ROOT).replace('-', '_');
      if ("OPENGUIMENU".equals(normalized) || "OPEN_GUI_MENU".equals(normalized) || "OPENMENU".equals(normalized)) {
         return OPEN;
      }
      if ("AMOUNT".equals(normalized)) {
         return AMOUNT;
      }
      // [amount-input] opens the sign/chat amount entry; same behavior as the
      // legacy [change-amount] token.
      if ("AMOUNTINPUT".equals(normalized)) {
         return CHANGE_AMOUNT;
      }
      if ("OPENSHOPMENU".equals(normalized) || "OPEN_SHOP_MENU".equals(normalized)) {
         return OPEN_SHOP_MENU;
      }
      if ("OPENSHOPCATEGORY".equals(normalized) || "OPEN_SHOP_CATEGORY".equals(normalized)) {
         return OPEN_SHOP_CATEGORY;
      }
      if ("AMOUNTCONFIRM".equals(normalized) || "AMOUNT_CONFIRM".equals(normalized)) {
         return AMOUNT_CONFIRM;
      }
      if ("AMOUNTCANCEL".equals(normalized) || "AMOUNT_CANCEL".equals(normalized)) {
         return AMOUNT_CANCEL;
      }
      if ("AMOUNTSELLALL".equals(normalized) || "AMOUNT_SELL_ALL".equals(normalized)) {
         return AMOUNT_SELL_ALL;
      }
      if ("OPENBULKBUY".equals(normalized) || "OPEN_BULK_BUY".equals(normalized) || "BULKBUY".equals(normalized)) {
         return OPEN_BULK_BUY;
      }
      if ("OPENBULKSELL".equals(normalized) || "OPEN_BULK_SELL".equals(normalized) || "BULKSELL".equals(normalized)) {
         return OPEN_BULK_SELL;
      }
      if ("RETURNFROMBULK".equals(normalized) || "RETURN_FROM_BULK".equals(normalized) || "BULKBACK".equals(normalized)) {
         return RETURN_FROM_BULK;
      }
      if ("BUYSTACKS".equals(normalized) || "BUY_STACKS".equals(normalized) || "BULK_BUY".equals(normalized)) {
         return BUY_STACKS;
      }
      if ("SELLSTACKS".equals(normalized) || "SELL_STACKS".equals(normalized) || "BULK_SELL".equals(normalized)) {
         return SELL_STACKS;
      }
      if ("NEXT".equals(normalized)) {
         return NEXT_PAGE;
      }
      if ("PREVIOUS".equals(normalized)) {
         return PREVIOUS_PAGE;
      }

      try {
         return valueOf(normalized);
      } catch (IllegalArgumentException ignored) {
         return UNKNOWN;
      }
   }
}
