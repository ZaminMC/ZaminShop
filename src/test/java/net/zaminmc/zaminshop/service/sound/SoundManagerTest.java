package net.zaminmc.zaminshop.service.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.zaminmc.zaminshop.bootstrap.ZaminShopPlugin;
import net.zaminmc.zaminshop.common.support.ZaminConfig;
import net.zaminmc.zaminshop.config.Settings;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class SoundManagerTest {
   @AfterEach
   void resetSettings() {
      Settings.setGuiConfigs(config(yaml("")), null, config(yaml("")), config(yaml("")), config(yaml("")));
   }

   @Test
   void loadsKebabCaseSoundKeys() {
      TestContext context = new TestContext(yaml("sounds:\n  main-menu-open: UI_BUTTON_CLICK\n"));

      context.manager.loadSounds();

      assertEquals(1, context.manager.getLoadedSoundCount());
      assertTrue(context.warnings.isEmpty());
   }

   @Test
   void acceptsLegacyEnumStyleSoundKeys() {
      TestContext context = new TestContext(yaml("sounds:\n  MAIN_MENU_OPEN: UI_BUTTON_CLICK\n"));

      context.manager.loadSounds();

      assertEquals(1, context.manager.getLoadedSoundCount());
      assertTrue(context.warnings.isEmpty());
   }

   @Test
   void missingOrDisabledSoundsDoNotWarn() {
      TestContext missing = new TestContext(yaml("sounds: {}\n"));
      missing.manager.loadSounds();
      assertTrue(missing.warnings.isEmpty());

      TestContext empty = new TestContext(yaml("sounds:\n  main-menu-open: \"\"\n"));
      empty.manager.loadSounds();
      assertTrue(empty.warnings.isEmpty());

      TestContext disabled = new TestContext(yaml("sounds:\n  main-menu-open: disabled\n"));
      disabled.manager.loadSounds();
      assertTrue(disabled.warnings.isEmpty());
   }

   @Test
   void invalidNonEmptySoundStillWarns() {
      TestContext context = new TestContext(yaml("sounds:\n  main-menu-open: definitely_not_a_sound\n"));
      Server server = mock(Server.class);

      try (MockedStatic<Bukkit> bukkit = org.mockito.Mockito.mockStatic(Bukkit.class)) {
         bukkit.when(Bukkit::getServer).thenReturn(server);
         bukkit.when(Bukkit::getBukkitVersion).thenReturn("1.20.4-R0.1-SNAPSHOT");
         context.manager.loadSounds();
      }

      assertFalse(context.warnings.isEmpty());
      assertTrue(context.warnings.get(0).contains("could not be resolved"));
   }

   @Test
   void disabledSoundTokensAreRecognized() {
      assertTrue(SoundManager.isDisabledSound(null));
      assertTrue(SoundManager.isDisabledSound(""));
      assertTrue(SoundManager.isDisabledSound("   "));
      assertTrue(SoundManager.isDisabledSound("disabled"));
      assertTrue(SoundManager.isDisabledSound("null"));
      assertFalse(SoundManager.isDisabledSound("ui_button_click"));
   }

   private static final class TestContext {
      private final List<String> warnings = new ArrayList<String>();
      private final SoundManager manager;

      private TestContext(YamlConfiguration guiConfig) {
         ZaminShopPlugin plugin = mock(ZaminShopPlugin.class);
         ZaminConfig mainConfig = config(guiConfig);
         ZaminConfig amountSelectorConfig = config(yaml(""));
         ZaminConfig bulkBuyConfig = config(yaml(""));
         ZaminConfig bulkSellConfig = config(yaml(""));
         doAnswer(invocation -> {
            this.warnings.add(invocation.getArgument(0));
            return null;
         }).when(plugin).warning(anyString());
         when(plugin.getConfigMain()).thenReturn(mainConfig);
         Settings.setGuiConfigs(mainConfig, null, amountSelectorConfig, bulkBuyConfig, bulkSellConfig);
         this.manager = new SoundManager(plugin);
      }
   }

   private static ZaminConfig config(YamlConfiguration configuration) {
      ZaminConfig config = mock(ZaminConfig.class);
      when(config.getConfig()).thenReturn(configuration);
      return config;
   }

   private static YamlConfiguration yaml(String text) {
      YamlConfiguration config = new YamlConfiguration();
      try {
         config.loadFromString(text);
      } catch (Exception error) {
         throw new IllegalStateException(error);
      }
      return config;
   }
}
