package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCatalog;
import java.util.LinkedHashSet;
import java.util.Locale;

public final class ShopRegistry {
   private final ZaminShopPlugin plugin;

   public ShopRegistry(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public void refreshCommandMappings(ShopRuntime runtime) {
      runtime.getShopByCommand().clear();

      ShopCatalog catalog = runtime.getCatalog();
      if (catalog != null) {
         if (this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(catalog.getMenuId()) != null) {
            catalog.replaceCommandLabels(new LinkedHashSet<String>(this.plugin.getMenuRegistry().get(catalog.getMenuId()).getOpenCommands()));
         }

         for(String commandLabel : catalog.getCommandLabels()) {
            if (commandLabel == null || commandLabel.trim().isEmpty()) {
               continue;
            }

            String normalizedLabel = commandLabel.trim().toLowerCase(Locale.ROOT);
            if (this.isReservedRootCommand(normalizedLabel)) {
               this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_PACK_DUPLICATE, normalizedLabel, "built-in command", catalog.getMenuId()));
               continue;
            }

            // The main menu command is not a category shortcut; it is registered
            // separately by the dynamic command registrar.
         }
      }

      for(Shop shop : runtime.getShops()) {
         if (shop == null || shop.getMenuDefinition() == null) {
            continue;
         }

         for(String openCommand : shop.getMenuDefinition().getOpenCommands()) {
            String normalizedCommand = normalizeOpenCommand(openCommand);
            if (normalizedCommand.isEmpty()) {
               continue;
            }

            String existingShopId = runtime.getShopByCommand().putIfAbsent(normalizedCommand, shop.getId());
            if (existingShopId != null && !existingShopId.equalsIgnoreCase(shop.getId())) {
               this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_SHOP_DUPLICATE, normalizedCommand, existingShopId, shop.getId()));
            }
         }

         if (catalog == null || catalog.getCommandLabels().isEmpty() || shop.getOpenSubCommands().isEmpty()) {
            continue;
         }

         for(String mainCommand : catalog.getCommandLabels()) {
            String normalizedMainCommand = normalizeOpenCommand(mainCommand);
            if (normalizedMainCommand.isEmpty()) {
               continue;
            }

            for(String openSubCommand : shop.getOpenSubCommands()) {
               String normalizedSubCommand = normalizeOpenCommand(openSubCommand);
               if (normalizedSubCommand.isEmpty()) {
                  continue;
               }

               String fullCommand = normalizedMainCommand + " " + normalizedSubCommand;
               String existingShopId = runtime.getShopByCommand().putIfAbsent(fullCommand, shop.getId());
               if (existingShopId != null && !existingShopId.equalsIgnoreCase(shop.getId())) {
                  this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_SHOP_SUB_DUPLICATE, fullCommand, existingShopId, shop.getId()));
               }
            }
         }
      }
   }

   private boolean isReservedRootCommand(String command) {
      return "shop".equals(command) || "zaminshop".equals(command) || "zshop".equals(command) || "zhop".equals(command);
   }

   private String formatWarning(Lang key, String command, String existingOwner, String targetOwner) {
      return key.format("%command%", command, "%existing%", existingOwner, "%target%", targetOwner);
   }

   private static String normalizeOpenCommand(String raw) {
      if (raw == null) {
         return "";
      }

      String normalized = raw.trim().toLowerCase(Locale.ROOT);
      if (normalized.startsWith("/")) {
         normalized = normalized.substring(1).trim();
      }

      return normalized.replaceAll("\\s+", " ");
   }
}
