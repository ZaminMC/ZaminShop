package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.config.canonical.CanonicalItemSpec;
import com.zamin.zaminshop.platform.item.MaterialDirectiveParser;
import com.zamin.zaminshop.util.ItemUtils;
import com.zamin.zaminshop.util.PlaceholderUtils;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConfiguredItemCompiler {
   private ConfiguredItemCompiler() {
   }

   public static ItemStack compile(Player player, ConfigurationSection sourceSection, CanonicalItemSpec itemSpec, Map<String, String> placeholders) {
      if (sourceSection == null || itemSpec == null) {
         return null;
      } else {
         YamlConfiguration yaml = new YamlConfiguration();
         ConfigurationSection item = yaml.createSection("item");
         ConfiguredItemNormalizer.normalizeInto(item, sourceSection, player, placeholders);
         MaterialDirectiveParser.apply(item, PlaceholderUtils.apply(player, itemSpec.getMaterial(), placeholders));
         item.set("damage", PlaceholderUtils.apply(player, itemSpec.getDamage(), placeholders));
         item.set("quantity", ConfiguredItemNormalizer.resolveAmount(sourceSection, player, placeholders, itemSpec.getQuantity()));
         item.set("name", itemSpec.getName());
         return ItemUtils.loadItemStackFromSection(item, sourceSection.getCurrentPath());
      }
   }

   public static ItemStack compile(Player player, ConfigurationSection sourceSection, String resolvedMaterial, Map<String, String> placeholders) {
      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection item = yaml.createSection("item");
      ConfiguredItemNormalizer.normalizeInto(item, sourceSection, player, placeholders);
      MaterialDirectiveParser.apply(item, resolvedMaterial);
      return ItemUtils.loadItemStackFromSection(item, sourceSection == null ? "item" : sourceSection.getCurrentPath());
   }
}
