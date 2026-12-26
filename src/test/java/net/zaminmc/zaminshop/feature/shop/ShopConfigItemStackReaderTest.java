package net.zaminmc.zaminshop.feature.shop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

class ShopConfigItemStackReaderTest {
   @Test
   void appliesStructuredSpawnerMaterialBeforeDelegatingToItemLoader() {
      YamlConfiguration yaml = new YamlConfiguration();
      ConfigurationSection section = yaml.createSection("item");
      section.set("material", "SPAWNER-ZOMBIE");
      section.set("display-name", "&aZombie Spawner");

      try (MockedStatic<net.zaminmc.zaminshop.util.ItemUtils> itemUtils = mockStatic(net.zaminmc.zaminshop.util.ItemUtils.class)) {
         itemUtils.when(() -> net.zaminmc.zaminshop.util.ItemUtils.loadItemStackFromSection(any(), anyString())).thenAnswer(invocation -> {
            ConfigurationSection normalized = invocation.getArgument(0);
            assertEquals("SPAWNER", normalized.getString("material"));
            assertEquals("ZOMBIE", normalized.getString("mob"));
            assertEquals("&aZombie Spawner", normalized.getString("name"));
            return mock(ItemStack.class);
         });

         ShopConfigItemStackReader.load(section);
      }
   }
}
