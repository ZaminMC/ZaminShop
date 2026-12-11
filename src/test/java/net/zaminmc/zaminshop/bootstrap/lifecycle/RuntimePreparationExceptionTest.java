package net.zaminmc.zaminshop.bootstrap.lifecycle;

import java.util.List;
import net.zaminmc.zaminshop.config.menu.MenuValidationReport;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RuntimePreparationExceptionTest {
   @Test
   void detailsIncludeMenuShopAndCauseContext() {
      MenuValidationReport menuReport = new MenuValidationReport();
      menuReport.addError("menus/search_menu.yml", "items.search", "duplicate menu id");

      ShopLoadReport shopReport = new ShopLoadReport();
      shopReport.error("shops/packs/survival_shop/categories/blocks.yml -> items.stone.material", "invalid material");

      RuntimePreparationException exception = new RuntimePreparationException(
         "Shop runtime preparation failed.",
         shopReport,
         menuReport,
         new IllegalArgumentException("bad runtime input"));

      List<String> details = exception.getDetails();

      assertTrue(details.stream().anyMatch(detail -> detail.contains("Menu error: menus/search_menu.yml [items.search]: duplicate menu id")));
      assertTrue(details.stream().anyMatch(detail -> detail.contains("Shop error: shops/packs/survival_shop/categories/blocks.yml -> items.stone.material: invalid material")));
      assertTrue(details.stream().anyMatch(detail -> detail.contains("Loaded 0 shops and 0 items. Reported 1 error.")));
      assertTrue(details.stream().anyMatch(detail -> detail.contains("Cause: IllegalArgumentException - bad runtime input")));
   }
}
