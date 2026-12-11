package net.zaminmc.zaminshop.config.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MenuSettingsValidatorTest {
   @TempDir
   Path tempDir;

   @Test
   void listYamlFilesReturnsNestedYamlPathsAndClosesWalkStream() throws Exception {
      Path root = this.tempDir.resolve("menus");
      Files.createDirectories(root.resolve("nested"));
      Files.write(root.resolve("nested/test.yml"), "menu_title: test\n".getBytes(StandardCharsets.UTF_8));
      Files.write(root.resolve("nested/test.txt"), "ignore".getBytes(StandardCharsets.UTF_8));

      List<Path> files = MenuSettingsValidator.listYamlFiles(root.toFile());

      assertEquals(1, files.size());
      assertEquals(root.resolve("nested/test.yml"), files.get(0));
      Files.delete(files.get(0));
      Files.delete(root.resolve("nested/test.txt"));
      Files.delete(root.resolve("nested"));
   }
}
