package net.zaminmc.zaminshop.config.menu;

import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.platform.item.MaterialNameResolver;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

final class MaterialDirectiveValidator {
   void validateMaterial(String filePath, String prefix, ConfigurationSection item, MenuValidationReport report) {
      String material = item.getString("material");
      try {
         if (isRuntimePlaceholderMaterial(material)) {
            return;
         }

         if (this.isStructuredMaterial(material)) {
            String validationMessage = MaterialDirectiveParser.validationMessage(material);
            if (validationMessage != null) {
               report.addWarning(filePath, prefix + ".material", validationMessage + " This item will be skipped.");
               return;
            }

            String providerName = MaterialDirectiveParser.requiredProvider(material);
            ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
            if (providerName != null && plugin != null && plugin.getItemManager() != null && !plugin.getItemManager().hasProvider(providerName)) {
               report.addWarning(filePath, prefix + ".material", providerName + " is not available. This item will be skipped.");
            }
            return;
         }

         if (Bukkit.getServer() == null) {
            if (!this.isResolvableWithoutServer(material)) {
               report.addWarning(filePath, prefix + ".material", "Unknown material '" + material + "'. This item will be skipped.");
            }
            return;
         }

         MaterialNameResolver.resolve(material, item.getString("data", item.getString("damage")));
      } catch (RuntimeException exception) {
         report.addWarning(filePath, prefix + ".material", exception.getMessage() + " This item will be skipped.");
      }
   }

   boolean isStructuredMaterial(String material) {
      return MaterialDirectiveParser.isStructuredMaterial(material);
   }

   boolean isRuntimePlaceholderMaterial(String material) {
      return material != null && material.indexOf('%') >= 0;
   }

   private boolean isResolvableWithoutServer(String material) {
      if (material == null || material.trim().isEmpty()) {
         return false;
      }

      String trimmed = material.trim();
      if (this.isStructuredMaterial(trimmed)) {
         return true;
      }

      String normalized = trimmed.toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
      return Material.getMaterial(normalized) != null || MaterialNameResolver.describeLegacyAlias(normalized) != null;
   }
}
