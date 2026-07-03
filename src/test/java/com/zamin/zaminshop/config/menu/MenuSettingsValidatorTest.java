package com.zamin.zaminshop.config.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MenuSettingsValidatorTest {
   @TempDir
   Path tempDir;

   @Test
   void numericAmountControlValuesAreAccepted() throws Exception {
      MenuSettingsValidator validator = new MenuSettingsValidator(null);
      ConfigurationSection items = YamlConfiguration.loadConfiguration(
         new StringReader(
            "items:\n" +
               "  set64:\n" +
               "    type: AMOUNT_CONTROL\n" +
               "    amount-action: SET\n" +
               "    amount-value: 64\n" +
               "  add10:\n" +
               "    type: AMOUNT_CONTROL\n" +
               "    amount-action: ADD\n" +
               "    amount-value: 10\n"
         )
      ).getConfigurationSection("items");

      Method method = MenuSettingsValidator.class.getDeclaredMethod("hasAmountControl", ConfigurationSection.class, String.class, String.class);
      method.setAccessible(true);

      assertTrue((Boolean) method.invoke(validator, items, "SET", "64"));
      assertTrue((Boolean) method.invoke(validator, items, "ADD", "10"));
      assertFalse((Boolean) method.invoke(validator, items, "REMOVE", "10"));
   }

   @Test
   void legacyCustomAmountControlIdsAreAccepted() throws Exception {
      MenuSettingsValidator validator = new MenuSettingsValidator(null);
      ConfigurationSection items = YamlConfiguration.loadConfiguration(
         new StringReader(
            "items:\n" +
               "  set64:\n" +
               "    type: CUSTOM\n" +
               "  remove10:\n" +
               "    type: CUSTOM\n" +
               "  add1:\n" +
               "    type: CUSTOM\n"
         )
      ).getConfigurationSection("items");

      Method method = MenuSettingsValidator.class.getDeclaredMethod("hasAmountControl", ConfigurationSection.class, String.class, String.class);
      method.setAccessible(true);

      assertTrue((Boolean) method.invoke(validator, items, "SET", "64"));
      assertTrue((Boolean) method.invoke(validator, items, "REMOVE", "10"));
      assertTrue((Boolean) method.invoke(validator, items, "ADD", "1"));
   }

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
