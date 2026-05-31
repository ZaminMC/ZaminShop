package com.zamin.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ZMenuRegistryTest {
   @TempDir
   Path tempDir;

   @Test
   void nestedMenuPathsResolveToSlashSeparatedIds() {
      File root = this.tempDir.resolve("guis").toFile();
      File file = this.tempDir.resolve("guis/player/favorites.yml").toFile();

      assertEquals("player/favorites", ZMenuRegistry.toMenuId(root, file));
   }

   @Test
   void configurationLoaderStripsUtf8Bom() throws Exception {
      Path file = this.tempDir.resolve("bom.yml");
      Files.write(file, ("\uFEFFmenu_title: '&8Menu'\nsize: 54\n").getBytes(StandardCharsets.UTF_8));

      FileConfiguration configuration = ZMenuRegistry.loadConfiguration(file.toFile());

      assertEquals("&8Menu", configuration.getString("menu_title"));
   }

   @Test
   void invalidYamlThrowsForCallerIsolation() throws Exception {
      Path file = this.tempDir.resolve("broken.yml");
      Files.write(file, "menu_title: '&8Broken'\nitems:\n  broken:\n    slot: [\n".getBytes(StandardCharsets.UTF_8));

      assertThrows(InvalidConfigurationException.class, () -> ZMenuRegistry.loadConfiguration(file.toFile()));
   }

   @Test
   void yamlErrorDescriptionIncludesLineAndColumnWhenAvailable() throws Exception {
      Path file = this.tempDir.resolve("line-col.yml");
      Files.write(file, "menu_title: '&8Broken'\nitems:\n  broken:\n    slot: [\n".getBytes(StandardCharsets.UTF_8));

      InvalidConfigurationException exception = assertThrows(InvalidConfigurationException.class, () -> ZMenuRegistry.loadConfiguration(file.toFile()));
      String description = ZMenuRegistry.describeYamlError(exception);

      assertTrue(description.contains("Line "));
      assertTrue(description.contains("column "));
   }
}
