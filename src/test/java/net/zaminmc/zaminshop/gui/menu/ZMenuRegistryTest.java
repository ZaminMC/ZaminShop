package net.zaminmc.zaminshop.gui.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.zaminmc.zaminshop.config.yaml.YamlLoader;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
   void listYamlFilesReturnsNestedYamlPathsAndClosesWalkStream() throws Exception {
      Path root = this.tempDir.resolve("guis");
      Files.createDirectories(root.resolve("player"));
      Files.write(root.resolve("player/favorites.yml"), "menu_title: test\n".getBytes(StandardCharsets.UTF_8));
      Files.write(root.resolve("ignore.txt"), "ignore".getBytes(StandardCharsets.UTF_8));

      List<Path> files = ZMenuRegistry.listYamlFiles(root.toFile());

      assertEquals(1, files.size());
      assertEquals(root.resolve("player/favorites.yml"), files.get(0));
      Files.delete(files.get(0));
      Files.delete(root.resolve("player"));
   }

   @Test
   void configurationLoaderStripsUtf8Bom() throws Exception {
      Path file = this.tempDir.resolve("bom.yml");
      Files.write(file, ("\uFEFFmenu_title: '&8Menu'\nsize: 54\n").getBytes(StandardCharsets.UTF_8));

      YamlLoader.Result result = YamlLoader.load(file.toFile());

      assertTrue(result.hasConfiguration());
      assertEquals("&8Menu", result.getConfiguration().getString("menu_title"));
   }

   @Test
   void invalidYamlReturnsFriendlyError() throws Exception {
      Path file = this.tempDir.resolve("broken.yml");
      Files.write(file, "menu_title: '&8Broken'\nitems:\n  broken:\n    slot: [\n".getBytes(StandardCharsets.UTF_8));

      YamlLoader.Result result = YamlLoader.load(file.toFile());

      assertFalse(result.hasConfiguration());
      assertTrue(result.getError().contains("Bad YAML"));
      assertTrue(result.getError().contains("line"));
   }

   @Test
   void yamlErrorDescriptionIncludesLineAndSuggestions() throws Exception {
      // Other tests load Settings with different YAML error styles; pin the
      // detailed format here so the assertion does not depend on test order.
      YamlLoader.configure("detailed", 2, true, true);

      Path file = this.tempDir.resolve("line-col.yml");
      Files.write(file, "menu_title: '&8Broken'\nitems:\n  broken:\n    slot: [\n".getBytes(StandardCharsets.UTF_8));

      YamlLoader.Result result = YamlLoader.load(file.toFile());

      // The headline carries the position; the Problem/Suggested fix breakdown
      // lives in the detail lines, not in getError().
      assertTrue(result.getError().contains("line "));
      boolean hasProblemDetail = false;
      for (String line : result.getErrorLines()) {
         if (line.contains("Problem:")) {
            hasProblemDetail = true;
            break;
         }
      }
      assertTrue(hasProblemDetail);
   }
}
