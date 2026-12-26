package net.zaminmc.zaminshop.service.limit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SellLimitCheckResultTest {

   @Test
   @DisplayName("allowed result initializes with default permitted values")
   void allowedResultHasDefaultPermittedValues() {
      SellLimitCheckResult result = SellLimitCheckResult.allowed();

      assertTrue(result.isAllowed());
      assertEquals("", result.getPeriod());
      assertEquals(-1.0D, result.getRemainingMoney());
      assertEquals(-1, result.getRemainingItems());
      assertEquals("", result.getReason());
   }

   @Test
   @DisplayName("blocked result preserves specified period, limits, and reason")
   void blockedResultPreservesValues() {
      SellLimitCheckResult result = SellLimitCheckResult.blocked("daily", 150.50D, 25, "global money limit reached");

      assertFalse(result.isAllowed());
      assertEquals("daily", result.getPeriod());
      assertEquals(150.50D, result.getRemainingMoney());
      assertEquals(25, result.getRemainingItems());
      assertEquals("global money limit reached", result.getReason());
   }

   @Test
   @DisplayName("blocked result handles edge boundary values like zero remaining")
   void blockedResultHandlesZeroValues() {
      SellLimitCheckResult result = SellLimitCheckResult.blocked("weekly", 0.0D, 0, "limit exhausted");

      assertFalse(result.isAllowed());
      assertEquals("weekly", result.getPeriod());
      assertEquals(0.0D, result.getRemainingMoney());
      assertEquals(0, result.getRemainingItems());
      assertEquals("limit exhausted", result.getReason());
   }
}
