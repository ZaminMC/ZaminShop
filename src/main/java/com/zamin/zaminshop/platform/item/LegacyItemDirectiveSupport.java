package com.zamin.zaminshop.platform.item;

import com.zamin.zaminshop.config.canonical.CompatibilityWarning;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Bridges older provider-specific keys into the shared material directive format.
 */
public final class LegacyItemDirectiveSupport {
   private LegacyItemDirectiveSupport() {
   }

   public static void applyCompatibilityMaterial(ConfigurationSection section) {
      if (section == null || StringUtils.isNotBlank(section.getString("material"))) {
         return;
      }

      String directive = findLegacyDirective(section);
      if (directive != null) {
         section.set("material", directive);
      }
   }

   public static List<CompatibilityWarning> inspect(ConfigurationSection section, String path) {
      if (section == null) {
         return Collections.emptyList();
      }

      String safePath = StringUtils.defaultIfBlank(path, section.getCurrentPath());
      if (StringUtils.isBlank(safePath)) {
         safePath = "item";
      }

      List<CompatibilityWarning> warnings = new ArrayList<>();
      addWarningIfPresent(warnings, safePath, section, "oraxen", "legacy 'oraxen' key is deprecated. Use material: oraxen-<item-id>.");
      addWarningIfPresent(warnings, safePath, section, "nexo", "legacy 'nexo' key is deprecated. Use material: nexo-<item-id>.");
      addWarningIfPresent(warnings, safePath, section, "itemsAdder", "legacy 'itemsAdder' key is deprecated. Use material: itemsadder-namespace:item.");
      addWarningIfPresent(warnings, safePath, section, "headDatabase", "legacy 'headDatabase' key is deprecated. Use material: hdb-<id>.");
      if (section.isConfigurationSection("mmoItems")) {
         warnings.add(new CompatibilityWarning(safePath + ".mmoItems", "legacy 'mmoItems' section is deprecated. Use material: mmoitems-type:id."));
      }
      return warnings;
   }

   private static void addWarningIfPresent(List<CompatibilityWarning> warnings, String path, ConfigurationSection section, String key, String message) {
      if (section.isSet(key)) {
         warnings.add(new CompatibilityWarning(path + "." + key, message));
      }
   }

   private static String findLegacyDirective(ConfigurationSection section) {
      String oraxen = section.getString("oraxen");
      if (StringUtils.isNotBlank(oraxen)) {
         return "oraxen-" + oraxen.trim();
      }

      String nexo = section.getString("nexo");
      if (StringUtils.isNotBlank(nexo)) {
         return "nexo-" + nexo.trim();
      }

      String itemsAdder = section.getString("itemsAdder");
      if (StringUtils.isNotBlank(itemsAdder)) {
         return "itemsadder-" + itemsAdder.trim();
      }

      String headDatabase = section.getString("headDatabase");
      if (StringUtils.isNotBlank(headDatabase)) {
         return "hdb-" + headDatabase.trim();
      }

      ConfigurationSection mmoItems = section.getConfigurationSection("mmoItems");
      if (mmoItems != null) {
         String type = mmoItems.getString("type");
         String id = mmoItems.getString("id");
         if (StringUtils.isNotBlank(type) && StringUtils.isNotBlank(id)) {
            return "mmoitems-" + type.trim() + ":" + id.trim();
         }
      }

      return null;
   }
}
