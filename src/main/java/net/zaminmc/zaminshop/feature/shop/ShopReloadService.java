package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.event.ShopsPostLoadEvent;
import net.zaminmc.zaminshop.feature.shop.loading.ShopConfigSource;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import net.zaminmc.zaminshop.feature.shop.runtime.ShopLoader;
import net.zaminmc.zaminshop.feature.shop.runtime.ShopRuntimeBuildResult;
import net.zaminmc.zaminshop.feature.shop.runtime.ShopValidationService;
import net.zaminmc.zaminshop.gui.menu.ZMenuRegistry;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;

/**
 * Prepares and activates shop runtime snapshots. The shop is a single catalog:
 * a full runtime always replaces the whole catalog, while a category reload
 * swaps one category in place.
 */
public class ShopReloadService {
   private final ZaminShopPlugin plugin;
   private final ShopManager shopManager;
   private final ShopDefinitionLoader definitionLoader;
   private final ShopItemLoader itemLoader;
   private final ShopValidationService validationService;
   private final ShopLoader shopLoader;

   public ShopReloadService(ZaminShopPlugin plugin, ShopManager shopManager) {
      this.plugin = plugin;
      this.shopManager = shopManager;
      this.definitionLoader = new ShopDefinitionLoader();
      this.itemLoader = new ShopItemLoader(plugin);
      this.validationService = new ShopValidationService();
      this.shopLoader = new ShopLoader(plugin, this.definitionLoader, this.itemLoader, this.validationService);
   }

   public ShopLoadReport loadInto(Set<Shop> activeShops) {
      PreparedShopRuntime preparedRuntime = this.prepareFullRuntime();
      this.activateFullRuntime(preparedRuntime);
      return preparedRuntime.getReport();
   }

   public PreparedShopRuntime prepareFullRuntime() {
      ShopRuntimeBuildResult result = this.shopLoader.prepareFullRuntime();
      return new PreparedShopRuntime(result.getCatalog(), result.getShops(), result.getReport());
   }

   public PreparedShopRuntime captureCurrentRuntime() {
      return new PreparedShopRuntime(
         this.shopManager.getShopCatalog(),
         new LinkedHashSet<Shop>(this.shopManager.shops),
         this.shopManager.getLastLoadReport()
      );
   }

   public void activateFullRuntime(PreparedShopRuntime preparedRuntime) {
      if (preparedRuntime == null) {
         return;
      }

      this.shopManager.applyPreparedRuntime(preparedRuntime.getCatalog(), preparedRuntime.getShops(), preparedRuntime.getReport());
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
   }

   /**
    * Scoped reload of the shop surface: the main menu, the shared menus and
    * every category. Settings and other built-in GUIs are not reloaded.
    */
   public ShopLoadReport reloadShop() {
      PreparedShopReload preparedReload = this.prepareShopReload();
      if (preparedReload.getReport().hasErrors()) {
         return preparedReload.getReport();
      }

      this.plugin.replaceMenuRuntime(preparedReload.getMenuRegistry());
      this.activateFullRuntime(preparedRuntimeFrom(preparedReload));
      return preparedReload.getReport();
   }

   private PreparedShopRuntime preparedRuntimeFrom(PreparedShopReload preparedReload) {
      return new PreparedShopRuntime(this.shopManager.getShopCatalog(), preparedReload.getShops(), preparedReload.getReport());
   }

   public PreparedShopReload prepareShopReload() {
      ShopLoadReport report = new ShopLoadReport();
      ZMenuRegistry preparedRegistry = ZMenuRegistry.load(this.plugin, this.plugin.getMenuRegistry());
      ShopRuntimeBuildResult result = this.shopLoader.prepareFullRuntime();
      report.merge(result.getReport());
      if (report.hasErrors()) {
         return new PreparedShopReload(this.shopManager.shops, this.plugin.getMenuRegistry(), report);
      }

      return new PreparedShopReload(result.getShops(), preparedRegistry, report);
   }

   public void activateShopReload(PreparedShopReload preparedReload) {
      if (preparedReload == null) {
         return;
      }

      this.plugin.replaceMenuRuntime(preparedReload.getMenuRegistry());
      this.shopManager.replaceShops(preparedReload.getShops());
      this.shopManager.refreshCommandMappingsInternal();
      this.shopManager.updateLastLoadReport(preparedReload.getReport());
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
   }

   public ShopLoadReport reloadCategory(String categoryId) {
      PreparedCategoryReload preparedReload = this.prepareCategoryReload(categoryId);
      if (preparedReload == null || preparedReload.getReport().hasErrors() || preparedReload.getShop() == null) {
         return preparedReload == null ? new ShopLoadReport() : preparedReload.getReport();
      }

      this.activateCategoryReload(preparedReload);
      return preparedReload.getReport();
   }

   public PreparedCategoryReload prepareCategoryReload(String categoryId) {
      ShopLoadReport report = new ShopLoadReport();
      ShopConfigSource source = this.plugin.getShopFileManager().getCategorySource(categoryId, report);
      if (source == null) {
         report.error("shops", "category was not found.");
         return new PreparedCategoryReload(null, report);
      }

      Set<Shop> compiled = new HashSet<Shop>();
      Map<String, ShopConfigSource> loadedSources = new LinkedHashMap<String, ShopConfigSource>();
      try {
         Shop shop = this.definitionLoader.load(source, report);
         compiled.add(shop);
         loadedSources.put(shop.getId(), source);
         report.incrementLoadedShops();
      } catch (RuntimeException exception) {
         report.incrementSkippedShops();
         report.error(source.describe(""), "shop not loaded: " + exception.getMessage());
      }

      this.loadItems(compiled, loadedSources, report);
      if (!compiled.isEmpty()) {
         Shop reloadedShop = compiled.iterator().next();
         this.validationService.validateCommandMappings(this.mergeCategoryReloadShops(reloadedShop), this.shopManager.getShopCatalog(), report);
      }
      if (report.hasErrors() || compiled.isEmpty()) {
         return new PreparedCategoryReload(null, report);
      }

      return new PreparedCategoryReload(compiled.iterator().next(), report);
   }

   public void activateCategoryReload(PreparedCategoryReload preparedReload) {
      if (preparedReload == null || preparedReload.getShop() == null) {
         return;
      }

      Shop reloadedShop = preparedReload.getShop();
      removeShop(this.shopManager.shops, reloadedShop.getId());
      this.shopManager.shops.add(reloadedShop);
      this.shopManager.refreshCommandMappingsInternal();
      this.shopManager.updateLastLoadReport(preparedReload.getReport());
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
   }

   private void loadItems(Set<Shop> compiledShops, Map<String, ShopConfigSource> loadedSources, ShopLoadReport report) {
      int loadedItems = 0;
      int skippedItems = 0;
      for(Shop shop : compiledShops) {
         ShopConfigSource source = loadedSources.get(shop.getId());
         if (source == null) {
            continue;
         }

         net.zaminmc.zaminshop.feature.shop.ShopLoadStats stats = this.itemLoader.loadShopItems(shop, source, report, compiledShops);
         loadedItems += stats.getLoadedItems();
         skippedItems += stats.getSkippedItems();
      }

      report.addLoadedItems(loadedItems);
      report.addSkippedItems(skippedItems);
   }

   private Shop findShop(Set<Shop> shops, String shopId) {
      for(Shop shop : shops) {
         if (shop.getId().equalsIgnoreCase(shopId)) {
            return shop;
         }
      }
      return null;
   }

   private Set<Shop> mergeCategoryReloadShops(Shop preparedShop) {
      Set<Shop> merged = new LinkedHashSet<Shop>();
      for(Shop activeShop : this.shopManager.shops) {
         if (activeShop == null || preparedShop == null || !activeShop.getId().equalsIgnoreCase(preparedShop.getId())) {
            merged.add(activeShop);
         }
      }
      if (preparedShop != null) {
         merged.add(preparedShop);
      }
      return merged;
   }

   private static void removeShop(Set<Shop> shops, String shopId) {
      if (shops == null || shopId == null) {
         return;
      }

      shops.removeIf((shop) -> shopId.equalsIgnoreCase(shop.getId()));
   }

   public static final class PreparedShopRuntime {
      private final ShopCatalog catalog;
      private final Set<Shop> shops;
      private final ShopLoadReport report;

      private PreparedShopRuntime(ShopCatalog catalog, Set<Shop> shops, ShopLoadReport report) {
         this.catalog = catalog;
         this.shops = shops == null ? Collections.<Shop>emptySet() : new LinkedHashSet<Shop>(shops);
         this.report = report == null ? new ShopLoadReport() : report;
      }

      public ShopCatalog getCatalog() {
         return this.catalog;
      }

      public Set<Shop> getShops() {
         return this.shops;
      }

      public ShopLoadReport getReport() {
         return this.report;
      }
   }

   public static final class PreparedShopReload {
      private final Set<Shop> shops;
      private final ZMenuRegistry menuRegistry;
      private final ShopLoadReport report;

      private PreparedShopReload(Set<Shop> shops, ZMenuRegistry menuRegistry, ShopLoadReport report) {
         this.shops = shops == null ? Collections.<Shop>emptySet() : new LinkedHashSet<Shop>(shops);
         this.menuRegistry = menuRegistry;
         this.report = report == null ? new ShopLoadReport() : report;
      }

      public Set<Shop> getShops() {
         return this.shops;
      }

      public ZMenuRegistry getMenuRegistry() {
         return this.menuRegistry;
      }

      public ShopLoadReport getReport() {
         return this.report;
      }
   }

   public static final class PreparedCategoryReload {
      private final Shop shop;
      private final ShopLoadReport report;

      private PreparedCategoryReload(Shop shop, ShopLoadReport report) {
         this.shop = shop;
         this.report = report == null ? new ShopLoadReport() : report;
      }

      public Shop getShop() {
         return this.shop;
      }

      public ShopLoadReport getReport() {
         return this.report;
      }
   }
}
