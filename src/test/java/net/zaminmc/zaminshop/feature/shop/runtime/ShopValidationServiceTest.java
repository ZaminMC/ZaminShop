package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopValidationServiceTest {
   @Test
   void duplicatePackCommandsFailValidation() {
      ShopPackDefinition left = new ShopPackDefinition("left", "Left", "left", "main.yml", new File("left"));
      left.replaceCommandLabels(new LinkedHashSet<String>(Collections.singletonList("shop")));
      ShopPackDefinition right = new ShopPackDefinition("right", "Right", "right", "main.yml", new File("right"));
      right.replaceCommandLabels(new LinkedHashSet<String>(Collections.singletonList("shop")));

      ShopLoadReport report = new ShopLoadReport();
      new ShopValidationService().validateCommandMappings(Collections.<Shop>emptySet(), Arrays.asList(left, right), report);

      assertTrue(report.hasErrors());
      assertTrue(report.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getMessage().contains("already claimed")));
   }
}
