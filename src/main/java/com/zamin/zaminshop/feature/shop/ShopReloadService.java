package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.event.ShopsPostLoadEvent;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import com.zamin.zaminshop.feature.shop.runtime.ShopLoader;
import com.zamin.zaminshop.feature.shop.runtime.ShopRuntimeBuildResult;
import com.zamin.zaminshop.feature.shop.runtime.ShopValidationService;
import com.zamin.zaminshop.gui.menu.ZMenuRegistry;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;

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
      return new PreparedShopRuntime(result.getShopPacks(), result.getShops(), result.getReport());
   }

   public PreparedShopRuntime captureCurrentRuntime() {
      return new PreparedShopRuntime(
         new ArrayList<ShopPackDefinition>(this.shopManager.getShopPacksById().values()),
         new LinkedHashSet<Shop>(this.shopManager.shops),
         this.shopManager.getLastLoadReport()
      );
   }

   public void activateFullRuntime(PreparedShopRuntime preparedRuntime) {
      if (preparedRuntime == null) {
         return;
      }

      this.shopManager.applyPreparedRuntime(preparedRuntime.getShopPacks(), preparedRuntime.getShops(), preparedRuntime.getReport());
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
   }

   public ShopLoadReport reloadShopPack(String packId) {
      PreparedPackReload preparedReload = this.prepareShopPackReload(packId);
      if (preparedReload == null || preparedReload.getReport().hasErrors()) {
         return preparedReload == null ? new ShopLoadReport() : preparedReload.getReport();
      }

      this.activateShopPackReload(preparedReload);
      return preparedReload.getReport();
   }

   public PreparedPackReload prepareShopPackReload(String packId) {
      ShopLoadReport report = new ShopLoadReport();
      ShopPackDefinition pack = this.plugin.getShopFileManager().getShopPack(packId, report);
      if (pack == null) {
         report.error("shops/packs/" + String.valueOf(packId), "shop pack was not found.");
         return new PreparedPackReload(null, Collections.<Shop>emptySet(), this.plugin.getMenuRegistry(), report);
      }

      ShopFileManager.ShopMenuSource menuSource = this.plugin.getShopFileManager().getShopMenuSource(pack.getId(), report);
      if (menuSource == null) {
         report.error(pack.getFileLabel(), "shop pack menu could not be loaded.");
         return new PreparedPackReload(pack, Collections.<Shop>emptySet(), this.plugin.getMenuRegistry(), report);
      }

      Map<String, ZMenuDefinition> packMenus = ZMenuRegistry.loadPackMenus(this.plugin, this.plugin.getMenuRegistry(), menuSource);
      if (!hasRequiredPackMenus(packMenus, pack)) {
         report.error(pack.getFileLabel(), "shop pack menus could not be prepared.");
         return new PreparedPackReload(pack, Collections.<Shop>emptySet(), this.plugin.getMenuRegistry(), report);
      }

      Set<Shop> compiledShops = new LinkedHashSet<Shop>();
      Map<String, ShopConfigSource> loadedSources = new LinkedHashMap<String, ShopConfigSource>();
      for(ShopConfigSource source : this.plugin.getShopFileManager().getCategorySources(pack, report)) {
         if (this.findShop(compiledShops, source.getShopId()) != null) {
            report.incrementSkippedShops();
            report.error(source.describe(""), "duplicate shop id '" + source.getShopId() + "', shop skipped.");
            continue;
         }

         try {
            Shop shop = this.definitionLoader.load(source, report);
            compiledShops.add(shop);
            loadedSources.put(shop.getId(), source);
            report.incrementLoadedShops();
         } catch (RuntimeException exception) {
            report.incrementSkippedShops();
            report.error(source.describe(""), "shop not loaded: " + exception.getMessage());
         }
      }

      this.loadItems(compiledShops, loadedSources, report);
      this.validationService.validateCommandMappings(this.mergePackReloadShops(compiledShops, pack.getId()), this.mergePackReloadPacks(pack), report);
      if (report.hasErrors()) {
         return new PreparedPackReload(pack, compiledShops, this.plugin.getMenuRegistry(), report);
      }

      ZMenuRegistry preparedRegistry = ZMenuRegistry.replaceMenus(this.plugin.getMenuRegistry(), packMenus, Collections.<String>emptyList());
      return new PreparedPackReload(pack, compiledShops, preparedRegistry, report);
   }

   public void activateShopPackReload(PreparedPackReload preparedReload) {
      if (preparedReload == null || preparedReload.getPack() == null) {
         return;
      }

      this.shopManager.replaceShopPack(preparedReload.getPack());
      removePackShops(this.shopManager.shops, preparedReload.getPack().getId());
      this.shopManager.shops.addAll(preparedReload.getShops());
      this.plugin.replaceMenuRuntime(preparedReload.getMenuRegistry());
      this.shopManager.refreshCommandMappings();
      this.shopManager.updateLastLoadReport(preparedReload.getReport());
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
   }

   public ShopLoadReport reloadCategory(String packId, String categoryId) {
      PreparedCategoryReload preparedReload = this.prepareCategoryReload(packId, categoryId);
      if (preparedReload == null || preparedReload.getReport().hasErrors() || preparedReload.getShop() == null) {
         return preparedReload == null ? new ShopLoadReport() : preparedReload.getReport();
      }

      this.activateCategoryReload(preparedReload);
      return preparedReload.getReport();
   }

   public PreparedCategoryReload prepareCategoryReload(String packId, String categoryId) {
      ShopLoadReport report = new ShopLoadReport();
      ShopConfigSource source = this.plugin.getShopFileManager().getCategorySource(packId, categoryId, report);
      if (source == null) {
         report.error("shops/packs/" + String.valueOf(packId) + "/categories/" + String.valueOf(categoryId) + ".yml", "category was not found.");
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
         this.validationService.validateCommandMappings(this.mergeCategoryReloadShops(reloadedShop), new ArrayList<ShopPackDefinition>(this.shopManager.getShopPacksById().values()), report);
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
      this.shopManager.refreshCommandMappings();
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

         ShopLoadStats stats = this.itemLoader.loadShopItems(shop, source, report, compiledShops);
         loadedItems += stats.getLoadedItems();
         skippedItems += stats.getSkippedItems();
      }

      report.addLoadedItems(loadedItems);
      report.addSkippedItems(skippedItems);
   }

   private void validateCommandMappings(Set<Shop> compiledShops, List<ShopPackDefinition> shopPacks, ShopLoadReport report) {
      Map<String, String> rootOwnerByCommand = new LinkedHashMap<String, String>();
      for(ShopPackDefinition shopPack : shopPacks) {
         for(String commandLabel : shopPack.getCommandLabels()) {
            String normalizedCommand = normalizeCommand(commandLabel);
            if (normalizedCommand.isEmpty()) {
               report.warn(shopPack.getFileLabel(), "shop pack command labels must not be empty.");
               continue;
            }

            String existingOwner = rootOwnerByCommand.putIfAbsent(normalizedCommand, "shop pack '" + shopPack.getId() + "'");
            if (existingOwner != null && !existingOwner.equals("shop pack '" + shopPack.getId() + "'")) {
               report.warn(shopPack.getFileLabel(), "command '" + normalizedCommand + "' is already claimed by " + existingOwner + ".");
            }
         }
      }

      Map<String, String> shopOwnerByCommand = new LinkedHashMap<String, String>();
      for(Shop shop : compiledShops) {
         List<String> invalidSubCommands = new ArrayList<String>();
         for(String openCommand : shop.getMenuDefinition() == null ? Collections.<String>emptyList() : shop.getMenuDefinition().getOpenCommands()) {
            String normalizedCommand = normalizeCommand(openCommand);
            if (normalizedCommand.isEmpty()) {
               report.warn(shop.getId(), "open_command entries must not be empty.");
               continue;
            }

            String existingOwner = shopOwnerByCommand.putIfAbsent(normalizedCommand, shop.getId());
            if (existingOwner != null && !existingOwner.equalsIgnoreCase(shop.getId())) {
               report.warn(shop.getId(), "open command '" + normalizedCommand + "' is already mapped to shop '" + existingOwner + "'.");
            }
         }

         Set<String> seenSubCommands = new LinkedHashSet<String>();
         for(String openSubCommand : shop.getOpenSubCommands()) {
            String normalizedSubCommand = normalizeCommand(openSubCommand);
            if (normalizedSubCommand.isEmpty()) {
               invalidSubCommands.add(String.valueOf(openSubCommand));
               continue;
            }

            if (normalizedSubCommand.contains(" ")) {
               invalidSubCommands.add(openSubCommand);
               continue;
            }

            if (!seenSubCommands.add(normalizedSubCommand)) {
               report.warn(shop.getId(), "duplicate open_sub_command '" + normalizedSubCommand + "' will be ignored.");
            }

            ShopPackDefinition shopPack = this.findShopPack(shopPacks, shop.getPackId());
            if (shopPack == null || shopPack.getCommandLabels().isEmpty()) {
               report.warn(shop.getId(), "open_sub_command '" + normalizedSubCommand + "' cannot be reached because the owning shop pack has no root command.");
               continue;
            }

            for(String packCommand : shopPack.getCommandLabels()) {
               String rootCommand = normalizeCommand(packCommand);
               if (rootCommand.isEmpty()) {
                  continue;
               }

               String fullCommand = rootCommand + " " + normalizedSubCommand;
               String existingOwner = shopOwnerByCommand.putIfAbsent(fullCommand, shop.getId());
               if (existingOwner != null && !existingOwner.equalsIgnoreCase(shop.getId())) {
                  report.warn(shop.getId(), "subcommand '" + fullCommand + "' is already mapped to shop '" + existingOwner + "'.");
               }
            }
         }

         if (!invalidSubCommands.isEmpty()) {
            report.warn(shop.getId(), "open_sub_command values must be single subcommand tokens. Invalid values: " + String.join(", ", invalidSubCommands));
         }
      }
   }

   private Shop findShop(Set<Shop> shops, String shopId) {
      for(Shop shop : shops) {
         if (shop.getId().equalsIgnoreCase(shopId)) {
            return shop;
         }
      }
      return null;
   }

   private ShopPackDefinition findShopPack(List<ShopPackDefinition> shopPacks, String packId) {
      if (shopPacks == null || packId == null) {
         return null;
      }

      for(ShopPackDefinition shopPack : shopPacks) {
         if (shopPack != null && packId.equalsIgnoreCase(shopPack.getId())) {
            return shopPack;
         }
      }

      return null;
   }

   private Set<Shop> mergePackReloadShops(Set<Shop> preparedPackShops, String packId) {
      Set<Shop> merged = new LinkedHashSet<Shop>();
      for(Shop activeShop : this.shopManager.shops) {
         if (activeShop == null || activeShop.getPackId() == null || !activeShop.getPackId().equalsIgnoreCase(packId)) {
            merged.add(activeShop);
         }
      }
      if (preparedPackShops != null) {
         merged.addAll(preparedPackShops);
      }
      return merged;
   }

   private List<ShopPackDefinition> mergePackReloadPacks(ShopPackDefinition preparedPack) {
      List<ShopPackDefinition> merged = new ArrayList<ShopPackDefinition>();
      for(ShopPackDefinition activePack : this.shopManager.getShopPacksById().values()) {
         if (activePack == null || preparedPack == null || !activePack.getId().equalsIgnoreCase(preparedPack.getId())) {
            merged.add(activePack);
         }
      }
      if (preparedPack != null) {
         merged.add(preparedPack);
      }
      return merged;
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

   private boolean hasRequiredPackMenus(Map<String, ZMenuDefinition> packMenus, ShopPackDefinition pack) {
      if (pack == null || packMenus == null) {
         return false;
      }

      if (!packMenus.containsKey(pack.getMenuId())) {
         return false;
      }

      return packMenus.containsKey(pack.getScopedMenuId(ShopPackDefinition.AMOUNT_SELECTOR))
         && packMenus.containsKey(pack.getScopedMenuId(ShopPackDefinition.BULK_BUY))
         && packMenus.containsKey(pack.getScopedMenuId(ShopPackDefinition.BULK_SELL))
         && packMenus.containsKey(pack.getScopedMenuId(ShopPackDefinition.PURCHASE_CONFIRMATION));
   }

   private static String normalizeCommand(String value) {
      return value == null ? "" : value.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   private static void removePackShops(Set<Shop> shops, String packId) {
      if (shops == null || packId == null) {
         return;
      }

      shops.removeIf((shop) -> packId.equalsIgnoreCase(shop.getPackId()));
   }

   private static void removeShop(Set<Shop> shops, String shopId) {
      if (shops == null || shopId == null) {
         return;
      }

      shops.removeIf((shop) -> shopId.equalsIgnoreCase(shop.getId()));
   }

   public static final class PreparedShopRuntime {
      private final List<ShopPackDefinition> shopPacks;
      private final Set<Shop> shops;
      private final ShopLoadReport report;

      private PreparedShopRuntime(List<ShopPackDefinition> shopPacks, Set<Shop> shops, ShopLoadReport report) {
         this.shopPacks = shopPacks == null ? Collections.<ShopPackDefinition>emptyList() : new ArrayList<ShopPackDefinition>(shopPacks);
         this.shops = shops == null ? Collections.<Shop>emptySet() : new LinkedHashSet<Shop>(shops);
         this.report = report == null ? new ShopLoadReport() : report;
      }

      public List<ShopPackDefinition> getShopPacks() {
         return this.shopPacks;
      }

      public Set<Shop> getShops() {
         return this.shops;
      }

      public ShopLoadReport getReport() {
         return this.report;
      }
   }

   public static final class PreparedPackReload {
      private final ShopPackDefinition pack;
      private final Set<Shop> shops;
      private final ZMenuRegistry menuRegistry;
      private final ShopLoadReport report;

      private PreparedPackReload(ShopPackDefinition pack, Set<Shop> shops, ZMenuRegistry menuRegistry, ShopLoadReport report) {
         this.pack = pack;
         this.shops = shops == null ? Collections.<Shop>emptySet() : new LinkedHashSet<Shop>(shops);
         this.menuRegistry = menuRegistry;
         this.report = report == null ? new ShopLoadReport() : report;
      }

      public ShopPackDefinition getPack() {
         return this.pack;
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
