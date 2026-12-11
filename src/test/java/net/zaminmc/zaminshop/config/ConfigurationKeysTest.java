package net.zaminmc.zaminshop.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigurationKeysTest {
   @Test
   void acceptsHyphenAndUnderscoreSpellings() {
      YamlConfiguration hyphenated = new YamlConfiguration();
      hyphenated.set("display-name", "Hyphen");
      YamlConfiguration underscored = new YamlConfiguration();
      underscored.set("display_name", "Underscore");

      assertEquals("Hyphen", ConfigurationKeys.getString(hyphenated, "display-name"));
      assertEquals("Underscore", ConfigurationKeys.getString(underscored, "display-name"));
   }
}
