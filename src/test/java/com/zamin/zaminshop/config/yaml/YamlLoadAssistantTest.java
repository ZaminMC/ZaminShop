package com.zamin.zaminshop.config.yaml;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class YamlLoadAssistantTest {
   @TempDir
   Path tempDir;

   @Test
   void reportsFriendlyYamlSyntaxErrors() {
      YamlLoadAssistant.Result result = YamlLoadAssistant.loadFromString(
         "items:\n" +
            "  balance\n" +
            "    :\n" +
            "      material: EMERALD\n");

      assertFalse(result.hasConfiguration());
      assertTrue(result.getError().contains("Bad YAML"));
      assertTrue(result.getError().contains("line"));
      assertTrue(result.getError().contains("Action:"));
   }

   @Test
   void replacesTabsBeforeParsing() {
      YamlLoadAssistant.Result result = YamlLoadAssistant.loadFromString(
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

      YamlLoadAssistant.Result result = YamlLoadAssistant.load(file.toFile());

      assertTrue(result.hasConfiguration());
      assertEquals(-1, new String(Files.readAllBytes(file), StandardCharsets.UTF_8).indexOf('\ufeff'));
   }

   @Test
   void rejectsDuplicateKeysBeforeYamlSilentlyOverwritesThem() {
      YamlLoadAssistant.Result result = YamlLoadAssistant.loadFromString(
         "items:\n" +
            "  diamond:\n" +
            "    material: DIAMOND\n" +
            "  diamond:\n" +
            "    material: STONE\n");

      assertFalse(result.hasConfiguration());
      assertTrue(result.getError().contains("duplicate YAML key 'diamond'"));
      assertTrue(result.getError().contains("first defined at line 2"));
   }

   @Test
   void permitsTheSameChildKeyInDifferentSections() {
      YamlLoadAssistant.Result result = YamlLoadAssistant.loadFromString(
         "first:\n" +
            "  material: DIAMOND\n" +
            "second:\n" +
            "  material: STONE\n");

      assertTrue(result.hasConfiguration());
   }

   @Test
   void permitsRepeatedKeysAcrossDifferentListEntries() {
      YamlLoadAssistant.Result result = YamlLoadAssistant.loadFromString(
         "requirements:\n" +
            "  - permission: first.node\n" +
            "    world: world\n" +
            "  - permission: second.node\n" +
            "    world: world_nether\n");

      assertTrue(result.hasConfiguration());
   }
}
