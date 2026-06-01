package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.config.canonical.CanonicalItemSpec;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConfiguredItemCompilerSupport {
   private ConfiguredItemCompilerSupport() {
   }

   public static ItemStack compile(Player player, ConfigurationSection sourceSection, CanonicalItemSpec itemSpec, Map<String, String> placeholders) {
      if (sourceSection == null || itemSpec == null) {
         return null;
      }

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection item = prepareSectionForLoading(yaml.createSection("item"), sourceSection, player, placeholders);
      ConfiguredStaticMenu.configureMaterial(item, PlaceholderUtils.apply(player, itemSpec.getMaterial(), placeholders));
      item.set("damage", PlaceholderUtils.apply(player, itemSpec.getDamage(), placeholders));
      item.set("quantity", resolveAmount(sourceSection, player, placeholders, itemSpec.getQuantity()));
      item.set("name", itemSpec.getName());
      return ItemUtils.loadItemStackFromConfig(yaml, "item");
   }

   public static ConfigurationSection prepareSectionForLoading(ConfigurationSection target, ConfigurationSection sourceSection, Player player, Map<String, String> placeholders) {
      ConfiguredStaticMenu.copyConfiguredSection(sourceSection, target);
      String displayName = firstNonBlank(sourceSection.getString("display-name"), sourceSection.getString("display_name"), sourceSection.getString("name"));
      if (displayName != null) {
         target.set("name", displayName);
      }

      if (sourceSection.isList("item-flags")) {
         target.set("flags", sourceSection.getStringList("item-flags"));
      } else if (sourceSection.isList("item_flags")) {
         target.set("flags", sourceSection.getStringList("item_flags"));
      }

      Object modelData = firstNonNull(sourceSection.get("model_data"), sourceSection.get("custom-model-data"), sourceSection.get("custom_model_data"), sourceSection.get("model"));
      if (modelData != null) {
         target.set("custom-model-data", modelData);
         target.set("model", modelData);
      }

      String baseColor = sourceSection.getString("base_color");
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

      if (sourceSection.isList("banner_meta") && !target.isConfigurationSection("patterns")) {
         ConfigurationSection patterns = target.createSection("patterns");
         List<String> entries = sourceSection.getStringList("banner_meta");
         for (int index = 0; index < entries.size(); index++) {
            String[] parts = entries.get(index).split(";");
            if (parts.length < 2) {
               continue;
            }

            patterns.set(index + ".color", parts[0].trim());
            patterns.set(index + ".type", parts[1].trim());
         }
      }

      if (StringUtils.isNotBlank(sourceSection.getString("trim_material")) || StringUtils.isNotBlank(sourceSection.getString("trim_pattern"))) {
         if (StringUtils.isNotBlank(sourceSection.getString("trim_material")) && !target.isSet("armorTrim.material")) {
            target.set("armorTrim.material", sourceSection.getString("trim_material"));
         }

         if (StringUtils.isNotBlank(sourceSection.getString("trim_pattern")) && !target.isSet("armorTrim.pattern")) {
            target.set("armorTrim.pattern", sourceSection.getString("trim_pattern"));
         }
      }

      target.set("quantity", resolveAmount(sourceSection, player, placeholders, sourceSection.getInt("amount", sourceSection.getInt("quantity", 1))));
      return target;
   }

   public static int resolveAmount(ConfigurationSection sourceSection, Player player, Map<String, String> placeholders, int fallback) {
      if (sourceSection == null) {
         return Math.max(1, fallback);
      }

      String dynamicAmount = firstNonBlank(sourceSection.getString("dynamic_amount"), sourceSection.getString("dynamic-amount"));
      if (dynamicAmount != null) {
         try {
            return Math.max(1, Integer.parseInt(PlaceholderUtils.apply(player, dynamicAmount, placeholders)));
         } catch (NumberFormatException ignored) {
         }
      }

      return Math.max(1, sourceSection.getInt("amount", sourceSection.getInt("quantity", fallback)));
   }

   private static String firstNonBlank(String... values) {
      for (String value : values) {
         if (value != null && !value.trim().isEmpty()) {
            return value;
         }
      }

      return null;
   }

   private static Object firstNonNull(Object... values) {
      for (Object value : values) {
         if (value != null) {
            return value;
         }
      }

      return null;
   }
}
