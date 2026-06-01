package com.zamin.zaminshop.service.language;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

final class LanguageKeyAliases {
   private static final Map<String, String> STRING_ALIASES;
   private static final Map<String, String> LIST_ALIASES;
   private static final Map<String, IndexedListAlias> INDEXED_LIST_ALIASES;

   static {
      Map<String, String> stringAliases = new LinkedHashMap<>();
      stringAliases.put("zaminshop_previous_page", "GUI.NAVIGATION.PREVIOUS");
      stringAliases.put("zaminshop_next_page", "GUI.NAVIGATION.NEXT");
      stringAliases.put("zaminshop_back", "GUI.NAVIGATION.BACK");
      stringAliases.put("zaminshop_button_previous_page", "GUI.BUTTONS.PREVIOUS_PAGE");
      stringAliases.put("zaminshop_button_next_page", "GUI.BUTTONS.NEXT_PAGE");
      stringAliases.put("zaminshop_button_go_back", "GUI.BUTTONS.GO_BACK.NAME");
      stringAliases.put("zaminshop_lore_item_buy_price", "GUI.LORE.ITEM.BUY_PRICE");
      stringAliases.put("zaminshop_lore_item_sell_price", "GUI.LORE.ITEM.SELL_PRICE");
      stringAliases.put("zaminshop_lore_buy_gui_price", "GUI.LORE.BUY_MENU.PRICE");
      stringAliases.put("zaminshop_lore_sell_gui_price", "GUI.LORE.SELL_MENU.PRICE");
      stringAliases.put("zaminshop_lore_sell_all_gui_price", "GUI.LORE.SELL_MENU.SELL_ALL_PRICE");
      STRING_ALIASES = Collections.unmodifiableMap(stringAliases);

      Map<String, String> listAliases = new LinkedHashMap<>();
      listAliases.put("SHOP.ITEM.NOACCESS.LORE", "GUI.ACCESS.ITEM_NOACCESS.LORE");
      LIST_ALIASES = Collections.unmodifiableMap(listAliases);

      Map<String, IndexedListAlias> indexedAliases = new LinkedHashMap<>();
      indexedAliases.put("zaminshop_button_go_back_lore_1", new IndexedListAlias("GUI.BUTTONS.GO_BACK.LORE", 0));
      indexedAliases.put("zaminshop_button_go_back_lore_2", new IndexedListAlias("GUI.BUTTONS.GO_BACK.LORE", 1));
      INDEXED_LIST_ALIASES = Collections.unmodifiableMap(indexedAliases);
   }

   private LanguageKeyAliases() {
   }

   static String resolveStringKey(String key) {
      return STRING_ALIASES.get(key);
   }

   static String resolveListKey(String key) {
      return LIST_ALIASES.get(key);
   }

   static IndexedListAlias resolveIndexedListKey(String key) {
      return INDEXED_LIST_ALIASES.get(key);
   }

   static final class IndexedListAlias {
      private final String listKey;
      private final int index;

      IndexedListAlias(String listKey, int index) {
         this.listKey = listKey;
         this.index = index;
      }

      String getListKey() {
         return this.listKey;
      }

      int getIndex() {
         return this.index;
      }
   }
}
