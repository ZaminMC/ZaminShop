package net.zaminmc.zaminshop.gui.menu;

import java.util.Arrays;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguredItemRenderProfileTest {
   @Test
   void marksPlainConfiguredItemsAsCacheable() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("material", "STONE");
      config.set("display-name", "&aStone");
      config.set("lore", Arrays.asList("&7Simple"));

      assertTrue(ConfiguredItemRenderProfile.inspect(config).isCacheable());
   }

   @Test
   void marksPlaceholderDrivenItemsAsDynamic() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("material", "STONE");
      config.set("display-name", "%player_name%");

      assertFalse(ConfiguredItemRenderProfile.inspect(config).isCacheable());
   }

   @Test
   void marksDynamicAmountItemsAsDynamic() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("material", "STONE");
      config.set("dynamic-amount", "%zaminshop-page%");

      assertFalse(ConfiguredItemRenderProfile.inspect(config).isCacheable());
   }

   @Test
   void marksPlaceholderMaterialItemsAsDynamic() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("material", "%selected-item%");

      assertFalse(ConfiguredItemRenderProfile.inspect(config).isCacheable());
   }
}
