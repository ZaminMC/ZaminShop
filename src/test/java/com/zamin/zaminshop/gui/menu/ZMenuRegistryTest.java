package com.zamin.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.zamin.zaminshop.config.yaml.YamlLoadAssistant;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

      YamlLoadAssistant.Result result = YamlLoadAssistant.load(file.toFile());

      assertTrue(result.hasConfiguration());
      assertEquals("&8Menu", result.getConfiguration().getString("menu_title"));
   }

   @Test
   void invalidYamlReturnsFriendlyError() throws Exception {
      Path file = this.tempDir.resolve("broken.yml");
      Files.write(file, "menu_title: '&8Broken'\nitems:\n  broken:\n    slot: [\n".getBytes(StandardCharsets.UTF_8));

      YamlLoadAssistant.Result result = YamlLoadAssistant.load(file.toFile());

      assertFalse(result.hasConfiguration());
      assertTrue(result.getError().contains("invalid YAML syntax at line"));
   }

   @Test
   void yamlErrorDescriptionIncludesLineAndSuggestions() throws Exception {
      Path file = this.tempDir.resolve("line-col.yml");
      Files.write(file, "menu_title: '&8Broken'\nitems:\n  broken:\n    slot: [\n".getBytes(StandardCharsets.UTF_8));

      YamlLoadAssistant.Result result = YamlLoadAssistant.load(file.toFile());
      String description = result.getError();

      assertTrue(description.contains("line "));
      assertTrue(description.contains("Suggestions:"));
   }
}
