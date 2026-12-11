package net.zaminmc.zaminshop.bootstrap.metrics;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.hook.economy.EconomyProvider;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.AdvancedBarChart;
import org.bstats.charts.AdvancedPie;
import org.bstats.charts.DrilldownPie;
import org.bstats.charts.MultiLineChart;
import org.bstats.charts.SimpleBarChart;
import org.bstats.charts.SimplePie;
import org.bstats.charts.SingleLineChart;
import org.bukkit.Bukkit;

public final class ZaminShopMetrics {
   private ZaminShopMetrics() {
   }

   public static void registerCharts(Metrics metrics, ZaminShopPlugin plugin) {
      metrics.addCustomChart(new SimplePie("default_economy", () -> {
         if (plugin.hasStartupFailed()) {
            return "startup_failed";
         } else {
            return plugin.getEconomyManager().getEnabledEconomyProviders().isEmpty() ? "none" : plugin.getEconomyManager().getDefaultEconomyProvider().getName();
         }
      }));
      metrics.addCustomChart(new AdvancedPie("shop_features", () -> {
         Map<String, Integer> featureMap = new LinkedHashMap<>();
         if (!plugin.getShopManager().areShopsLoaded()) {
            return featureMap;
         } else {
            int buyGuiCount = 0;
            int sellGuiCount = 0;
            int bulkBuyGuiCount = 0;
            int bulkSellGuiCount = 0;
            int perItemPermissionsCount = 0;
            int directAccessDisabledCount = 0;

            for(Shop shop : plugin.getShopManager().getShops()) {
               if (shop.isEnableBuyGUI()) {
                  ++buyGuiCount;
               }

               if (shop.isEnableSellGUI()) {
                  ++sellGuiCount;
               }

               if (shop.isEnableBuyMoreGUI()) {
                  ++bulkBuyGuiCount;
               }

               if (shop.isEnableSellMoreGUI()) {
                  ++bulkSellGuiCount;
               }

               if (shop.isEnablePerItemPermissions()) {
                  ++perItemPermissionsCount;
               }

               if (shop.isDenyDirectAccess()) {
                  ++directAccessDisabledCount;
               }
            }

            addCount(featureMap, "Buy GUI", buyGuiCount);
            addCount(featureMap, "Sell GUI", sellGuiCount);
            addCount(featureMap, "Bulk Buy GUI", bulkBuyGuiCount);
            addCount(featureMap, "Bulk Sell GUI", bulkSellGuiCount);
            addCount(featureMap, "Per-item permissions", perItemPermissionsCount);
            addCount(featureMap, "Direct access disabled", directAccessDisabledCount);
            return featureMap;
         }
      }));
      metrics.addCustomChart(new DrilldownPie("server_profile", () -> {
         Map<String, Map<String, Integer>> data = new LinkedHashMap<>();
         Map<String, Integer> detail = new LinkedHashMap<>();
         detail.put(Bukkit.getName() + " " + Bukkit.getVersion() + " | " + simplifyProfile(plugin.getBundledConfigProfile()), 1);
         data.put(plugin.getSchedulerModeName(), detail);
         return data;
      }));
      metrics.addCustomChart(new SingleLineChart("loaded_shops", () -> plugin.getShopManager().areShopsLoaded() ? plugin.getShopManager().getShops().size() : 0));
      metrics.addCustomChart(new MultiLineChart("shop_load_totals", () -> {
         Map<String, Integer> values = new TreeMap<>();
         ShopLoadReport report = plugin.getShopManager().getLastLoadReport();
         values.put("loaded_shops", report.getLoadedShops());
         values.put("loaded_items", report.getLoadedItems());
         values.put("shop_warnings", report.getWarningsCount());
         values.put("shop_errors", report.getErrorsCount());
         return values;
      }));
      metrics.addCustomChart(new SimpleBarChart("enabled_economy_providers", () -> {
         Map<String, Integer> values = new TreeMap<>();

         for(EconomyProvider provider : plugin.getEconomyManager().getEnabledEconomyProviders().values()) {
            values.put(provider.getName(), 1);
         }

         return values;
      }));
      metrics.addCustomChart(new AdvancedBarChart("runtime_components", () -> {
         ShopLoadReport report = plugin.getShopManager().getLastLoadReport();
         Map<String, int[]> values = new LinkedHashMap<>();
         values.put("shops", new int[]{report.getLoadedShops(), report.getSkippedShops()});
         values.put("items", new int[]{report.getLoadedItems(), report.getSkippedItems()});
         values.put("providers", new int[]{plugin.getEconomyManager().getEnabledEconomyProviders().size(), plugin.getItemManager().getItemProviders().size()});
         return values;
      }));
   }

   private static void addCount(Map<String, Integer> featureMap, String label, int count) {
      if (count > 0) {
         featureMap.put(label, count);
      }

   }

   private static String simplifyProfile(String bundledConfigProfile) {
      if (bundledConfigProfile == null) {
         return "unknown";
      } else if (bundledConfigProfile.startsWith("config/")) {
         return bundledConfigProfile.substring("config/".length());
      } else {
         return bundledConfigProfile;
      }
   }
}
