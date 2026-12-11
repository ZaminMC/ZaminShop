package net.zaminmc.zaminshop.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class SettingsTest {
   @Test
   void missingLegacyButtonItemPathIsTreatedAsNotConfigured() {
      YamlConfiguration config = new YamlConfiguration();
      ItemStack fallback = new ItemStack(Material.PAPER, 1);

      assertFalse(Settings.hasConfiguredItem(config, "buttons.goBack.item"));
      assertSame(fallback, Settings.loadOptionalConfigItem(config, "buttons.goBack.item", fallback));
   }

   @Test
   void explicitButtonItemSectionIsDetected() {
      YamlConfiguration config = new YamlConfiguration();
      config.set("buttons.goBack.item.material", "BARRIER");

      assertTrue(Settings.hasConfiguredItem(config, "buttons.goBack.item"));
   }
}
