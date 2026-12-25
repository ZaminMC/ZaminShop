package net.zaminmc.zaminshop.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.TestBukkit;
import net.zaminmc.zaminshop.service.item.ItemManager;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettingsTest {
   private ZaminShopPlugin plugin;

   @BeforeEach
   void setUp() throws Exception {
      TestBukkit.install();
      this.plugin = mock(ZaminShopPlugin.class);
      ItemManager itemManager = mock(ItemManager.class);
      when(this.plugin.getItemManager()).thenReturn(itemManager);
      when(itemManager.loadItem(any())).thenAnswer(invocation -> {
         ConfigurationSection itemConfig = invocation.getArgument(0);
         Material material = Material.matchMaterial(itemConfig.getString("material", "STONE"));
         return material == null ? null : new ItemStack(material, 1);
      });
      setPluginInstance(this.plugin);
   }

   @AfterEach
   void tearDown() throws Exception {
      setPluginInstance(null);
   }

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

   /**
    * Regression: the bundled gui-settings.yml defines no shop-menu filler, and the
    * menu runtime loader must treat the filler as optional instead of throwing the
    * no-arg MissingItemDefinitionException ("The shop entry does not define an
    * item.") during first-run startup, which used to disable the whole plugin on
    * every server with default files.
    */
   @Test
   void bundledGuiSettingsLoadWithoutShopMenuFiller() {
      YamlConfiguration guiSettings = loadBundledGuiSettings();
      assertFalse(guiSettings.isConfigurationSection("shop-menu.filler.item"),
         "precondition: the bundled gui-settings.yml ships no shop-menu filler");

      MenuRuntimeSettingsLoadResult result = assertDoesNotThrow(() -> MenuRuntimeSettingsLoader.load(guiSettings),
         "first-run startup must survive a gui-settings.yml without shop-menu.filler.item");

      assertNotNull(result);
      assertEquals(Material.AIR, result.getShopMenuFillItem().getType(), "a missing filler keeps the AIR default");
   }

   @Test
   void configuredShopMenuFillerIsStillLoaded() {
      YamlConfiguration guiSettings = loadBundledGuiSettings();
      guiSettings.createSection("shop-menu.filler.item");
      guiSettings.set("shop-menu.filler.item.material", "BLUE_STAINED_GLASS_PANE");

      MenuRuntimeSettingsLoadResult result = assertDoesNotThrow(() -> MenuRuntimeSettingsLoader.load(guiSettings));

      assertEquals(Material.BLUE_STAINED_GLASS_PANE, result.getShopMenuFillItem().getType(),
         "an explicitly configured filler must still be applied");
   }

   private static YamlConfiguration loadBundledGuiSettings() {
      InputStream input = SettingsTest.class.getClassLoader().getResourceAsStream("gui-settings.yml");
      assertNotNull(input, "gui-settings.yml is missing from the bundled resources");
      return YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
   }

   private static void setPluginInstance(ZaminShopPlugin plugin) throws Exception {
      Field instanceField = ZaminShopPlugin.class.getDeclaredField("instance");
      instanceField.setAccessible(true);
      instanceField.set(null, plugin);
   }
}
