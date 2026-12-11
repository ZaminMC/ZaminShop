package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.Lang;
import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopPackDefinition;
import java.util.LinkedHashSet;
import java.util.Locale;

public final class ShopRegistry {
   private final ZaminShopPlugin plugin;

   public ShopRegistry(ZaminShopPlugin plugin) {
      this.plugin = plugin;
   }

   public void refreshCommandMappings(ShopRuntime runtime) {
      runtime.getShopPackByCommand().clear();
      runtime.getShopByCommand().clear();
      for(ShopPackDefinition shopPack : runtime.getShopPacksById().values()) {
         if (this.plugin.getMenuRegistry() != null && this.plugin.getMenuRegistry().get(shopPack.getMenuId()) != null) {
            shopPack.replaceCommandLabels(new LinkedHashSet<String>(this.plugin.getMenuRegistry().get(shopPack.getMenuId()).getOpenCommands()));
         }

         if (shopPack.getCommandLabels() == null) {
            continue;
         }

         for(String commandLabel : shopPack.getCommandLabels()) {
            if (commandLabel == null || commandLabel.trim().isEmpty()) {
               continue;
            }

            String normalizedLabel = commandLabel.trim().toLowerCase(Locale.ROOT);
            String existingPackId = runtime.getShopPackByCommand().putIfAbsent(normalizedLabel, shopPack.getId());
            if (existingPackId != null && !existingPackId.equalsIgnoreCase(shopPack.getId())) {
               this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_PACK_DUPLICATE, normalizedLabel, existingPackId, shopPack.getId()));
            }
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

         ShopPackDefinition shopPack = shop.getPackId() == null ? null : runtime.getShopPacksById().get(shop.getPackId().toLowerCase(Locale.ROOT));
         if (shopPack == null || shopPack.getCommandLabels().isEmpty() || shop.getOpenSubCommands().isEmpty()) {
            continue;
         }

         for(String packCommand : shopPack.getCommandLabels()) {
            String normalizedPackCommand = normalizeOpenCommand(packCommand);
            if (normalizedPackCommand.isEmpty()) {
               continue;
            }

            for(String openSubCommand : shop.getOpenSubCommands()) {
               String normalizedSubCommand = normalizeOpenCommand(openSubCommand);
               if (normalizedSubCommand.isEmpty()) {
                  continue;
               }

               String fullCommand = normalizedPackCommand + " " + normalizedSubCommand;
               String existingShopId = runtime.getShopByCommand().putIfAbsent(fullCommand, shop.getId());
               if (existingShopId != null && !existingShopId.equalsIgnoreCase(shop.getId())) {
                  this.plugin.warning(this.formatWarning(Lang.WARN_COMMAND_SHOP_SUB_DUPLICATE, fullCommand, existingShopId, shop.getId()));
               }
            }
         }
      }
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
