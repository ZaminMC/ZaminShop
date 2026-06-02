package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.bootstrap.ZaminShopPlugin;
import com.zamin.zaminshop.event.ShopsPostLoadEvent;
import com.zamin.zaminshop.feature.shop.loading.ShopConfigSource;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.ArrayList;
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

   public ShopReloadService(ZaminShopPlugin plugin, ShopManager shopManager) {
      this.plugin = plugin;
      this.shopManager = shopManager;
      this.definitionLoader = new ShopDefinitionLoader();
      this.itemLoader = new ShopItemLoader(plugin);
   }

   public ShopLoadReport loadInto(Set<Shop> activeShops) {
      ShopLoadReport report = this.loadShops(activeShops, true);
      Bukkit.getPluginManager().callEvent(new ShopsPostLoadEvent());
      return report;
   }

   public ShopLoadReport validateOnly(Set<Shop> currentShops) {
      return this.loadShops(currentShops, false);
   }

   private ShopLoadReport loadShops(Set<Shop> targetShops, boolean activateLoadedShops) {
      ShopLoadReport report = new ShopLoadReport();
      Set<Shop> compiledShops = activateLoadedShops ? targetShops : new HashSet<Shop>();
      compiledShops.clear();
      Map<String, ShopConfigSource> loadedSources = new LinkedHashMap<String, ShopConfigSource>();
      this.shopManager.setShopPacks(this.plugin.getShopFileManager().getShopPacks(report));

      for(ShopConfigSource source : this.plugin.getShopFileManager().getShopSources(report)) {
         String shopId = source.getShopId();
         if (this.findShop(compiledShops, shopId) != null) {
            report.incrementSkippedShops();
            report.error(source.describe(""), "duplicate shop id '" + shopId + "', shop skipped.");
            continue;
         }

         try {
            Shop shop = this.definitionLoader.load(source, report);
            compiledShops.add(shop);
            loadedSources.put(shopId, source);
            report.incrementLoadedShops();
         } catch (RuntimeException exception) {
            report.incrementSkippedShops();
            report.error(source.describe(""), "shop not loaded: " + exception.getMessage());
         }
      }

      this.loadItems(compiledShops, loadedSources, report);
      this.validateCommandMappings(compiledShops, report);
      if (activateLoadedShops) {
         report.logToConsole(this.plugin, false);
      }

      return report;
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

   private void validateCommandMappings(Set<Shop> compiledShops, ShopLoadReport report) {
      Map<String, String> rootOwnerByCommand = new LinkedHashMap<>();
      for(ShopPackDefinition shopPack : this.shopManager.getShopPacksById().values()) {
         for(String commandLabel : shopPack.getCommandLabels()) {
            String normalizedCommand = normalizeCommand(commandLabel);
            if (normalizedCommand.isEmpty()) {
               report.warn("config.yml -> shops." + shopPack.getId() + ".open_command", "shop pack command labels must not be empty.");
               continue;
            }

            String existingOwner = rootOwnerByCommand.putIfAbsent(normalizedCommand, "shop pack '" + shopPack.getId() + "'");
            if (existingOwner != null && !existingOwner.equals("shop pack '" + shopPack.getId() + "'")) {
               report.warn("config.yml -> shops." + shopPack.getId(), "command '" + normalizedCommand + "' is already claimed by " + existingOwner + ".");
            }
         }
      }

      Map<String, String> shopOwnerByCommand = new LinkedHashMap<>();
      for(Shop shop : compiledShops) {
         List<String> invalidSubCommands = new ArrayList<>();
         for(String openCommand : shop.getMenuDefinition() == null ? java.util.Collections.<String>emptyList() : shop.getMenuDefinition().getOpenCommands()) {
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

         Set<String> seenSubCommands = new LinkedHashSet<>();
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

            ShopPackDefinition shopPack = shop.getPackId() == null ? null : this.shopManager.getShopPack(shop.getPackId());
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

   private static String normalizeCommand(String value) {
      return value == null ? "" : value.trim().replaceFirst("^/", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
   }
}
