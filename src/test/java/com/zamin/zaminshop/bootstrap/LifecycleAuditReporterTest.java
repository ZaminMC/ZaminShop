package com.zamin.zaminshop.bootstrap;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zamin.zaminshop.config.Settings;
import com.zamin.zaminshop.config.canonical.ConfigCompatibilityReport;
import com.zamin.zaminshop.config.menu.MenuValidationReport;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.service.overwatcher.OverwatcherFinding;
import com.zamin.zaminshop.service.overwatcher.OverwatcherLevel;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class LifecycleAuditReporterTest {
   @Test
   void reportsConfigurationAndPriceSafetyIssues() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      ConfigCompatibilityReport compatibility = new ConfigCompatibilityReport(2);
      compatibility.warn("config.yml.example", "example warning");
      MenuValidationReport menus = new MenuValidationReport();
      menus.addError("guis/example.yml", "items.button.slot", "slot is outside the inventory");
      ShopLoadReport shops = new ShopLoadReport();
      shops.incrementLoadedShops();
      shops.addLoadedItems(12);
      Settings.overwatcherEnabled = true;
      OverwatcherFinding finding = new OverwatcherFinding(
         "ABC12345",
         "fingerprint",
         OverwatcherLevel.CRITICAL,
         "sell-above-buy",
         "blocks",
         "diamond",
         "DIAMOND",
         50.0D,
         100.0D,
         "sell price is higher than buy price",
         null
      );

      LifecycleHealthReport report = new LifecycleAuditReporter(plugin)
         .report(compatibility, menus, shops, Collections.singletonList(finding));

      assertEquals(1, report.getValidationErrors());
      assertEquals(1, report.getValidationWarnings());
      assertEquals(1, report.getCriticalFindings());
      assertFalse(report.isHealthy());
      verify(plugin).failure("ZaminShop found 1 configuration error(s) and 1 warning(s): configuration 0/1, menus 1/0");
      verify(plugin).failure("ZaminShop detected 1 unsafe price configuration(s) and 0 warning(s). Review them with /zaminshop dump.");
      verify(plugin).failure("Unsafe shop price: ABC12345 blocks/diamond | sell price is higher than buy price");
   }

   @Test
   void staysSilentWhenNoActionIsRequired() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      Settings.overwatcherEnabled = false;

      LifecycleHealthReport report = new LifecycleAuditReporter(plugin).report(
         new ConfigCompatibilityReport(2),
         new MenuValidationReport(),
         new ShopLoadReport(),
         Collections.<OverwatcherFinding>emptyList()
      );

      assertTrue(report.isHealthy());
      verify(plugin, never()).success(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
      verify(plugin, never()).information(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
      verify(plugin, never()).warningStatus(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
      verify(plugin, never()).failure(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
   }

   @Test
   void doesNotRepeatIdenticalValidationWarnings() {
      ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
      LifecycleAuditReporter reporter = new LifecycleAuditReporter(plugin);
      ConfigCompatibilityReport compatibility = new ConfigCompatibilityReport(2);
      compatibility.warn("menus/search.yml.items.previous.click_actions", "unknown GUI action 'previous'");
      Settings.overwatcherEnabled = false;

      reporter.report(compatibility, new MenuValidationReport(), new ShopLoadReport(), Collections.<OverwatcherFinding>emptyList());
      reporter.report(compatibility, new MenuValidationReport(), new ShopLoadReport(), Collections.<OverwatcherFinding>emptyList());

      verify(plugin).warningStatus("ZaminShop found 1 configuration warning(s): configuration 0/1");
      verify(plugin).warningStatus("Configuration: menus/search.yml.items.previous.click_actions: unknown GUI action 'previous'");
      verify(plugin, never()).warningStatus("ZaminShop found 2 configuration warning(s): configuration 0/2");
   }
}
