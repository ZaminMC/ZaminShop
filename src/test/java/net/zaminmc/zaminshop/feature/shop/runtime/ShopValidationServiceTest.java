package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCatalog;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShopValidationServiceTest {
   @Test
   void duplicateShopCommandsFailValidation() {
      ShopCatalog catalog = new ShopCatalog(new File("shops"), "main-menu.yml");
      catalog.replaceCommandLabels(new LinkedHashSet<String>(Collections.singletonList("shop")));

      Shop left = mock(Shop.class);
      when(left.getId()).thenReturn("left");
      when(left.getOpenSubCommands()).thenReturn(Collections.<String>emptyList());
      ZMenuDefinition leftMenu = mock(ZMenuDefinition.class);
      when(leftMenu.getOpenCommands()).thenReturn(Collections.singletonList("blocks"));
      when(left.getMenuDefinition()).thenReturn(leftMenu);

      Shop right = mock(Shop.class);
      when(right.getId()).thenReturn("right");
      when(right.getOpenSubCommands()).thenReturn(Collections.<String>emptyList());
      ZMenuDefinition rightMenu = mock(ZMenuDefinition.class);
      when(rightMenu.getOpenCommands()).thenReturn(Collections.singletonList("blocks"));
      when(right.getMenuDefinition()).thenReturn(rightMenu);

      ShopLoadReport report = new ShopLoadReport();
      new ShopValidationService().validateCommandMappings(new HashSet<Shop>(Arrays.asList(left, right)), catalog, report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("already mapped to shop")));
   }
}
