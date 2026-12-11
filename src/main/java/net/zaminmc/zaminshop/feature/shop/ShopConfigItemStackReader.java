package net.zaminmc.zaminshop.feature.shop;

import net.zaminmc.zaminshop.util.ItemUtils;
import net.zaminmc.zaminshop.gui.menu.ConfiguredItemCompilerSupport;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

final class ShopConfigItemStackReader {
   private ShopConfigItemStackReader() {
   }

   static ItemStack load(ConfigurationSection section) {
      if (section.isConfigurationSection("item")) {
         return ItemUtils.loadItemStackFromSection(section.getConfigurationSection("item"), section.getCurrentPath() + ".item");
      }

      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection item = ConfiguredItemCompilerSupport.prepareSectionForLoading(yaml.createSection("item"), section, null, java.util.Collections.emptyMap());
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

   private static String readString(ConfigurationSection section, String... keys) {
      for(String key : keys) {
         if (section.isString(key)) {
            return section.getString(key);
         }
      }
      return null;
   }
}
