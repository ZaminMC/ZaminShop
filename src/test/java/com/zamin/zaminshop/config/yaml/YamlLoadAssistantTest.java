package com.zamin.zaminshop.config.yaml;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YamlLoadAssistantTest {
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
}
