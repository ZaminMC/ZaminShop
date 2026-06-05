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
      assertTrue(result.getError().contains("invalid YAML syntax at line"));
      assertTrue(result.getError().contains("Suggestions:"));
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
}
