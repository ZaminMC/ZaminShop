package net.zaminmc.zaminshop.gui.menu;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfiguredItemCompilerSupportTest {
   @Test
   void normalizesSharedAliasesAndDynamicAmount() {
      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection source = yaml.createSection("source");
      source.set("display-name", "&aExample");
      source.set("item-flags", Arrays.asList("HIDE_ATTRIBUTES"));
      source.set("custom_model_data", 12);
      source.set("base_color", "WHITE");
      source.set("rgb", "10, 20, 30");
      source.set("banner_meta", Arrays.asList("BLACK;BASE", "WHITE;BORDER"));
      source.set("trim_material", "iron");
      source.set("trim_pattern", "sentry");
      source.set("dynamic_amount", "%amount%");

      YamlConfiguration targetYaml = new YamlConfiguration();
      ConfigurationSection target = ConfiguredItemCompilerSupport.prepareSectionForLoading(targetYaml.createSection("item"), source, null, Collections.singletonMap("%amount%", "7"));

      assertEquals("&aExample", target.getString("name"));
      assertEquals(12, target.getInt("model"));
      assertEquals(12, target.getInt("custom-model-data"));
      assertEquals("WHITE", target.getString("color"));
      assertEquals("10, 20, 30", target.getString("potion.color"));
      assertEquals("BLACK", target.getString("patterns.0.color"));
      assertEquals("BASE", target.getString("patterns.0.type"));
      assertEquals("iron", target.getString("armorTrim.material"));
      assertEquals("sentry", target.getString("armorTrim.pattern"));
      assertEquals(7, ConfiguredItemCompilerSupport.resolveAmount(source, null, Collections.singletonMap("%amount%", "7"), 1));
   }

   @Test
   void preservesFormattingOnlyDisplayNames() {
      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection source = yaml.createSection("source");
      source.set("display-name", "&r");

      YamlConfiguration targetYaml = new YamlConfiguration();
      ConfigurationSection target = ConfiguredItemCompilerSupport.prepareSectionForLoading(targetYaml.createSection("item"), source, null, Collections.<String, String>emptyMap());

      assertEquals("&r", target.getString("name"));
   }
}
