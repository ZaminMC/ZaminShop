package com.zamin.zaminshop.gui.menu.model;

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
