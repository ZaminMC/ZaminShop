package net.zaminmc.zaminshop.config.canonical;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CanonicalItemSpecTest {
   @Test
   void parsesModernItemSpecWithoutBukkitResolution() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("item.material", "BLACK_STAINED_GLASS_PANE");
      config.set("item.quantity", 3);
      config.set("item.name", "&fPane");
      config.set("item.lore", java.util.Arrays.asList("&7Line"));
      config.set("item.glow", true);
      config.set("item.item_flags", java.util.Arrays.asList("HIDE_ATTRIBUTES"));
      config.set("item.custom-model-data", "1200");

      CanonicalItemSpec spec = CanonicalItemSpec.fromConfig(config.getConfigurationSection("item"));

      assertEquals("BLACK_STAINED_GLASS_PANE", spec.getMaterial());
      assertEquals(3, spec.getQuantity());
      assertEquals("1200", spec.getCustomModelData());
      assertTrue(spec.isGlow());
      assertEquals(java.util.Arrays.asList("HIDE_ATTRIBUTES"), spec.getFlags());
   }
}
