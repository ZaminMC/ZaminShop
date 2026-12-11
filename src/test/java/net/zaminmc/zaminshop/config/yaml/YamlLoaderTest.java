package net.zaminmc.zaminshop.config.yaml;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class YamlLoaderTest {
   @TempDir
   Path tempDir;

   @Test
   void reportsDetailedPlaceholderSyntaxErrorsAcrossMultipleLines() {
      YamlLoader.configure("detailed", 2, true, false);
      YamlLoader.Result result = YamlLoader.loadFromString(
         "items:\n" +
            "  filler:\n" +
            "    material: STONE\n" +
            "  fill_empty_add:\n" +
            "    material: %selected_item%\n" +
            "    slots:\n" +
            "      - 15-17\n");

      assertFalse(result.hasConfiguration());
      assertEquals("Bad YAML syntax at line 5, column 15.", result.getError());
      assertTrue(result.getErrorLines().contains("Reason: Bad YAML syntax"));
      assertTrue(result.getErrorLines().contains("Line: 5"));
      assertTrue(result.getErrorLines().contains("Column: 15"));
      assertTrue(result.getErrorLines().stream().anyMatch(line -> line.contains("The value starts with %")));
      assertTrue(result.getErrorLines().stream().anyMatch(line -> line.contains("material: \"%selected_item%\"")));
   }

   @Test
   void replacesTabsBeforeParsing() {
      YamlLoader.Result result = YamlLoader.loadFromString(
         "items:\n" +
            "\tbalance:\n" +
            "\t  material: EMERALD\n");

      assertTrue(result.hasConfiguration());
      assertTrue(result.getWarnings().stream().anyMatch(warning -> warning.contains("replaced tab indentation")));
   }

   @Test
   void removesBomFromFileAndPersistsCleanYaml() throws Exception {
      Path file = this.tempDir.resolve("config.yml");
      Files.write(file, ("\ufeffitems:\n  balance:\n    material: EMERALD\n").getBytes(StandardCharsets.UTF_8));

      YamlLoader.Result result = YamlLoader.load(file.toFile());

      assertTrue(result.hasConfiguration());
      assertEquals(-1, new String(Files.readAllBytes(file), StandardCharsets.UTF_8).indexOf('\ufeff'));
   }

   @Test
   void rejectsDuplicateKeysBeforeYamlSilentlyOverwritesThem() {
      YamlLoader.Result result = YamlLoader.loadFromString(
         "items:\n" +
            "  diamond:\n" +
            "    material: DIAMOND\n" +
            "  diamond:\n" +
            "    material: STONE\n");

      assertFalse(result.hasConfiguration());
      assertEquals("Duplicate YAML key 'diamond'.", result.getError());
      assertTrue(result.getErrorLines().contains("Reason: Duplicate YAML key"));
      assertTrue(result.getErrorLines().contains("First definition: line 2"));
      assertTrue(result.getErrorLines().contains("Duplicate definition: line 4"));
   }

   @Test
   void permitsTheSameChildKeyInDifferentSections() {
      YamlLoader.Result result = YamlLoader.loadFromString(
         "first:\n" +
            "  material: DIAMOND\n" +
            "second:\n" +
            "  material: STONE\n");

      assertTrue(result.hasConfiguration());
   }

   @Test
   void permitsRepeatedKeysAcrossDifferentListEntries() {
      YamlLoader.Result result = YamlLoader.loadFromString(
         "requirements:\n" +
            "  - permission: first.node\n" +
            "    world: world\n" +
            "  - permission: second.node\n" +
            "    world: world_nether\n");

      assertTrue(result.hasConfiguration());
   }

   @Test
   void reportsSimplePlaceholderSyntaxErrorsWithoutContextBlock() {
      YamlLoader.configure("simple", 2, true, true);
      YamlLoader.Result result = YamlLoader.loadFromString(
         "items:\n" +
            "  fill_empty_add:\n" +
            "    material: %selected_item%\n");

      assertFalse(result.hasConfiguration());
      assertEquals("Bad YAML syntax at line 3, column 15.", result.getError());
      assertTrue(result.getErrorLines().contains("Problem:"));
      assertTrue(result.getErrorLines().stream().noneMatch(line -> line.contains("|")));
   }
}
