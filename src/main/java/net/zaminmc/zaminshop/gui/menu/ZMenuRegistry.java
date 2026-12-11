package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.config.menu.MenuSchemaValidator;
import net.zaminmc.zaminshop.config.menu.MenuValidationDiagnostic;
import net.zaminmc.zaminshop.config.menu.MenuValidationReport;
import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import net.zaminmc.zaminshop.gui.menu.model.ZMenuDefinition;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;

public class ZMenuRegistry {
   private static final List<String> BUILT_IN_MENU_IDS = Collections.unmodifiableList(java.util.Arrays.asList("amount-selector", "bulk-buy", "bulk-sell", "recent", "favorites", "search", "sell", "confirm-purchase"));
   private final Map<String, ZMenuDefinition> menus;
   private final Map<String, String> openCommands;

   private ZMenuRegistry(Map<String, ZMenuDefinition> menus, Map<String, String> openCommands) {
      this.menus = Collections.unmodifiableMap(new LinkedHashMap<>(menus));
      this.openCommands = Collections.unmodifiableMap(new LinkedHashMap<>(openCommands));
   }

   public static ZMenuRegistry load(ZaminShopPlugin plugin) {
      return load(plugin, null);
   }

   public static ZMenuRegistry load(ZaminShopPlugin plugin, ZMenuRegistry previousRegistry) {
      ConfiguredItemRenderer.clearStaticCache();
      ZMenuLoader loader = new ZMenuLoader();
      MenuSchemaValidator validator = new MenuSchemaValidator();
      Map<String, ZMenuDefinition> definitions = new LinkedHashMap<>();
      Map<String, String> fixedMenuFiles = fixedMenuFiles(plugin);
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "amount-selector", plugin.getConfigAmountSelector());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "bulk-buy", plugin.getConfigBulkBuy());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "bulk-sell", plugin.getConfigBulkSell());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "recent", plugin.getConfigRecentMenu());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "favorites", plugin.getConfigFavoritesMenu());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "search", plugin.getConfigSearchMenu());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "sell", plugin.getConfigSellGui());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "confirm-purchase", plugin.getConfigConfirmPurchaseMenu());
      net.zaminmc.zaminshop.feature.shop.ShopCatalog catalog = plugin.getShopFileManager().getShopCatalog(new net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport());
      if (catalog != null && catalog.getMainFile().isFile()) {
         org.bukkit.configuration.file.YamlConfiguration mainMenuConfiguration = plugin.getShopFileManager().loadYamlConfiguration(catalog.getMainFile(), catalog.getFileLabel(), new net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport());
         if (mainMenuConfiguration != null && (mainMenuConfiguration.isSet("menu_title") || mainMenuConfiguration.isSet("items"))) {
            ZMenuDefinition definition = loadDefinition(plugin, previousRegistry, loader, validator, catalog.getMenuId(), catalog.getFileLabel(), mainMenuConfiguration);
            if (definition != null) {
               definitions.put(catalog.getMenuId(), definition);
               catalog.replaceCommandLabels(new java.util.LinkedHashSet<>(definition.getOpenCommands()));
            }
         }
      }
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.AMOUNT_SELECTOR, "shops/shared_menus/amount-selectors/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.AMOUNT_SELECTOR));
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_BUY, "shops/shared_menus/bulk-buy/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_BUY));
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_SELL, "shops/shared_menus/bulk-sell/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_SELL));
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.PURCHASE_CONFIRMATION, "shops/shared_menus/purchase-confirmation/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.PURCHASE_CONFIRMATION));

      java.util.List<File> guiFolders = new java.util.ArrayList<File>();
      guiFolders.add(new File(plugin.getDataFolder(), "menus"));
      for (File guiFolder : guiFolders) {
      if (guiFolder.isDirectory()) {
         try {
            for (Path path : listYamlFiles(guiFolder)) {
               File file = path.toFile();
               String id = toMenuId(guiFolder, file);
               String normalizedFolder = guiFolder.getPath().replace('\\', '/');
               String rootLabel = "menus";
               String relativeFile = rootLabel + "/" + guiFolder.toPath().relativize(file.toPath()).toString().replace('\\', '/');
               if ("gui-settings".equalsIgnoreCase(id) || fixedMenuFiles.containsValue(relativeFile.toLowerCase(Locale.ROOT))) {
                  continue;
               }

               try {
                  YamlLoader.Result loadResult = YamlLoader.load(file);
                  if (!loadResult.hasConfiguration()) {
                     plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' was skipped. " + loadResult.getError());
                     preservePreviousDefinition(previousRegistry, definitions, id);
                     continue;
                  }

                  for(String warning : loadResult.getWarnings()) {
                     plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' " + warning);
                  }

                  org.bukkit.configuration.ConfigurationSection configuration = loadResult.getConfiguration();
                  ZMenuDefinition definition = loadDefinition(plugin, previousRegistry, loader, validator, id, relativeFile, configuration);
                  if (definition != null) {
                     definitions.put(id, definition);
                  }
               } catch (Exception exception) {
                  plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' was skipped. " + exception.getMessage());
                  preservePreviousDefinition(previousRegistry, definitions, id);
               }
            }
         } catch (Exception exception) {
            plugin.warning("Warning: failed to scan custom GUI menus. " + exception.getMessage());
         }
      }
      }

      Map<String, String> commandMap = new LinkedHashMap<>();
      for(Map.Entry<String, ZMenuDefinition> entry : definitions.entrySet()) {
         for(String command : entry.getValue().getOpenCommands()) {
            String normalized = normalizeCommand(command);
            if (!normalized.isEmpty()) {
               commandMap.putIfAbsent(normalized, entry.getKey());
            }
         }
      }

      return new ZMenuRegistry(definitions, commandMap);
   }

   public static ZMenuRegistry replaceMenus(ZMenuRegistry currentRegistry, Map<String, ZMenuDefinition> replacements, java.util.Collection<String> removals) {
      Map<String, ZMenuDefinition> definitions = new LinkedHashMap<String, ZMenuDefinition>();
      if (currentRegistry != null) {
         definitions.putAll(currentRegistry.getMenus());
      }
      if (removals != null) {
         for(String removal : removals) {
            if (removal != null) {
               definitions.remove(removal);
            }
         }
      }
      if (replacements != null) {
         definitions.putAll(replacements);
      }
      Map<String, String> commands = new LinkedHashMap<String, String>();
      for(Map.Entry<String, ZMenuDefinition> entry : definitions.entrySet()) {
         for(String command : entry.getValue().getOpenCommands()) {
            String normalized = normalizeCommand(command);
            if (!normalized.isEmpty()) {
               commands.putIfAbsent(normalized, entry.getKey());
            }
         }
      }
      return new ZMenuRegistry(definitions, commands);
   }

   public static Map<String, ZMenuDefinition> loadShopMainAndSharedMenus(ZaminShopPlugin plugin, ZMenuRegistry previousRegistry, org.bukkit.configuration.ConfigurationSection mainMenuConfiguration, String fileLabel) {
      Map<String, ZMenuDefinition> definitions = new LinkedHashMap<String, ZMenuDefinition>();
      if (plugin == null) {
         return definitions;
      }

      ZMenuLoader loader = new ZMenuLoader();
      MenuSchemaValidator validator = new MenuSchemaValidator();
      if (mainMenuConfiguration != null) {
         ZMenuDefinition definition = loadDefinition(plugin, previousRegistry, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.MAIN_MENU_ID, fileLabel, mainMenuConfiguration);
         if (definition != null) {
            definitions.put(net.zaminmc.zaminshop.feature.shop.ShopCatalog.MAIN_MENU_ID, definition);
         }
      }

      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.AMOUNT_SELECTOR, "shops/shared_menus/amount-selectors/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.AMOUNT_SELECTOR));
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_BUY, "shops/shared_menus/bulk-buy/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_BUY));
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_SELL, "shops/shared_menus/bulk-sell/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.BULK_SELL));
      loadSharedMenu(plugin, previousRegistry, definitions, loader, validator, net.zaminmc.zaminshop.feature.shop.ShopCatalog.PURCHASE_CONFIRMATION, "shops/shared_menus/purchase-confirmation/" + plugin.getShopFileManager().readSharedMenuFileName(net.zaminmc.zaminshop.feature.shop.ShopCatalog.PURCHASE_CONFIRMATION));
      return definitions;
   }

   private static void loadFixedMenu(ZaminShopPlugin plugin, ZMenuRegistry previousRegistry, Map<String, ZMenuDefinition> definitions, ZMenuLoader loader, MenuSchemaValidator validator, String id, ZaminConfig config) {
      try {
         String filePath = config == null ? "guis/" + id + ".yml" : config.getName();
         MenuValidationReport report = validator.validate(filePath, config.getConfig());
         if (report.hasErrors()) {
            plugin.warning("Warning: built-in GUI '" + id + "' was skipped. " + firstError(report));
            preservePreviousDefinition(previousRegistry, definitions, id);
            return;
         }

         ZMenuDefinition definition = loader.load(id, config);
         ConfiguredItemRenderer.prime(definition);
         definitions.put(id, definition);
      } catch (Exception exception) {
         plugin.warning("Warning: built-in GUI '" + id + "' was skipped. " + exception.getMessage());
         preservePreviousDefinition(previousRegistry, definitions, id);
      }
   }

   private static Map<String, String> fixedMenuFiles(ZaminShopPlugin plugin) {
      Map<String, String> files = new LinkedHashMap<>();
      putMenuFile(files, "amount-selector", plugin.getConfigAmountSelector());
      putMenuFile(files, "bulk-buy", plugin.getConfigBulkBuy());
      putMenuFile(files, "bulk-sell", plugin.getConfigBulkSell());
      putMenuFile(files, "recent", plugin.getConfigRecentMenu());
      putMenuFile(files, "favorites", plugin.getConfigFavoritesMenu());
      putMenuFile(files, "search", plugin.getConfigSearchMenu());
      putMenuFile(files, "sell", plugin.getConfigSellGui());
      putMenuFile(files, "confirm-purchase", plugin.getConfigConfirmPurchaseMenu());
      return files;
   }

   private static void putMenuFile(Map<String, String> files, String id, ZaminConfig config) {
      if (config != null && config.getName() != null) {
         files.put(id, config.getName().replace('\\', '/').toLowerCase(Locale.ROOT));
      }
   }

   private static String firstError(MenuValidationReport report) {
      for(MenuValidationDiagnostic diagnostic : report.getDiagnostics()) {
         if (diagnostic.getSeverity() == MenuValidationDiagnostic.Severity.ERROR) {
            return diagnostic.getMessage();
         }
      }

      return "configuration check failed.";
   }

   private static void preservePreviousDefinition(ZMenuRegistry previousRegistry, Map<String, ZMenuDefinition> definitions, String id) {
      if (previousRegistry == null) {
         return;
      }

      ZMenuDefinition previous = previousRegistry.get(id);
      if (previous != null) {
         definitions.put(id, previous);
      }
   }

   private static ZMenuDefinition loadDefinition(ZaminShopPlugin plugin, ZMenuRegistry previousRegistry, ZMenuLoader loader, MenuSchemaValidator validator, String menuId, String filePath, org.bukkit.configuration.ConfigurationSection configuration) {
      try {
         MenuValidationReport report = validator.validate(filePath, configuration);
         if (report.hasErrors()) {
            plugin.warning("Warning: menu '" + filePath + "' was skipped. " + firstError(report));
            return previousRegistry == null ? null : previousRegistry.get(menuId);
         }

         ZMenuDefinition definition = loader.load(menuId, configuration);
         ConfiguredItemRenderer.prime(definition);
         return definition;
      } catch (Exception exception) {
         plugin.warning("Warning: menu '" + filePath + "' was skipped. " + exception.getMessage());
         return previousRegistry == null ? null : previousRegistry.get(menuId);
      }
   }

   private static void loadSharedMenu(ZaminShopPlugin plugin, ZMenuRegistry previousRegistry, Map<String, ZMenuDefinition> definitions, ZMenuLoader loader, MenuSchemaValidator validator, String family, String relativePath) {
      File file = new File(plugin.getDataFolder(), relativePath);
      String menuId = family;
      if (!file.isFile()) {
         plugin.warning("Warning: shared menu '" + relativePath + "' was not found.");
         preservePreviousDefinition(previousRegistry, definitions, menuId);
         return;
      }

      YamlLoader.Result result = YamlLoader.load(file);
      if (!result.hasConfiguration()) {
         plugin.warning("Warning: shared menu '" + relativePath + "' could not be loaded. " + result.getError());
         preservePreviousDefinition(previousRegistry, definitions, menuId);
         return;
      }

      for(String warning : result.getWarnings()) {
         plugin.warning("Warning: shared menu '" + relativePath + "' " + warning);
      }

      ZMenuDefinition definition = loadDefinition(plugin, previousRegistry, loader, validator, menuId, relativePath, result.getConfiguration());
      if (definition != null) {
         definitions.put(menuId, definition);
      }
   }

   static String toMenuId(File root, File file) {
      String relative = root.toPath().relativize(file.toPath()).toString().replace('\\', '/');
      return relative.toLowerCase(Locale.ROOT).endsWith(".yml") ? relative.substring(0, relative.length() - 4) : relative;
   }

   static List<Path> listYamlFiles(File root) throws java.io.IOException {
      try (Stream<Path> stream = Files.walk(root.toPath())) {
         return stream
            .filter((path) -> path.toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
            .collect(Collectors.toList());
      }
   }

   private static String normalizeCommand(String value) {
      return value == null ? "" : value.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }

   public ZMenuDefinition get(String id) {
      return this.menus.get(id);
   }

   public String findMenuByCommand(String label, String[] args) {
      List<String> parts = new ArrayList<>();
      if (label != null && !label.trim().isEmpty()) {
         parts.add(label.trim().toLowerCase(Locale.ROOT));
      }
      if (args != null) {
         for(String arg : args) {
            if (arg != null && !arg.trim().isEmpty()) {
               parts.add(arg.trim().toLowerCase(Locale.ROOT));
            }
         }
      }

      return this.openCommands.get(String.join(" ", parts));
   }

   public String findMenuByRootCommand(String label) {
      return this.openCommands.get(normalizeCommand(label));
   }

   public Map<String, ZMenuDefinition> getMenus() {
      return this.menus;
   }
}
