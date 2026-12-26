package net.zaminmc.zaminshop.feature.shop.loading;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShopLoadReportTest {
   @Test
   void cleanLoadPrintsOnlyLoadedCounts() {
      ShopLoadReport report = new ShopLoadReport();
      report.incrementLoadedShops();
      report.addLoadedItems(272);

      assertEquals("Loaded 1 shop and 272 items.", report.buildSummary());
   }

   @Test
   void skippedSectionsAppearOnlyWhenSomethingWasSkipped() {
      ShopLoadReport report = new ShopLoadReport();
      report.incrementLoadedShops();
      report.addLoadedItems(10);
      report.incrementSkippedShops();
      report.addSkippedItems(1);

      assertEquals("Loaded 1 shop and 10 items. Skipped 1 shop and 1 item.", report.buildSummary());
   }

   @Test
   void diagnosticsUsePreciseSingularAndPlural() {
      ShopLoadReport warningsOnly = new ShopLoadReport();
      warningsOnly.incrementLoadedShops();
      warningsOnly.addLoadedItems(5);
      warningsOnly.warn("shops/a.yml", "check this");
      warningsOnly.warn("shops/b.yml", "and this");

      assertEquals("Loaded 1 shop and 5 items. Reported 2 warnings.", warningsOnly.buildSummary());

      ShopLoadReport mixed = new ShopLoadReport();
      mixed.incrementLoadedShops();
      mixed.addLoadedItems(1);
      mixed.warn("shops/a.yml", "check this");
      mixed.error("shops/b.yml", "broken");

      assertEquals("Loaded 1 shop and 1 item. Reported 1 warning and 1 error.", mixed.buildSummary());
   }

   @Test
   void skippedOnlyItemsOmitTheShopPart() {
      ShopLoadReport report = new ShopLoadReport();
      report.incrementLoadedShops();
      report.addLoadedItems(2);
      report.addSkippedItems(3);

      assertEquals("Loaded 1 shop and 2 items. Skipped 3 items.", report.buildSummary());
   }
}
