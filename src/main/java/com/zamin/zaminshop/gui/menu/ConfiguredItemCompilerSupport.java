package com.zamin.zaminshop.gui.menu;

import com.zamin.zaminshop.config.canonical.CanonicalItemSpec;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConfiguredItemCompilerSupport {
   private ConfiguredItemCompilerSupport() {
   }

   public static ItemStack compile(Player player, ConfigurationSection sourceSection, CanonicalItemSpec itemSpec, Map<String, String> placeholders) {
      return ConfiguredItemCompiler.compile(player, sourceSection, itemSpec, placeholders);
   }

   public static ConfigurationSection prepareSectionForLoading(ConfigurationSection target, ConfigurationSection sourceSection, Player player, Map<String, String> placeholders) {
      ConfiguredItemNormalizer.normalizeInto(target, sourceSection, player, placeholders);
      return target;
   }

   public static int resolveAmount(ConfigurationSection sourceSection, Player player, Map<String, String> placeholders, int fallback) {
      return ConfiguredItemNormalizer.resolveAmount(sourceSection, player, placeholders, fallback);
   }
}
