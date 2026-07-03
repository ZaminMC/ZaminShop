package com.zamin.zaminshop.feature.shop.runtime;

import com.zamin.zaminshop.feature.shop.Shop;
import com.zamin.zaminshop.feature.shop.ShopPackDefinition;
import com.zamin.zaminshop.feature.shop.loading.ShopLoadReport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ShopValidationService {
   public void validateCommandMappings(Set<Shop> compiledShops, List<ShopPackDefinition> shopPacks, ShopLoadReport report) {
      Map<String, String> rootOwnerByCommand = new LinkedHashMap<String, String>();
      for(ShopPackDefinition shopPack : shopPacks) {
         for(String commandLabel : shopPack.getCommandLabels()) {
            String normalizedCommand = normalizeCommand(commandLabel);
            if (normalizedCommand.isEmpty()) {
               report.error("shops/packs/" + shopPack.getFolderName() + "/" + shopPack.getMainFileName(), "shop pack command labels must not be empty.");
               continue;
            }

            String existingOwner = rootOwnerByCommand.putIfAbsent(normalizedCommand, "shop pack '" + shopPack.getId() + "'");
            if (existingOwner != null && !existingOwner.equals("shop pack '" + shopPack.getId() + "'")) {
               report.error("shops/packs/" + shopPack.getFolderName() + "/" + shopPack.getMainFileName(), "command '" + normalizedCommand + "' is already claimed by " + existingOwner + ".");
            }
         }
      }

      Map<String, String> shopOwnerByCommand = new LinkedHashMap<String, String>();
      for(Shop shop : compiledShops) {
         List<String> invalidSubCommands = new ArrayList<String>();
         for(String openCommand : shop.getMenuDefinition() == null ? Collections.<String>emptyList() : shop.getMenuDefinition().getOpenCommands()) {
            String normalizedCommand = normalizeCommand(openCommand);
            if (normalizedCommand.isEmpty()) {
               report.error(shop.getId(), "open_command entries must not be empty.");
               continue;
            }

            String existingOwner = shopOwnerByCommand.putIfAbsent(normalizedCommand, shop.getId());
            if (existingOwner != null && !existingOwner.equalsIgnoreCase(shop.getId())) {
               report.error(shop.getId(), "open command '" + normalizedCommand + "' is already mapped to shop '" + existingOwner + "'.");
            }
         }

         Collection<String> packCommands = shop.getPackId() == null ? Collections.<String>emptyList() : resolvePackCommands(shopPacks, shop.getPackId());
         if (packCommands.isEmpty() || shop.getOpenSubCommands().isEmpty()) {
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

   private Collection<String> resolvePackCommands(List<ShopPackDefinition> shopPacks, String packId) {
      for(ShopPackDefinition shopPack : shopPacks) {
         if (shopPack != null && shopPack.getId() != null && shopPack.getId().equalsIgnoreCase(packId)) {
            return shopPack.getCommandLabels();
         }
      }
      return Collections.emptyList();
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
