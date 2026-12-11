package net.zaminmc.zaminshop.feature.shop.runtime;

import net.zaminmc.zaminshop.feature.shop.Shop;
import net.zaminmc.zaminshop.feature.shop.ShopCatalog;
import net.zaminmc.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ShopValidationService {
   public void validateCommandMappings(Set<Shop> compiledShops, ShopCatalog catalog, ShopLoadReport report) {
      if (catalog != null) {
         for(String commandLabel : catalog.getCommandLabels()) {
            String normalizedCommand = normalizeCommand(commandLabel);
            if (normalizedCommand.isEmpty()) {
               report.error(catalog.getFileLabel(), "main menu command labels must not be empty.");
            }
         }
      }

      for(Shop shop : compiledShops) {
         List<String> invalidSubCommands = new ArrayList<String>();
         if (shop.getOpenSubCommands().isEmpty()) {
            continue;
         }

         for(String openSubCommand : shop.getOpenSubCommands()) {
            String normalizedSubCommand = normalizeCommand(openSubCommand);
            if (normalizedSubCommand.isEmpty()) {
               invalidSubCommands.add(openSubCommand);
            }
         }

         if (!invalidSubCommands.isEmpty()) {
            report.error(shop.getId(), "open_sub_commands contains empty values: " + invalidSubCommands);
         }
      }
   }

   private String normalizeCommand(String command) {
      if (command == null) {
         return "";
      }

      String normalized = command.trim().toLowerCase(Locale.ROOT);
      if (normalized.startsWith("/")) {
         normalized = normalized.substring(1).trim();
      }

      return normalized.replaceAll("\\s+", " ");
   }
}
