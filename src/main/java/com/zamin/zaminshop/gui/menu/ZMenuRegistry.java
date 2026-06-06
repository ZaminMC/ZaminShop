package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.common.support.BConfig;
import com.zamin.zaminshop.config.menu.MenuSchemaValidator;
import com.zamin.zaminshop.config.menu.MenuValidationDiagnostic;
import com.zamin.zaminshop.config.menu.MenuValidationReport;
import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import com.zamin.zaminshop.gui.menu.model.ZMenuDefinition;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;

public class ZMenuRegistry {
   private static final List<String> BUILT_IN_MENU_IDS = Collections.unmodifiableList(java.util.Arrays.asList("amount-selector", "bulk-buy", "bulk-sell", "recent", "favorites", "search", "sell", "confirm-purchase", "player-settings", "admin-settings"));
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
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "player-settings", plugin.getConfigPlayerSettingsMenu());
      loadFixedMenu(plugin, previousRegistry, definitions, loader, validator, "admin-settings", plugin.getConfigAdminSettingsMenu());
      for(com.zamin.zaminshop.feature.shop.ShopFileManager.ShopMenuSource source : plugin.getShopFileManager().getShopMenuSources(new com.zamin.zaminshop.feature.shop.loading.ShopLoadReport())) {
         String menuId = source.getPack().getMenuId();
         try {
            MenuValidationReport report = validator.validate(source.getFileLabel(), source.getConfiguration());
            if (report.hasErrors()) {
               plugin.warning("Warning: shop pack menu '" + source.getFileLabel() + "' was skipped. " + firstError(report));
               preservePreviousDefinition(previousRegistry, definitions, menuId);
               continue;
            }

            ZMenuDefinition definition = loader.load(menuId, source.getConfiguration());
            ConfiguredItemRenderer.prime(definition);
            definitions.put(menuId, definition);
            source.getPack().replaceCommandLabels(new java.util.LinkedHashSet<>(definition.getOpenCommands()));
         } catch (Exception exception) {
            plugin.warning("Warning: shop pack menu '" + source.getFileLabel() + "' was skipped. " + exception.getMessage());
            preservePreviousDefinition(previousRegistry, definitions, menuId);
         }
      }

      File guiFolder = new File(plugin.getDataFolder(), "guis");
      if (guiFolder.isDirectory()) {
         try {
            Files.walk(guiFolder.toPath()).filter((path) -> path.toString().toLowerCase(Locale.ROOT).endsWith(".yml")).forEach((path) -> {
               File file = path.toFile();
               String id = toMenuId(guiFolder, file);
               String relativeFile = "guis/" + guiFolder.toPath().relativize(file.toPath()).toString().replace('\\', '/');
               if ("gui-settings".equalsIgnoreCase(id) || fixedMenuFiles.containsValue(relativeFile.toLowerCase(Locale.ROOT))) {
                  return;
               }

               try {
                  YamlLoadAssistant.Result loadResult = YamlLoadAssistant.load(file);
                  if (!loadResult.hasConfiguration()) {
                     plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' was skipped. " + loadResult.getError());
                     preservePreviousDefinition(previousRegistry, definitions, id);
                     return;
                  }

                  for(String warning : loadResult.getWarnings()) {
                     plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' " + warning);
                  }

                  FileConfiguration configuration = loadResult.getConfiguration();
                  MenuValidationReport report = validator.validate("guis/" + id + ".yml", configuration);
                  if (report.hasErrors()) {
                     plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' was skipped. " + firstError(report));
                     preservePreviousDefinition(previousRegistry, definitions, id);
                     return;
                  }

                  ZMenuDefinition definition = loader.load(id, configuration);
                  ConfiguredItemRenderer.prime(definition);
                  definitions.put(id, definition);
               } catch (Exception exception) {
                  plugin.warning("Warning: custom GUI '" + file.getPath().replace('\\', '/') + "' was skipped. " + exception.getMessage());
                  preservePreviousDefinition(previousRegistry, definitions, id);
               }
            });
         } catch (Exception exception) {
            plugin.warning("Warning: failed to scan custom GUI menus. " + exception.getMessage());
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

   private static void loadFixedMenu(ZaminShopPlugin plugin, ZMenuRegistry previousRegistry, Map<String, ZMenuDefinition> definitions, ZMenuLoader loader, MenuSchemaValidator validator, String id, BConfig config) {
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
      putMenuFile(files, "player-settings", plugin.getConfigPlayerSettingsMenu());
      putMenuFile(files, "admin-settings", plugin.getConfigAdminSettingsMenu());
      return files;
   }

   private static void putMenuFile(Map<String, String> files, String id, BConfig config) {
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

      return "validation failed.";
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

   static String toMenuId(File root, File file) {
      String relative = root.toPath().relativize(file.toPath()).toString().replace('\\', '/');
      return relative.toLowerCase(Locale.ROOT).endsWith(".yml") ? relative.substring(0, relative.length() - 4) : relative;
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
