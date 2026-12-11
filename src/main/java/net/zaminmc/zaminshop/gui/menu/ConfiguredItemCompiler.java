package net.zaminmc.zaminshop.gui.menu;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.config.canonical.CanonicalItemSpec;
import net.zaminmc.zaminshop.platform.item.MaterialDirectiveParser;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderService;
import net.zaminmc.zaminshop.service.placeholder.PlaceholderSurface;
import net.zaminmc.zaminshop.util.ItemUtils;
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
         PlaceholderService placeholderService = placeholderService();
         // Material and damage are structural fields: internal placeholders only,
         // never PlaceholderAPI or language keys.
         ConfiguredItemNormalizer.normalizeInto(item, sourceSection, player, placeholders);
         MaterialDirectiveParser.apply(item, placeholderService == null ? itemSpec.getMaterial() : placeholderService.applyTextSurface(player, itemSpec.getMaterial(), placeholders, PlaceholderSurface.MATERIAL_FIELD));
         item.set("damage", placeholderService == null ? itemSpec.getDamage() : placeholderService.applyTextSurface(player, itemSpec.getDamage(), placeholders, PlaceholderSurface.MATERIAL_FIELD));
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

   private static PlaceholderService placeholderService() {
      ZaminShopPlugin plugin = ZaminShopPlugin.getInstance();
      return plugin == null ? null : plugin.getPlaceholderService();
   }
}
