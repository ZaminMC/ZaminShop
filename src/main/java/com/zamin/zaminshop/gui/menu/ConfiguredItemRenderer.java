package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.config.canonical.CanonicalItemSpec;
import com.zamin.zaminshop.util.ItemUtils;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConfiguredItemRenderer {
   private ConfiguredItemRenderer() {
   }

   public static ItemStack render(Player player, ConfigurationSection sourceSection, CanonicalItemSpec itemSpec, Map<String, String> placeholders) {
      ItemStack compiled = ConfiguredItemCompiler.compile(player, sourceSection, itemSpec, placeholders);
      return compiled == null ? null : ItemUtils.applyViewerPlaceholders(player, compiled, placeholders);
   }

   public static ItemStack render(Player player, ConfigurationSection sourceSection, String resolvedMaterial, Map<String, String> placeholders) {
      ItemStack compiled = ConfiguredItemCompiler.compile(player, sourceSection, resolvedMaterial, placeholders);
      return compiled == null ? null : ItemUtils.applyViewerPlaceholders(player, compiled, placeholders);
   }
}
