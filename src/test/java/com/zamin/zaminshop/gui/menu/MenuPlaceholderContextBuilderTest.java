package com.zamin.zaminshop.gui.menu;

import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MenuPlaceholderContextBuilderTest {
   @Test
   void buildsPagedMenuPlaceholdersWithQueryContext() {
      MenuPlaceholderContextBuilder builder = new MenuPlaceholderContextBuilder(null);

      Map<String, String> placeholders = builder.createMenu(null, 2, 5, "diamond", 17);

      assertEquals("2", placeholders.get("%page%"));
      assertEquals("5", placeholders.get("%max_page%"));
      assertEquals("diamond", placeholders.get("%query%"));
      assertEquals("17", placeholders.get("%zaminshop_search_count%"));
   }

   @Test
   void keepsZeroSearchCountAndEmptyQueryWhenBuildingMenuPlaceholders() {
      MenuPlaceholderContextBuilder builder = new MenuPlaceholderContextBuilder(null);

      Map<String, String> placeholders = builder.createMenu(null, 1, 1, "", 0);

      assertEquals("", placeholders.get("%query%"));
      assertEquals("", placeholders.get("%zaminshop_search_query%"));
      assertEquals("0", placeholders.get("%zaminshop_search_count%"));
   }
}
