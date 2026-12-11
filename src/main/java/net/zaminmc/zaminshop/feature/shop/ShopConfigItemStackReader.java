package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

/** Loads a shop item display ItemStack from a category config item section. */
final class ShopConfigItemStackReader {
   private ShopConfigItemStackReader() {
   }

   static ItemStack load(ConfigurationSection section) {
      if (section.isConfigurationSection("item")) {
         return ItemUtils.loadItemStackFromSection(section.getConfigurationSection("item"), section.getCurrentPath() + ".item");
      }

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection item = yaml.createSection("item");
      copySection(section, item);
      String material = section.getString("material");
      MaterialDirectiveParser.apply(item, material);
      if (section.isSet("damage")) {
         item.set("damage", section.get("damage"));
      } else if (section.isSet("data")) {
         item.set("damage", section.get("data"));
      }
      item.set("quantity", section.getInt("amount", section.getInt("quantity", 1)));
      item.set("name", readString(section, "display-name", "display_name", "name"));

      return ItemUtils.loadItemStackFromSection(item, section.getCurrentPath());
   }

   private static void copySection(ConfigurationSection source, ConfigurationSection target) {
      if (source == null || target == null) {
         return;
      }

      for (String key : source.getKeys(false)) {
         Object value = source.get(key);
         if (value instanceof ConfigurationSection) {
            copySection((ConfigurationSection) value, target.createSection(key));
         } else {
            target.set(key, value);
         }
      }
   }

   private static String readString(ConfigurationSection section, String... keys) {
      for (String key : keys) {
         if (section.isString(key)) {
            return section.getString(key);
         }
      }
      return null;
   }
}
