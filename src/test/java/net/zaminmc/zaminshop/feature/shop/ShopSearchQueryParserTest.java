package net.zaminmc.zaminshop.feature.shop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ShopSearchQueryParserTest {
   @Test
   void trimsAndCollapsesWhitespace() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("  Diamond   Sword  ", 32);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertEquals("Diamond Sword", parsed.getQuery());
   }

   @Test
   void parsesProviderFilter() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("@itemsadder ruby", 32);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertEquals("itemsadder", parsed.getProviderFilter());
      assertNull(parsed.getCategoryFilter());
      assertEquals("ruby", parsed.getQuery());
   }

   @Test
   void parsesCategoryFilter() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("#building_blocks diorite", 32);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertEquals("building_blocks", parsed.getCategoryFilter());
      assertEquals("diorite", parsed.getQuery());
   }

   @Test
   void leavesProviderTokenInQueryWhenProviderFiltersAreDisabled() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("@itemsadder ruby", 32, false, true);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertNull(parsed.getProviderFilter());
      assertEquals("@itemsadder ruby", parsed.getQuery());
   }

   @Test
   void leavesCategoryTokenInQueryWhenCategoryFiltersAreDisabled() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("#building_blocks diorite", 32, true, false);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertNull(parsed.getCategoryFilter());
      assertEquals("#building_blocks diorite", parsed.getQuery());
   }

   @Test
   void rejectsBlankQuery() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("   ", 32);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.INVALID_QUERY, parsed.getStatus());
   }

   @Test
   void rejectsQueryPastLengthLimit() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("abcdefghijklmnopqrstuvwxyz123456", 8);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.INVALID_QUERY, parsed.getStatus());
   }

   @Test
   void acceptsProviderAndCategoryWithoutFreeTextQuery() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("@itemsadder #food", 32);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertEquals("itemsadder", parsed.getProviderFilter());
      assertEquals("food", parsed.getCategoryFilter());
      assertEquals("", parsed.getQuery());
   }

   @Test
   void acceptsProviderCategoryAndSpacedQueryTogether() {
      ShopSearchQueryParser.ParsedQuery parsed = ShopSearchQueryParser.parse("  @itemsadder   #food   ruby   carrot  ", 64);

      assertEquals(ShopSearchQueryParser.ParsedQuery.Status.OK, parsed.getStatus());
      assertEquals("itemsadder", parsed.getProviderFilter());
      assertEquals("food", parsed.getCategoryFilter());
      assertEquals("ruby carrot", parsed.getQuery());
   }
}
