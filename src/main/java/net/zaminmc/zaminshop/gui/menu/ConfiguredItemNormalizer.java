package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.config.ConfigurationKeys;
import net.zaminmc.zaminshop.util.PlaceholderUtils;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class ConfiguredItemNormalizer {
   private ConfiguredItemNormalizer() {
   }

   public static void normalizeInto(ConfigurationSection target, ConfigurationSection sourceSection, Player player, Map<String, String> placeholders) {
      ConfiguredStaticMenu.copyConfiguredSection(sourceSection, target);
      String displayName = firstNonBlank(ConfigurationKeys.getString(sourceSection, "display-name"), sourceSection.getString("name"));
      if (displayName != null) {
         target.set("name", displayName);
      }

      if (ConfigurationKeys.isList(sourceSection, "item-flags")) {
         target.set("flags", ConfigurationKeys.getStringList(sourceSection, "item-flags"));
      }

      Object modelData = firstNonNull(ConfigurationKeys.get(sourceSection, "custom-model-data"), sourceSection.get("model"));
      if (modelData != null) {
         target.set("custom-model-data", modelData);
         target.set("model", modelData);
      }

      String baseColor = ConfigurationKeys.getString(sourceSection, "base-color");
      if (StringUtils.isNotBlank(baseColor) && !target.isSet("color")) {
         target.set("color", baseColor);
      }

      String rgb = sourceSection.getString("rgb");
      if (StringUtils.isNotBlank(rgb)) {
         if (!target.isSet("color")) {
            target.set("color", rgb);
         }

         if (!target.isSet("potion.color")) {
            target.set("potion.color", rgb);
         }
      }

      if (ConfigurationKeys.isList(sourceSection, "banner-meta") && !target.isConfigurationSection("patterns")) {
         ConfigurationSection patterns = target.createSection("patterns");
         List<String> entries = ConfigurationKeys.getStringList(sourceSection, "banner-meta");

         for(int index = 0; index < entries.size(); ++index) {
            String[] parts = entries.get(index).split(";");
            if (parts.length >= 2) {
               patterns.set(index + ".color", parts[0].trim());
               patterns.set(index + ".type", parts[1].trim());
            }
         }
      }

      String trimMaterial = ConfigurationKeys.getString(sourceSection, "trim-material");
      String trimPattern = ConfigurationKeys.getString(sourceSection, "trim-pattern");
      if (StringUtils.isNotBlank(trimMaterial) || StringUtils.isNotBlank(trimPattern)) {
         if (StringUtils.isNotBlank(trimMaterial) && !target.isSet("armorTrim.material")) {
            target.set("armorTrim.material", trimMaterial);
         }

         if (StringUtils.isNotBlank(trimPattern) && !target.isSet("armorTrim.pattern")) {
            target.set("armorTrim.pattern", trimPattern);
         }
      }

      target.set("quantity", resolveAmount(sourceSection, player, placeholders, sourceSection.getInt("amount", sourceSection.getInt("quantity", 1))));
   }

   public static int resolveAmount(ConfigurationSection sourceSection, Player player, Map<String, String> placeholders, int fallback) {
      if (sourceSection == null) {
         return Math.max(1, fallback);
      } else {
         String dynamicAmount = ConfigurationKeys.getString(sourceSection, "dynamic-amount");
         if (dynamicAmount != null) {
            try {
               return Math.max(1, Integer.parseInt(PlaceholderUtils.apply(player, dynamicAmount, placeholders)));
            } catch (NumberFormatException ignored) {
            }
         }

         return Math.max(1, sourceSection.getInt("amount", sourceSection.getInt("quantity", fallback)));
      }
   }

   private static String firstNonBlank(String... values) {
      for(String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private static Object firstNonNull(Object... values) {
      for(Object value : values) {
         if (value != null) {
            return value;
         }
      }

      return null;
   }
}
