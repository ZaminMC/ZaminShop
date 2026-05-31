package com.zamin.zaminshop.feature.shop;

import com.zamin.zaminshop.util.ItemUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

final class ShopConfigItemStackReader {
   private ShopConfigItemStackReader() {
   }

   static ItemStack load(ConfigurationSection section) {
      if (section.isConfigurationSection("item")) {
         return ItemUtils.loadItemStackFromConfig(section, "item");
      }

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection item = yaml.createSection("item");
      item.set("material", section.getString("material"));
      item.set("quantity", section.getInt("amount", section.getInt("quantity", 1)));
      if (section.isSet("damage")) {
         item.set("damage", section.get("damage"));
      } else if (section.isSet("data")) {
         item.set("damage", section.get("data"));
      }

      item.set("name", readString(section, "display-name", "display_name", "name"));
      item.set("lore", section.getStringList("lore"));
      item.set("glow", section.getBoolean("glow", false));
      if (section.isList("item-flags")) {
         item.set("flags", section.getStringList("item-flags"));
      } else if (section.isList("item_flags")) {
         item.set("flags", section.getStringList("item_flags"));
      }
      if (section.isSet("custom-model-data")) {
         item.set("custom-model-data", section.get("custom-model-data"));
      } else if (section.isSet("custom_model_data")) {
         item.set("custom-model-data", section.get("custom_model_data"));
      }

      return ItemUtils.loadItemStackFromConfig(yaml, "item");
   }

   private static String readString(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (section.isString(key)) {
            return section.getString(key);
         }
      }
      return null;
   }
}
