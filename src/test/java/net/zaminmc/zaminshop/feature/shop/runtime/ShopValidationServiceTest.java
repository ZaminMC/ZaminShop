package net.zaminmc.zaminshop.feature.shop.runtime;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCatalog;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import org.junit.jupiter.api.Test;

/** Ports the command-mapping validation test onto the engine flow: category
 * files no longer carry their own open commands; only the catalog root
 * commands and the {@code open-sub-command} entries are validated. */
class ShopValidationServiceTest {
   @Test
   void emptyCatalogCommandLabelFailsValidation() {
      ShopCatalog catalog = new ShopCatalog(new File("shops"), "menus/shop-main.yml");
      catalog.replaceCommandLabels(new LinkedHashSet<String>(Collections.singletonList("  ")));

      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn("left");
      when(shop.getOpenSubCommands()).thenReturn(Collections.<String>emptyList());

      ShopLoadReport report = new ShopLoadReport();
      new ShopValidationService().validateCommandMappings(new HashSet<Shop>(Collections.singletonList(shop)), catalog, report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("must not be empty")));
   }

   @Test
   void emptyOpenSubCommandFailsValidation() {
      ShopCatalog catalog = new ShopCatalog(new File("shops"), "menus/shop-main.yml");
      catalog.replaceCommandLabels(new LinkedHashSet<String>(Collections.singletonList("shop")));

      Shop shop = mock(Shop.class);
      when(shop.getId()).thenReturn("left");
      when(shop.getOpenSubCommands()).thenReturn(Arrays.asList("blocks", " "));

      ShopLoadReport report = new ShopLoadReport();
      new ShopValidationService().validateCommandMappings(new HashSet<Shop>(Collections.singletonList(shop)), catalog, report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("open_sub_commands contains empty values")));
   }
}
